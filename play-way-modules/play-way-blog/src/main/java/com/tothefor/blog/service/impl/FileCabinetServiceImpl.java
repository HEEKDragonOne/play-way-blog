package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tothefor.blog.constant.PortalConstants;
import com.tothefor.blog.mapper.BlogUserMapper;
import com.tothefor.blog.mapper.FileCabinetMapper;
import com.tothefor.blog.pojo.bo.CabinetShareBO;
import com.tothefor.blog.pojo.entity.BlogFileCabinet;
import com.tothefor.blog.pojo.entity.BlogUser;
import com.tothefor.blog.pojo.vo.CabinetContentVO;
import com.tothefor.blog.pojo.vo.CabinetDetailVO;
import com.tothefor.blog.pojo.vo.CabinetVO;
import com.tothefor.blog.service.BlogSettingService;
import com.tothefor.blog.service.FileCabinetService;
import com.tothefor.blog.service.PortalUserService;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.entity.PageResult;
import com.tothefor.core.util.MapstructUtils;
import com.tothefor.sensitive.core.SensitiveWordEngine;
import com.tothefor.storage.service.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 文件柜分享服务实现 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileCabinetServiceImpl implements FileCabinetService {

    /** 文件体积上限 50MB */
    private static final long MAX_FILE_SIZE = 50L * 1024 * 1024;

    /** 文本体积上限 100KB */
    private static final int MAX_TEXT_BYTES = 100 * 1024;

    /** 可选有效期（小时），0 表示永久 */
    private static final Set<Integer> ALLOWED_EXPIRE_HOURS = Set.of(1, 24, 168, 720, 0);

    /** 可选取件次数，0 表示不限 */
    private static final Set<Integer> ALLOWED_MAX_VIEWS = Set.of(1, 5, 10, 0);

    /** 口令字符集，去掉易混淆的 0/O/1/I */
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    /** 口令长度 */
    private static final int CODE_LEN = 6;

    /** 合法扩展名：1~10 位字母或数字 */
    private static final String VALID_EXT_REGEX = "[a-z0-9]{1,10}";

    /** 游客昵称，与博客评论保持一致 */
    private static final String ANONYMOUS_NICKNAME = "匿名用户";

    /** 文件柜对象存储模块前缀，与文章图片区分 */
    private static final String OBJECT_MODULE = "cabinet";

    /** 单次失效清理上限，避免一次性拉回全表 */
    private static final int CLEAR_BATCH_LIMIT = 200;

    /** 唯一口令冲突重试次数 */
    private static final int CODE_INSERT_RETRIES = 5;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final FileCabinetMapper mapper;

    private final BlogUserMapper blogUserMapper;

    private final ObjectProvider<StorageService> storageProvider;

    private final SensitiveWordEngine sensitiveWordEngine;

    private final PortalUserService portalUserService;

    private final BlogSettingService settingService;

    @Override
    public CabinetVO shareText(CabinetShareBO bo, String ip) {
        BlogUser shareUser = portalUserService.currentUserOrNull();
        assertSharingAllowed(shareUser == null);
        if (bo == null || !StringUtils.hasText(bo.getText())) {
            throw new BizRuntimeException("分享内容不能为空");
        }
        String text = bo.getText();
        if (text.getBytes(StandardCharsets.UTF_8).length > MAX_TEXT_BYTES) {
            throw new BizRuntimeException("文本内容不能超过 100KB");
        }
        String title = StringUtils.hasText(bo.getTitle()) ? bo.getTitle().trim() : "文本便签";
        assertSensitiveWordsClean(text, title);
        LocalDateTime expireTime = resolveExpireTime(bo.getExpireHours());
        Integer maxViews = resolveMaxViews(bo.getMaxViews());

        BlogFileCabinet entity = new BlogFileCabinet();
        entity.setTitle(truncate(title, 255));
        entity.setContentType("TEXT");
        entity.setTextContent(text);
        entity.setFileSize((long) text.getBytes(StandardCharsets.UTF_8).length);
        entity.setExpireTime(expireTime);
        entity.setMaxViews(maxViews);
        entity.setViews(0);
        entity.setStatus(1);
        entity.setUploadIp(ip);
        applyShareUser(entity, shareUser);
        insertWithRetry(entity);
        return toVO(entity, displayName(shareUser));
    }

    @Override
    public CabinetVO uploadFile(MultipartFile file, Integer expireHours, Integer maxViews, String ip) {
        BlogUser shareUser = portalUserService.currentUserOrNull();
        assertSharingAllowed(shareUser == null);
        if (file == null || file.isEmpty()) {
            throw new BizRuntimeException("请选择要上传的文件");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BizRuntimeException("文件大小不能超过 50MB");
        }
        String originalName = StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename().replaceAll("[\\r\\n\"\\\\/:*?<>|]", "_")
                : "file";
        assertSensitiveWordsClean(originalName);
        String title = truncate(originalName, 255);
        LocalDateTime expireTime = resolveExpireTime(expireHours);
        Integer limit = resolveMaxViews(maxViews);
        String contentType = StringUtils.hasText(file.getContentType())
                ? file.getContentType() : "application/octet-stream";

        String objectKey = null;
        try {
            StorageService storage = requireStorage();
            objectKey = storage.upload(file.getInputStream(), file.getSize(), contentType, title, OBJECT_MODULE);
            BlogFileCabinet entity = new BlogFileCabinet();
            entity.setTitle(title);
            entity.setContentType("FILE");
            entity.setObjectKey(objectKey);
            entity.setMimeType(contentType);
            entity.setFileSize(file.getSize());
            entity.setExt(extractExt(title));
            entity.setExpireTime(expireTime);
            entity.setMaxViews(limit);
            entity.setViews(0);
            entity.setStatus(1);
            entity.setUploadIp(ip);
            applyShareUser(entity, shareUser);
            insertWithRetry(entity);
            return toVO(entity, displayName(shareUser));
        } catch (Exception e) {
            // 对象存储与数据库无法共用本地事务，落库失败时补偿删除已上传对象
            if (objectKey != null) {
                deleteObjectQuietly(objectKey);
            }
            if (e instanceof BizRuntimeException biz) {
                throw biz;
            }
            throw new BizRuntimeException("上传失败：" + e.getMessage());
        }
    }

    @Override
    public CabinetVO getInfo(String code) {
        return toVO(getByCode(code));
    }

    @Override
    public CabinetContentVO consumeText(String code) {
        // 仅在真正读取文本时才带出 text_content 大字段
        BlogFileCabinet entity = getByCode(code, true);
        if (!"TEXT".equals(entity.getContentType())) {
            throw new BizRuntimeException("该口令对应的是文件，请使用下载");
        }
        if (mapper.consumeView(entity.getCode()) != 1) {
            throw new BizRuntimeException("该分享已过期或已取完");
        }
        CabinetContentVO vo = new CabinetContentVO();
        vo.setCode(entity.getCode());
        vo.setTitle(entity.getTitle());
        vo.setText(entity.getTextContent());
        return vo;
    }

    @Override
    public CabinetFile openFile(String code) {
        BlogFileCabinet entity = getByCode(code);
        if (!"FILE".equals(entity.getContentType())) {
            throw new BizRuntimeException("该口令对应的是文本，请直接查看");
        }
        if (mapper.consumeView(entity.getCode()) != 1) {
            throw new BizRuntimeException("该分享已过期或已取完");
        }
        try {
            StorageService storage = requireStorage();
            InputStream stream = storage.download(entity.getObjectKey());
            if (stream == null) {
                throw new BizRuntimeException("文件对象不存在");
            }
            return new CabinetFile(entity.getTitle(), entity.getMimeType(), entity.getFileSize(), stream);
        } catch (Exception e) {
            mapper.refundView(entity.getCode());
            throw new BizRuntimeException("文件读取失败：" + e.getMessage());
        }
    }

    /** 文件流传输中断时返还一次取件额度，由下载接口在异常分支调用 */
    @Override
    public void refundView(String code) {
        if (StringUtils.hasText(code)) {
            mapper.refundView(code.trim().toUpperCase(Locale.ROOT));
        }
    }

    @Override
    public PageResult<CabinetVO> pageAdmin(int pageNum, int pageSize, String keyword, Boolean onlyInvalid) {
        int safePageNum = Math.max(1, pageNum);
        int safePageSize = Math.max(1, Math.min(pageSize, 100));
        String word = StringUtils.hasText(keyword) ? keyword.trim() : null;
        Page<BlogFileCabinet> page = mapper.selectCabinetPage(
                new Page<>(safePageNum, safePageSize), word, onlyInvalid);
        // 按 user_id 批量从用户表取实时昵称，避免 N+1 查询
        Map<String, String> nicknameMap = resolveRealtimeNicknames(page.getRecords());
        List<CabinetVO> list = page.getRecords().stream()
                .map(entity -> toVO(entity, nicknameMap.get(entity.getUserId())))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public CabinetDetailVO getContentForAdmin(Long id) {
        BlogFileCabinet entity = requireById(id);
        CabinetDetailVO vo = new CabinetDetailVO();
        vo.setId(entity.getId());
        vo.setCode(entity.getCode());
        vo.setTitle(entity.getTitle());
        vo.setContentType(entity.getContentType());
        vo.setMimeType(entity.getMimeType());
        vo.setFileSize(entity.getFileSize());
        if ("TEXT".equals(entity.getContentType())) {
            vo.setText(entity.getTextContent());
        }
        return vo;
    }

    @Override
    public CabinetFile openFileForAdmin(Long id) {
        BlogFileCabinet entity = requireById(id);
        if (!"FILE".equals(entity.getContentType())) {
            throw new BizRuntimeException("该分享为文本，请直接查看内容");
        }
        if (!StringUtils.hasText(entity.getObjectKey())) {
            throw new BizRuntimeException("文件对象不存在");
        }
        StorageService storage = requireStorage();
        try {
            InputStream stream = storage.download(entity.getObjectKey());
            return new CabinetFile(entity.getTitle(), entity.getMimeType(), entity.getFileSize(), stream);
        } catch (Exception e) {
            throw new BizRuntimeException("文件读取失败：" + e.getMessage());
        }
    }

    @Override
    public void setStatus(Long id, Integer status) {
        if (id == null || !Integer.valueOf(0).equals(status) && !Integer.valueOf(1).equals(status)) {
            throw new BizRuntimeException("分享状态不合法");
        }
        // 只更新 status 单列，避免整行 updateById 覆盖并发原子递增的 views
        int rows = mapper.update(null, Wrappers.<BlogFileCabinet>lambdaUpdate()
                .eq(BlogFileCabinet::getId, id)
                .set(BlogFileCabinet::getStatus, status));
        if (rows != 1) {
            throw new BizRuntimeException("分享记录不存在");
        }
    }

    @Override
    public void delete(Long id) {
        BlogFileCabinet entity = requireById(id);
        mapper.deleteById(id);
        deleteObjectQuietly(entity.getObjectKey());
    }

    @Override
    public int clearInvalid() {
        List<BlogFileCabinet> list = mapper.selectInvalid(LocalDateTime.now(), CLEAR_BATCH_LIMIT);
        if (list.isEmpty()) {
            return 0;
        }
        // 一次批量删除，避免逐条 selectById 造成 N+1
        int deleted = mapper.deleteByIds(list.stream().map(BlogFileCabinet::getId).toList());
        for (BlogFileCabinet entity : list) {
            deleteObjectQuietly(entity.getObjectKey());
        }
        return deleted;
    }

    /** 清理对象存储文件；失败仅记录带 objectKey 的告警，便于人工补偿 */
    private void deleteObjectQuietly(String objectKey) {
        if (!StringUtils.hasText(objectKey)) {
            return;
        }
        try {
            StorageService storage = storageProvider.getIfAvailable();
            if (storage != null) {
                storage.delete(objectKey);
            }
        } catch (Exception e) {
            log.warn("文件柜对象清理失败，请人工补偿 objectKey={}: {}", objectKey, e.getMessage());
        }
    }

    /** 按主键查询，不存在时抛业务异常 */
    private BlogFileCabinet requireById(Long id) {
        BlogFileCabinet entity = id == null ? null : mapper.selectById(id);
        if (entity == null) {
            throw new BizRuntimeException("分享记录不存在");
        }
        return entity;
    }

    /** 按口令查询，不存在或已删除时抛业务异常；默认不读取 text_content 大字段 */
    private BlogFileCabinet getByCode(String code) {
        return getByCode(code, false);
    }

    private BlogFileCabinet getByCode(String code, boolean withText) {
        String normalized = StringUtils.hasText(code)
                ? code.trim().toUpperCase(Locale.ROOT) : "";
        if (normalized.length() != CODE_LEN || !normalized.matches("[" + CODE_CHARS + "]+")) {
            throw new BizRuntimeException("取件口令不存在");
        }
        LambdaQueryWrapper<BlogFileCabinet> query = Wrappers.<BlogFileCabinet>lambdaQuery()
                .eq(BlogFileCabinet::getCode, normalized)
                .last("LIMIT 1");
        if (!withText) {
            query.select(BlogFileCabinet::getId, BlogFileCabinet::getCode, BlogFileCabinet::getTitle,
                    BlogFileCabinet::getContentType, BlogFileCabinet::getObjectKey,
                    BlogFileCabinet::getMimeType, BlogFileCabinet::getFileSize, BlogFileCabinet::getExt,
                    BlogFileCabinet::getExpireTime, BlogFileCabinet::getMaxViews, BlogFileCabinet::getViews,
                    BlogFileCabinet::getStatus, BlogFileCabinet::getUploadIp,
                    BlogFileCabinet::getCreateTime, BlogFileCabinet::getUpdateTime,
                    BlogFileCabinet::getUserId, BlogFileCabinet::getNickname);
        }
        BlogFileCabinet entity = mapper.selectOne(query);
        if (entity == null) {
            throw new BizRuntimeException("取件口令不存在");
        }
        if (Integer.valueOf(0).equals(entity.getStatus())) {
            throw new BizRuntimeException("该分享已被管理员停用，无法取件");
        }
        return entity;
    }

    /** 依赖唯一约束原子抢占口令，冲突时换码重试，避免先查后插的并发竞态 */
    private void insertWithRetry(BlogFileCabinet entity) {
        for (int i = 0; i < CODE_INSERT_RETRIES; i++) {
            entity.setCode(randomCode());
            try {
                mapper.insert(entity);
                return;
            } catch (DuplicateKeyException e) {
                log.debug("文件柜口令冲突，重试第 {} 次", i + 1);
            }
        }
        throw new BizRuntimeException("取件口令生成失败，请重试");
    }

    /** 生成 6 位随机口令 */
    private String randomCode() {
        StringBuilder sb = new StringBuilder(CODE_LEN);
        for (int j = 0; j < CODE_LEN; j++) {
            sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }

    /** 校验文本与标题（含文件名）是否命中敏感词 */
    private void assertSensitiveWordsClean(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value) && sensitiveWordEngine.contains(value)) {
                throw new BizRuntimeException("内容包含违规词，无法分享");
            }
        }
    }

    /** 校验并换算有效期 */
    private LocalDateTime resolveExpireTime(Integer expireHours) {
        int hours = expireHours == null ? 24 : expireHours;
        if (!ALLOWED_EXPIRE_HOURS.contains(hours)) {
            throw new BizRuntimeException("有效期不合法");
        }
        return hours == 0 ? null : LocalDateTime.now().plusHours(hours);
    }

    /** 校验并换算取件次数 */
    private Integer resolveMaxViews(Integer maxViews) {
        int limit = maxViews == null ? 1 : maxViews;
        if (!ALLOWED_MAX_VIEWS.contains(limit)) {
            throw new BizRuntimeException("取件次数不合法");
        }
        return limit == 0 ? null : limit;
    }

    /** 取存储服务，未启用时给出明确提示 */
    private StorageService requireStorage() {
        StorageService storage = storageProvider.getIfAvailable();
        if (storage == null) {
            throw new BizRuntimeException("文件存储未启用，请配置对象存储服务");
        }
        return storage;
    }

    /** 提取安全扩展名 */
    private String extractExt(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        String ext = filename.substring(dot + 1).toLowerCase(Locale.ROOT);
        return ext.matches(VALID_EXT_REGEX) ? ext : "";
    }

    /** 校验文件柜分享总开关与匿名分享开关 */
    private void assertSharingAllowed(boolean anonymous) {
        if (!settingService.getBoolean(PortalConstants.KEY_CABINET_ENABLED, true)) {
            throw new BizRuntimeException("文件柜分享暂未开放");
        }
        if (anonymous && !settingService.getBoolean(PortalConstants.KEY_CABINET_ANONYMOUS, false)) {
            throw new BizRuntimeException("请先登录后再分享");
        }
    }

    /** 回填分享人用户 ID 与昵称；游客仅记录匿名昵称，用户 ID 留空 */
    private void applyShareUser(BlogFileCabinet entity, BlogUser shareUser) {
        if (shareUser == null) {
            entity.setNickname(ANONYMOUS_NICKNAME);
            return;
        }
        entity.setUserId(String.valueOf(shareUser.getLtUuid()));
        entity.setNickname(truncate(displayName(shareUser), 64));
    }

    /** 用户展示名：优先 nickname，空则回退 username */
    private String displayName(BlogUser user) {
        if (user == null) {
            return null;
        }
        return StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
    }

    /** 按 user_id 从用户表实时取展示名，查不到返回 null（由调用方回退历史快照） */
    private String resolveRealtimeNickname(String userId) {
        Long ltUuid = parseUserId(userId);
        if (ltUuid == null) {
            return null;
        }
        BlogUser user = blogUserMapper.selectOne(Wrappers.<BlogUser>lambdaQuery()
                .select(BlogUser::getNickname, BlogUser::getUsername)
                .eq(BlogUser::getLtUuid, ltUuid)
                .last("LIMIT 1"));
        return displayName(user);
    }

    /** 批量按 user_id 从用户表取实时展示名，key 为 user_id 字符串 */
    private Map<String, String> resolveRealtimeNicknames(List<BlogFileCabinet> entities) {
        List<Long> ltUuids = entities.stream()
                .map(BlogFileCabinet::getUserId)
                .filter(StringUtils::hasText)
                .map(this::parseUserId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<String, String> result = new HashMap<>();
        if (ltUuids.isEmpty()) {
            return result;
        }
        List<BlogUser> users = blogUserMapper.selectList(Wrappers.<BlogUser>lambdaQuery()
                .select(BlogUser::getLtUuid, BlogUser::getNickname, BlogUser::getUsername)
                .in(BlogUser::getLtUuid, ltUuids));
        for (BlogUser user : users) {
            if (user.getLtUuid() == null) {
                continue;
            }
            String name = displayName(user);
            if (StringUtils.hasText(name)) {
                result.put(String.valueOf(user.getLtUuid()), name);
            }
        }
        return result;
    }

    /** 解析 user_id 为 lt_uuid，空值或非法值返回 null */
    private Long parseUserId(String userId) {
        if (!StringUtils.hasText(userId)) {
            return null;
        }
        try {
            return Long.valueOf(userId.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 截断超长文本 */
    private String truncate(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }

    /** 实体转出参，附带失效标记；登录用户展示用户表实时昵称 */
    private CabinetVO toVO(BlogFileCabinet entity) {
        return toVO(entity, resolveRealtimeNickname(entity.getUserId()));
    }

    private CabinetVO toVO(BlogFileCabinet entity, String realtimeNickname) {
        CabinetVO vo = MapstructUtils.convert(entity, CabinetVO.class);
        boolean expired = entity.getExpireTime() != null
                && !entity.getExpireTime().isAfter(LocalDateTime.now());
        boolean exhausted = entity.getMaxViews() != null
                && entity.getViews() != null && entity.getViews() >= entity.getMaxViews();
        vo.setExpired(expired);
        vo.setExhausted(exhausted);
        if (StringUtils.hasText(realtimeNickname)) {
            vo.setNickname(realtimeNickname);
        }
        return vo;
    }
}
