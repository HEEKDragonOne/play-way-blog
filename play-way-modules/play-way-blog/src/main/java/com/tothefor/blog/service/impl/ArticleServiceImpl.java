package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tothefor.blog.pojo.bo.ArticleBO;
import com.tothefor.blog.pojo.bo.ArticleQueryBO;
import com.tothefor.blog.pojo.entity.BlogArticle;
import com.tothefor.blog.pojo.entity.BlogArticleCategory;
import com.tothefor.blog.pojo.entity.BlogArticleTag;
import com.tothefor.blog.pojo.entity.BlogCategory;
import com.tothefor.blog.pojo.entity.BlogTag;
import com.tothefor.blog.mapper.BlogArticleCategoryMapper;
import com.tothefor.blog.mapper.BlogArticleMapper;
import com.tothefor.blog.mapper.BlogArticleTagMapper;
import com.tothefor.blog.mapper.BlogCategoryMapper;
import com.tothefor.blog.mapper.BlogTagMapper;
import com.tothefor.blog.service.ArticleViewService;
import com.tothefor.blog.service.BlogArticleService;
import com.tothefor.blog.pojo.vo.ArticleVO;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.BizErrors;
import com.tothefor.core.entity.PageResult;
import com.tothefor.core.util.IdWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** 博客文章服务实现 */
@Service
@RequiredArgsConstructor
public class ArticleServiceImpl implements BlogArticleService {

    /** 已发布状态 */
    private static final int STATUS_PUBLISHED = 2;

    private final BlogArticleMapper articleMapper;

    private final BlogArticleCategoryMapper articleCategoryMapper;

    private final BlogArticleTagMapper articleTagMapper;

    private final BlogCategoryMapper categoryMapper;

    private final BlogTagMapper tagMapper;

    private final ArticleViewService articleViewService;

    @Override
    public PageResult<ArticleVO> pageArticles(ArticleQueryBO query) {
        return doPageArticles(query, null);
    }

    @Override
    public PageResult<ArticleVO> pagePublishedArticles(ArticleQueryBO query) {
        // 公开端强制已发布状态：不信任调用方传入的 status，避免草稿/下架文章泄露。
        return doPageArticles(query, STATUS_PUBLISHED);
    }

    @Override
    public List<ArticleVO> searchPublishedArticles(String keyword, int limit) {
        if (!StringUtils.hasText(keyword)) {
            return Collections.emptyList();
        }
        String word = keyword.trim();
        // 限制条数，避免调用方传入过大值导致一次返回过多正文数据
        int size = Math.max(1, Math.min(limit, 50));
        LambdaQueryWrapper<BlogArticle> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(BlogArticle::getStatus, STATUS_PUBLISHED)
                .and(w -> w.like(BlogArticle::getTitle, word)
                        .or()
                        .like(BlogArticle::getExcerpt, word)
                        .or()
                        .like(BlogArticle::getContent, word))
                .orderByDesc(BlogArticle::getTop)
                .orderByDesc(BlogArticle::getPublishTime)
                .orderByDesc(BlogArticle::getCreateTime);
        // 搜索需返回正文以生成关键词高亮片段，且结果条数受限（<=50），保留 content。
        Page<BlogArticle> page = new Page<>(1, size);
        return toVOList(articleMapper.selectPage(page, wrapper).getRecords());
    }

    /**
     * 分页查询文章的实际实现。
     *
     * @param query        查询条件
     * @param forceStatus  强制状态，非 null 时覆盖调用方传入的 status（公开端传已发布）
     * @return 文章分页结果
     */
    private PageResult<ArticleVO> doPageArticles(ArticleQueryBO query, Integer forceStatus) {
        String keyword = StringUtils.hasText(query.getKeyword()) ? query.getKeyword().trim() : null;
        Integer status = forceStatus != null ? forceStatus : query.getStatus();
        Page<BlogArticle> page = new Page<>(query.getSafePageNum(), query.getSafePageSize());
        // 查询条件与字段裁剪统一放在 Mapper XML，代码中不拼接 SQL。
        Page<BlogArticle> result = articleMapper.selectArticlePage(page, keyword, status,
                query.getCategoryId(), query.getTagId());
        return PageResult.of(toVOList(result.getRecords()), result.getTotal(),
                result.getCurrent(), result.getSize());
    }

