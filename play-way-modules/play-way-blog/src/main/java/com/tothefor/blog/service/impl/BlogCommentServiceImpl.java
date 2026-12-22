package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tothefor.blog.pojo.bo.CommentQueryBO;
import com.tothefor.blog.pojo.bo.CommentSubmitBO;
import com.tothefor.blog.constant.PortalConstants;
import com.tothefor.blog.pojo.entity.BlogComment;
import com.tothefor.blog.pojo.entity.BlogUser;
import com.tothefor.blog.mapper.BlogCommentMapper;
import com.tothefor.blog.mapper.BlogUserMapper;
import com.tothefor.blog.service.BlogCommentService;
import com.tothefor.blog.service.BlogSettingService;
import com.tothefor.blog.service.BlogArticleService;
import com.tothefor.blog.service.PortalUserService;
import com.tothefor.blog.pojo.vo.CommentVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.entity.PageResult;
import com.tothefor.satoken.utils.LoginHelper;
import com.tothefor.jev.service.ContentModerationService;
import com.tothefor.jev.service.ModerationResult;
import com.tothefor.blog.util.ModerationDecisionResolver;
import com.tothefor.sensitive.core.SensitiveWordEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 博客评论服务实现 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BlogCommentServiceImpl extends ServiceImpl<BlogCommentMapper, BlogComment>
        implements BlogCommentService {

    /** 评论初始状态：待审核 */
    private static final int STATUS_PENDING = 0;
    /** 评论已通过状态 */
    private static final int STATUS_APPROVED = 1;
    /** 评论已拒绝状态 */
    private static final int STATUS_REJECTED = 2;

    /** 审核来源：待审核/未自动审核 */
    private static final String REVIEW_SOURCE_PENDING = "PENDING";
    /** 审核来源：系统自动审核 */
    private static final String REVIEW_SOURCE_AUTO = "AUTO";
    /** 审核来源：人工审核 */
    private static final String REVIEW_SOURCE_MANUAL = "MANUAL";

    /** 匿名评论统一昵称（不接受前端传值） */
    private static final String ANONYMOUS_NICKNAME = "匿名用户";

    private final BlogArticleService articleService;
    private final PortalUserService portalUserService;
    private final BlogSettingService settingService;
    private final BlogUserMapper blogUserMapper;
    /** JEV 内容审核服务（未配置时内部降级为 MANUAL，不会抛异常） */
    private final ContentModerationService moderationService;
    /** 敏感词检测引擎（Laya 非 REJECT 时做二次判定） */
    private final SensitiveWordEngine sensitiveWordEngine;

    @Override
    public Long submitComment(CommentSubmitBO bo, String ip, String userAgent) {
        // 校验文章必须为已发布，并解析出自增ID作为评论关联键；只取 id，不触发详情出参组装
        Long articleId = articleService.getPublishedIdByLtUuid(bo.getLtUuid());

        // 校验父评论/被回复评论确实属于这篇文章，避免跨文章乱挂载
        Long parentId = bo.getParentId() == null ? 0L : bo.getParentId();
        Long replyId = bo.getReplyId() == null ? 0L : bo.getReplyId();
        assertCommentBelongsTo(parentId, articleId, "父评论");
        assertCommentBelongsTo(replyId, articleId, "被回复评论");

        // 两个开关一次查询，避免同一请求内重复查配置表
        Map<String, Boolean> switches = settingService.getBooleans(
                List.of(PortalConstants.KEY_COMMENT_ANONYMOUS, PortalConstants.KEY_COMMENT_AUTO_MODERATE), false);
        boolean anonymousEnabled = switches.get(PortalConstants.KEY_COMMENT_ANONYMOUS);
        BlogUser loginUser = portalUserService.currentUserOrNull();

        // 未开启匿名评论时必须先登录
        if (!anonymousEnabled && loginUser == null) {
            throw new BizRuntimeException("请先登录后再发表评论");
        }

        BlogComment comment = new BlogComment();
        comment.setArticleId(articleId);
        comment.setParentId(parentId);
        comment.setReplyId(replyId);
        if (loginUser != null) {
            // 登录用户按会话中的 ltuuid 查库取真实账号信息，不采信前端传来的任何昵称
            comment.setUserId(String.valueOf(loginUser.getLtUuid()));
            comment.setNickname(StringUtils.hasText(loginUser.getNickname())
                    ? loginUser.getNickname() : loginUser.getUsername());
            comment.setEmail(loginUser.getEmail());
        } else {
            // 游客（仅匿名评论开启时走到这里）：昵称统一写死为「匿名用户」，不接受前端传值
            comment.setNickname(ANONYMOUS_NICKNAME);
            comment.setEmail(StringUtils.hasText(bo.getEmail()) ? bo.getEmail().trim() : null);
        }
        // 最终入库昵称（登录=真实昵称，匿名=匿名用户），审核统一基于它，不读前端入参
        String nickname = comment.getNickname();
        String content = bo.getContent().trim();
        comment.setContent(content);
        comment.setIp(ip);
        comment.setUserAgent(userAgent);

        // 默认待人工审核；开启 JEV 自动审核后按「Laya 三态 + 敏感词」合成决策决定状态
        int status = STATUS_PENDING;
        boolean autoModerate = switches.get(PortalConstants.KEY_COMMENT_AUTO_MODERATE);
        if (autoModerate) {
            ModerationResult result = moderationService.moderate(content, nickname);
            ModerationResult.Decision layaDecision = result.getDecision();

            // Laya 判定为 REJECT 时短路，不再查敏感词，直接保持 REJECT；
            // 非 REJECT 时再过敏感词引擎合成。合成策略分两种：
            //   - 降级（Laya 未启动/调用失败，模型没跑）：敏感词是唯一依据，命中即拒绝、未命中转人工
            //   - 正常（模型给出了判定）：沿用原真值表
            boolean sensitiveHit = false;
            String hitWord = null;
            ModerationResult.Decision finalDecision = layaDecision;
            if (layaDecision == ModerationResult.Decision.REJECT) {
                finalDecision = ModerationResult.Decision.REJECT;
            } else {
                String auditText = nickname.isEmpty() ? content : nickname + "\n" + content;
                hitWord = sensitiveWordEngine.findFirst(auditText);
                sensitiveHit = hitWord != null;
                finalDecision = result.isDegraded()
                        ? ModerationDecisionResolver.resolveDegraded(sensitiveHit)
                        : ModerationDecisionResolver.resolve(layaDecision, sensitiveHit);
            }

            status = switch (finalDecision) {
                case PASS -> STATUS_APPROVED;
                case REJECT -> STATUS_REJECTED;
                case MANUAL -> STATUS_PENDING;
            };
            // 记录审核来源与人类可读的理由，供后台「审核方 / 审核理由」两列展示
            comment.setReviewSource(REVIEW_SOURCE_AUTO);
            comment.setReviewReason(buildAutoReviewReason(layaDecision, result.getReason(),
                    sensitiveHit, hitWord, finalDecision, result.isDegraded()));
            log.info("[审核] 评论合成判定：articleId={}, laya={}, sensitiveHit={}, hitWord={}, final={}, confidence={}, layaReason={}",
                    articleId, layaDecision, sensitiveHit, hitWord, finalDecision, result.getConfidence(), result.getReason());
        }
        comment.setStatus(status);
        save(comment);
        return comment.getId();
    }

    /** 合成自动审核理由（面向后台运营，中文可读） */
    private String buildAutoReviewReason(ModerationResult.Decision layaDecision, String layaReason,
                                         boolean sensitiveHit, String hitWord,
                                         ModerationResult.Decision finalDecision, boolean degraded) {
        StringBuilder sb = new StringBuilder("Laya ");
        sb.append(switch (layaDecision) {
            case PASS -> "通过";
            case REJECT -> "拒绝";
            case MANUAL -> degraded ? "服务降级" : "需人工";
        });
        if (StringUtils.hasText(layaReason)) {
            sb.append("(").append(layaReason).append(")");
        }
        if (layaDecision == ModerationResult.Decision.REJECT) {
            sb.append("；Laya 已拒绝，未查敏感词");
        } else if (degraded) {
            sb.append("；以敏感词为准：").append(sensitiveHit
                    ? "命中[" + hitWord + "]" : "未命中");
        } else if (sensitiveHit) {
            sb.append("；命中敏感词[").append(hitWord).append("]");
        } else {
            sb.append("；未命中敏感词");
        }
        sb.append("；").append(switch (finalDecision) {
            case PASS -> "自动放行";
            case REJECT -> "拒绝";
            case MANUAL -> "转人工";
        });
        return sb.toString();
    }

    @Override
    public List<CommentVO> listApprovedByArticle(String ltUuid) {
        Long articleId = articleService.getPublishedIdByLtUuid(ltUuid);
        List<BlogComment> comments = list(Wrappers.<BlogComment>lambdaQuery()
                .eq(BlogComment::getArticleId, articleId)
                .eq(BlogComment::getStatus, STATUS_APPROVED)
                .orderByAsc(BlogComment::getCreateTime));
        List<CommentVO> vos = comments.stream().map(this::toVO).toList();
        fillLoginUserInfo(vos);
        return vos;
    }

    /** 按评论关联的 userId（即用户 ltUuid 字符串）批量查询用户，用用户表的最新资料覆盖 VO */
    private void fillLoginUserInfo(List<CommentVO> vos) {
        List<Long> userIds = vos.stream()
                .map(CommentVO::getUserId)
                .filter(StringUtils::hasText)
                .map(id -> {
                    try {
                        return Long.valueOf(id);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                })
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (userIds.isEmpty()) {
            return;
        }
        List<BlogUser> users = blogUserMapper.selectList(
                Wrappers.<BlogUser>lambdaQuery()
                        .in(BlogUser::getLtUuid, userIds)
                        .select(BlogUser::getLtUuid, BlogUser::getNickname,
                                BlogUser::getUsername, BlogUser::getEmail, BlogUser::getAvatar));
        Map<Long, BlogUser> userMap = users.stream()
                .collect(Collectors.toMap(BlogUser::getLtUuid, Function.identity(), (a, b) -> a));
        vos.forEach(vo -> {
            // 无 userId 的匿名评论：完全保留评论表存的值
            if (!StringUtils.hasText(vo.getUserId())) {
                return;
            }
            try {
                BlogUser user = userMap.get(Long.valueOf(vo.getUserId()));
                if (user == null) {
                    // 用户已删除等：保留评论表原值，避免展示空白
                    return;
                }
                // 有 userId：以用户表最新资料为准
                vo.setNickname(StringUtils.hasText(user.getNickname())
                        ? user.getNickname() : user.getUsername());
                vo.setEmail(user.getEmail());
                vo.setAvatar(user.getAvatar());
            } catch (NumberFormatException ignored) {
                // 历史评论 userId 非数字格式，保留评论表原值
            }
        });
    }

    /**
     * 校验评论ID存在且归属于指定文章；0 表示无父级，直接放行。
     */
    private void assertCommentBelongsTo(Long commentId, Long articleId, String label) {
        if (commentId == null || commentId == 0L) {
            return;
        }
        BlogComment target = getOne(Wrappers.<BlogComment>lambdaQuery()
                .eq(BlogComment::getId, commentId)
                .select(BlogComment::getId, BlogComment::getArticleId), false);
        if (target == null || !articleId.equals(target.getArticleId())) {
            throw new BizRuntimeException(label + "不存在或不属于该文章");
        }
    }

    @Override
    public PageResult<CommentVO> pageComments(CommentQueryBO query) {
        LambdaQueryWrapper<BlogComment> wrapper = Wrappers.lambdaQuery();
        if (query.getArticleId() != null) {
            wrapper.eq(BlogComment::getArticleId, query.getArticleId());
        }
        if (query.getStatus() != null) {
            wrapper.eq(BlogComment::getStatus, query.getStatus());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(BlogComment::getNickname, keyword)
                    .or()
                    .like(BlogComment::getContent, keyword));
        }
        wrapper.orderByDesc(BlogComment::getCreateTime);
        Page<BlogComment> page = new Page<>(query.getSafePageNum(), query.getSafePageSize());
        Page<BlogComment> result = page(page, wrapper);
        List<CommentVO> vos = result.getRecords().stream().map(this::toVO).toList();
        fillLoginUserInfo(vos);
        return PageResult.of(vos, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        BlogComment comment = getOne(Wrappers.<BlogComment>lambdaQuery()
                .eq(BlogComment::getId, id)
                .select(BlogComment::getId), false);
        if (comment == null) {
            throw new BizRuntimeException(BizErrors.E23120009);
        }
        // 人工审核留痕：覆盖来源为 MANUAL，理由记录操作管理员。用实体更新保证 update_time 自动填充
        comment.setStatus(status);
        comment.setReviewSource(REVIEW_SOURCE_MANUAL);
        comment.setReviewReason("管理员 " + safeCurrentUsername()
                + (status != null && status == STATUS_APPROVED ? " 人工通过" : " 人工拒绝"));
        updateById(comment);
    }

    /** 获取当前登录管理员名；无登录上下文时回退为「未知」，避免审核操作抛异常 */
    private String safeCurrentUsername() {
        try {
            String username = LoginHelper.getUsername();
            return StringUtils.hasText(username) ? username : "未知";
        } catch (Exception e) {
            return "未知";
        }
    }

    @Override
    public void deleteComment(Long id) {
        if (!removeById(id)) {
            throw new BizRuntimeException(BizErrors.E23120009);
        }
    }

    /**
     * 评论实体转出参。
     *
     * @param comment 评论实体
     * @return 评论出参
     */
    private CommentVO toVO(BlogComment comment) {
        CommentVO vo = new CommentVO();
        BeanUtils.copyProperties(comment, vo);
        return vo;
    }
}