    @Override
    public ArticleVO getByLtUuid(String ltUuid) {
        BlogArticle article = getArticleByLtUuid(ltUuid);
        return toVO(article);
    }

    @Override
    public ArticleVO getPublishedByLtUuid(String ltUuid) {
        BlogArticle article = getArticleByLtUuid(ltUuid);
        // 公开端只返回已发布文章，其余状态一律视为不存在。
        if (article.getStatus() == null || article.getStatus() != STATUS_PUBLISHED) {
            throw new BizRuntimeException(BizErrors.E23120001);
        }
        ArticleVO vo = toVO(article);
        // 详情接口的展示阅读量 = 基础阅读量 + Redis 真实阅读量（实时读取，不累加）
        vo.setViews((int) articleViewService.displayViews(String.valueOf(article.getLtUuid()),
                article.getBaseViews()));
        return vo;
    }

    @Override
    public Long getPublishedIdByLtUuid(String ltUuid) {
        long id;
        try {
            id = Long.parseLong(ltUuid);
        } catch (NumberFormatException e) {
            throw new BizRuntimeException(BizErrors.E23120001);
        }
        BlogArticle article = articleMapper.selectOne(Wrappers.<BlogArticle>lambdaQuery()
                .eq(BlogArticle::getLtUuid, id)
                .select(BlogArticle::getId, BlogArticle::getStatus));
        if (article == null || article.getStatus() == null
                || article.getStatus() != STATUS_PUBLISHED) {
            throw new BizRuntimeException(BizErrors.E23120001);
        }
        return article.getId();
    }

    @Override
    public long recordView(String ltUuid) {
        // 公开端只记录已发布文章，避免给草稿/下架文章刷阅读量；只取状态和基础阅读量
        BlogArticle article = getPublishedViewBase(ltUuid);
        String uuid = String.valueOf(article.getLtUuid());
        // 真实阅读量累加到 Redis，返回累加后的展示阅读量供前台即时回显。
        articleViewService.increment(uuid);
        return articleViewService.displayViews(uuid, article.getBaseViews());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String create(ArticleBO bo) {
        checkTitle(bo);
        BlogArticle article = new BlogArticle();
        article.setLtUuid(IdWorker.nextId());
        fillArticle(article, bo, true);
        articleMapper.insert(article);
        replaceCategories(article.getId(), bo.getCategoryIds());
        replaceTags(article.getId(), bo.getTagIds());
        refreshTagCounts(bo.getTagIds());
        return String.valueOf(article.getLtUuid());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(String ltUuid, ArticleBO bo) {
        checkTitle(bo);
        BlogArticle article = getArticleByLtUuid(ltUuid);
        fillArticle(article, bo, false);
        articleMapper.updateById(article);

        List<Long> oldTagIds = findTagIds(article.getId());
        replaceCategories(article.getId(), bo.getCategoryIds());
        replaceTags(article.getId(), bo.getTagIds());
        Set<Long> affectedTagIds = new HashSet<>(oldTagIds);
        affectedTagIds.addAll(bo.getTagIds() == null ? Collections.emptyList() : bo.getTagIds());
        refreshTagCounts(affectedTagIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(String ltUuid) {
        BlogArticle article = getArticleByLtUuid(ltUuid);
        List<Long> tagIds = findTagIds(article.getId());
        articleCategoryMapper.delete(Wrappers.<BlogArticleCategory>lambdaQuery()
                .eq(BlogArticleCategory::getArticleId, article.getId()));
        articleTagMapper.delete(Wrappers.<BlogArticleTag>lambdaQuery()
                .eq(BlogArticleTag::getArticleId, article.getId()));
        articleMapper.deleteById(article.getId());
        refreshTagCounts(tagIds);
    }

    @Override
    public void updateStatus(String ltUuid, Integer status) {
        BlogArticle article = getArticleByLtUuid(ltUuid);
        article.setStatus(status);
        if (status != null && status == STATUS_PUBLISHED && article.getPublishTime() == null) {
            article.setPublishTime(LocalDateTime.now());
        }
        articleMapper.updateById(article);
    }

    /**
     * 按业务ID查询文章，不存在时抛出业务异常。
     *
     * @param ltUuid 文章业务ID
     * @return 文章实体
     */
    private BlogArticle getArticleByLtUuid(String ltUuid) {
        long id;
        try {
            id = Long.parseLong(ltUuid);
        } catch (NumberFormatException e) {
            throw new BizRuntimeException(BizErrors.E23120001);
        }
        BlogArticle article = articleMapper.selectOne(Wrappers.<BlogArticle>lambdaQuery()
                .eq(BlogArticle::getLtUuid, id));
        if (article == null) {
            throw new BizRuntimeException(BizErrors.E23120001);
        }
        return article;
    }

    /** 阅读量记录只取业务ID、状态和基础阅读量 */
    private BlogArticle getPublishedViewBase(String ltUuid) {
        long id;
        try {
            id = Long.parseLong(ltUuid);
        } catch (NumberFormatException e) {
            throw new BizRuntimeException(BizErrors.E23120001);
        }
        BlogArticle article = articleMapper.selectOne(Wrappers.<BlogArticle>lambdaQuery()
                .eq(BlogArticle::getLtUuid, id)
                .select(BlogArticle::getLtUuid, BlogArticle::getStatus, BlogArticle::getBaseViews));
        if (article == null || article.getStatus() == null
                || article.getStatus() != STATUS_PUBLISHED) {
            throw new BizRuntimeException(BizErrors.E23120001);
        }
        return article;
    }

    /**
     * 校验文章标题。
     *
     * @param bo 文章入参
     */
    private void checkTitle(ArticleBO bo) {
        if (!StringUtils.hasText(bo.getTitle())) {
            throw new BizRuntimeException(BizErrors.E23120011);
        }
    }

    /**
     * 将入参填充到实体。
     *
     * @param article 文章实体
     * @param bo      文章入参
     * @param create  是否新增
     */
    private void fillArticle(BlogArticle article, ArticleBO bo, boolean create) {
        article.setTitle(bo.getTitle().trim());
        // 列表接口不再返回正文，摘要需要落库保证卡片有内容；后台未填时从正文提取纯文本兜底。
        String excerpt = bo.getExcerpt();
        if (!StringUtils.hasText(excerpt)) {
            excerpt = buildExcerpt(bo.getContent());
        }
        article.setExcerpt(excerpt);
        article.setIndexImg(bo.getIndexImg());
        article.setBannerImg(bo.getBannerImg());
        article.setContent(bo.getContent());
        article.setAuthorId(bo.getAuthorId());
        article.setAuthorName(bo.getAuthorName());
        article.setTop(bo.getTop() == null ? (create ? 0 : article.getTop()) : bo.getTop());
        article.setCategoryBar(bo.getCategoryBar() == null
                ? (create ? 0 : article.getCategoryBar()) : bo.getCategoryBar());
        article.setStatus(bo.getStatus() == null ? (create ? 0 : article.getStatus()) : bo.getStatus());
        article.setBaseViews(bo.getBaseViews() == null ? (create ? 0 : article.getBaseViews()) : bo.getBaseViews());
        if (bo.getPublishTime() != null) {
            article.setPublishTime(bo.getPublishTime());
        }
        if (article.getStatus() != null && article.getStatus() == STATUS_PUBLISHED
                && article.getPublishTime() == null) {
            article.setPublishTime(LocalDateTime.now());
        }
    }

    /**
     * 从 Markdown 正文提取纯文本摘要（最多 120 字），用于列表卡片展示。
     *
     * @param content Markdown 正文
     * @return 纯文本摘要，正文为空时返回空串
     */
    private String buildExcerpt(String content) {
        if (!StringUtils.hasText(content)) {
            return "";
        }
        String text = content
                .replaceAll("```[\\s\\S]*?```", " ")           // 代码块
                .replaceAll("!?\\[([^\\]]*)\\]\\([^)]*\\)", "$1") // 图片/链接保留文字
                .replaceAll("<[^>]+>", " ")                    // HTML 标签
                .replaceAll("[>*_~`|#]", " ")                  // 常见 Markdown 符号
                .replaceAll("\\s+", " ")                       // 合并空白
                .trim();
        // 逐行去掉标题前缀，避免首行 '#' 残留
        text = java.util.Arrays.stream(text.split("\n"))
                .map(line -> line.replaceFirst("^\\s*#{1,6}\\s*", "").trim())
                .filter(line -> !line.isEmpty())
                .reduce((a, b) -> a + " " + b)
                .orElse("");
        return text.length() <= 120 ? text : text.substring(0, 120);
    }

    /**
     * 替换文章分类关联。
     *
     * @param articleId   文章主键
     * @param categoryIds 分类ID列表
     */
    private void replaceCategories(Long articleId, List<Long> categoryIds) {
        articleCategoryMapper.delete(Wrappers.<BlogArticleCategory>lambdaQuery()
                .eq(BlogArticleCategory::getArticleId, articleId));
        List<Long> ids = distinctIds(categoryIds);
        if (ids.isEmpty()) {
            return;
        }
        Long exists = categoryMapper.selectCount(Wrappers.<BlogCategory>lambdaQuery()
                .in(BlogCategory::getId, ids));
        if (exists == null || exists != ids.size()) {
            throw new BizRuntimeException(BizErrors.E23120002);
        }
        List<BlogArticleCategory> relations = ids.stream().map(categoryId -> {
            BlogArticleCategory relation = new BlogArticleCategory();
            relation.setArticleId(articleId);
            relation.setCategoryId(categoryId);
            return relation;
        }).toList();
        articleCategoryMapper.insertBatch(relations);
    }

    /**
     * 替换文章标签关联。
     *
     * @param articleId 文章主键
     * @param tagIds    标签ID列表
     */
    private void replaceTags(Long articleId, List<Long> tagIds) {
        articleTagMapper.delete(Wrappers.<BlogArticleTag>lambdaQuery()
                .eq(BlogArticleTag::getArticleId, articleId));
        List<Long> ids = distinctIds(tagIds);
        if (ids.isEmpty()) {
            return;
        }
        Long exists = tagMapper.selectCount(Wrappers.<BlogTag>lambdaQuery()
                .in(BlogTag::getId, ids));
        if (exists == null || exists != ids.size()) {
            throw new BizRuntimeException(BizErrors.E23120005);
        }
        List<BlogArticleTag> relations = ids.stream().map(tagId -> {
            BlogArticleTag relation = new BlogArticleTag();
            relation.setArticleId(articleId);
            relation.setTagId(tagId);
            return relation;
        }).toList();
        articleTagMapper.insertBatch(relations);
    }

    /**
     * 查询文章标签ID列表。
     *
     * @param articleId 文章主键
     * @return 标签ID列表
     */
    private List<Long> findTagIds(Long articleId) {
        return articleTagMapper.selectList(Wrappers.<BlogArticleTag>lambdaQuery()
                        .eq(BlogArticleTag::getArticleId, articleId)
                        .select(BlogArticleTag::getTagId))
                .stream()
                .map(BlogArticleTag::getTagId)
                .toList();
    }

    /**
     * 刷新标签关联文章数。
     *
     * @param tagIds 标签ID集合
     */
    private void refreshTagCounts(Collection<Long> tagIds) {
        if (CollectionUtils.isEmpty(tagIds)) {
            return;
        }
        // 只聚合受影响的标签，避免每次文章变更都做全表 GROUP BY
        Set<Long> ids = new HashSet<>(tagIds);
        Map<Long, Integer> countMap = articleTagMapper.countGroupByTagIds(ids).stream()
                .collect(Collectors.toMap(
                        row -> ((Number) row.get("tagId")).longValue(),
                        row -> ((Number) row.get("articleCount")).intValue()));
        for (Long tagId : ids) {
            BlogTag tag = new BlogTag();
            tag.setId(tagId);
            tag.setArticleCount(countMap.getOrDefault(tagId, 0));
            tagMapper.updateById(tag);
        }
    }

    /**
     * 去重并过滤空值。
     *
     * @param ids ID列表
     * @return 去重后的ID列表
     */
    private List<Long> distinctIds(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return new ArrayList<>(ids.stream().filter(java.util.Objects::nonNull).distinct().toList());
    }

    /**
     * 批量转换文章出参。
     *
     * @param articles 文章实体列表
     * @return 文章出参列表
     */
    private List<ArticleVO> toVOList(List<BlogArticle> articles) {
        if (CollectionUtils.isEmpty(articles)) {
            return Collections.emptyList();
        }
        List<Long> articleIds = articles.stream().map(BlogArticle::getId).toList();
        Map<Long, List<Long>> categoryMap = articleCategoryMapper.selectList(
                        Wrappers.<BlogArticleCategory>lambdaQuery()
                                .in(BlogArticleCategory::getArticleId, articleIds)
                                .select(BlogArticleCategory::getArticleId, BlogArticleCategory::getCategoryId))
                .stream()
                .collect(Collectors.groupingBy(BlogArticleCategory::getArticleId,
                        Collectors.mapping(BlogArticleCategory::getCategoryId, Collectors.toList())));
        Map<Long, List<Long>> tagMap = articleTagMapper.selectList(
                        Wrappers.<BlogArticleTag>lambdaQuery()
                                .in(BlogArticleTag::getArticleId, articleIds)
                                .select(BlogArticleTag::getArticleId, BlogArticleTag::getTagId))
                .stream()
                .collect(Collectors.groupingBy(BlogArticleTag::getArticleId,
                        Collectors.mapping(BlogArticleTag::getTagId, Collectors.toList())));
        // 一次 MGET 批量取回展示阅读量（基础阅读量 + Redis 真实阅读量），避免列表逐条访问 Redis。
        List<String> ltUuids = articles.stream()
                .map(article -> String.valueOf(article.getLtUuid()))
                .toList();
        List<Integer> baseViews = articles.stream().map(BlogArticle::getBaseViews).toList();
        List<Long> displayViews = articleViewService.displayViewsBatch(ltUuids, baseViews);

        List<ArticleVO> result = new ArrayList<>(articles.size());
        for (int i = 0; i < articles.size(); i++) {
            BlogArticle article = articles.get(i);
            ArticleVO vo = new ArticleVO();
            BeanUtils.copyProperties(article, vo);
            vo.setCategoryIds(categoryMap.getOrDefault(article.getId(), Collections.emptyList()));
            vo.setTagIds(tagMap.getOrDefault(article.getId(), Collections.emptyList()));
            vo.setViews((int) displayViews.get(i).longValue());
            result.add(vo);
        }
        return result;
    }

    /**
     * 单个文章实体转出参。
     *
     * @param article 文章实体
     * @return 文章出参
     */
    private ArticleVO toVO(BlogArticle article) {
        ArticleVO vo = new ArticleVO();
        BeanUtils.copyProperties(article, vo);
        vo.setCategoryIds(articleCategoryMapper.selectList(Wrappers.<BlogArticleCategory>lambdaQuery()
                        .eq(BlogArticleCategory::getArticleId, article.getId())
                        .select(BlogArticleCategory::getCategoryId))
                .stream()
                .map(BlogArticleCategory::getCategoryId)
                .toList());
        vo.setTagIds(articleTagMapper.selectList(Wrappers.<BlogArticleTag>lambdaQuery()
                        .eq(BlogArticleTag::getArticleId, article.getId())
                        .select(BlogArticleTag::getTagId))
                .stream()
                .map(BlogArticleTag::getTagId)
                .toList());
        return vo;
    }
}
