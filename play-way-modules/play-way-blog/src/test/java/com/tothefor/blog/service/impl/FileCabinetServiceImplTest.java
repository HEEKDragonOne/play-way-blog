package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tothefor.blog.constant.PortalConstants;
import com.tothefor.blog.mapper.BlogUserMapper;
import com.tothefor.blog.mapper.FileCabinetMapper;
import com.tothefor.blog.pojo.bo.CabinetShareBO;
import com.tothefor.blog.pojo.entity.BlogFileCabinet;
import com.tothefor.blog.pojo.entity.BlogUser;
import com.tothefor.blog.pojo.vo.CabinetDetailVO;
import com.tothefor.blog.pojo.vo.CabinetVO;
import com.tothefor.blog.service.BlogSettingService;
import com.tothefor.blog.service.FileCabinetService;
import com.tothefor.blog.service.PortalUserService;
import com.tothefor.blog.util.CabinetDownloadUtils;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.entity.PageResult;
import com.tothefor.sensitive.core.SensitiveWordEngine;
import com.tothefor.storage.service.StorageService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** 文件柜分享人信息与开关校验测试 */
@DisplayName("文件柜服务测试")
@ExtendWith(MockitoExtension.class)
class FileCabinetServiceImplTest {

    @Mock
    private FileCabinetMapper mapper;

    @Mock
    private BlogUserMapper blogUserMapper;

    @Mock
    private ObjectProvider<StorageService> storageProvider;

    @Mock
    private SensitiveWordEngine sensitiveWordEngine;

    @Mock
    private PortalUserService portalUserService;

    @Mock
    private BlogSettingService settingService;

    @InjectMocks
    private FileCabinetServiceImpl service;

    /** 非 Spring 环境下初始化 MyBatis-Plus 实体缓存，供 LambdaQueryWrapper 使用 */
    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), BlogUser.class);
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), BlogFileCabinet.class);
    }

    @Test
    @DisplayName("前台登录用户分享文本时记录用户 ID 与昵称")
    void shareTextWithLoginUser() {
        BlogUser user = new BlogUser();
        user.setLtUuid(390777053445754880L);
        user.setNickname("林间风");
        when(portalUserService.currentUserOrNull()).thenReturn(user);
        when(settingService.getBoolean(PortalConstants.KEY_CABINET_ENABLED, true)).thenReturn(true);

        CabinetShareBO bo = new CabinetShareBO();
        bo.setText("一段需要保密的文字");
        CabinetVO vo = service.shareText(bo, "127.0.0.1");

        ArgumentCaptor<BlogFileCabinet> captor = ArgumentCaptor.forClass(BlogFileCabinet.class);
        verify(mapper).insert(captor.capture());
        assertEquals("390777053445754880", captor.getValue().getUserId());
        assertEquals("林间风", captor.getValue().getNickname());
        assertEquals("390777053445754880", vo.getUserId());
        assertEquals("林间风", vo.getNickname());
    }

    @Test
    @DisplayName("允许匿名分享时游客记录匿名昵称且用户 ID 留空")
    void shareTextWithGuest() {
        when(portalUserService.currentUserOrNull()).thenReturn(null);
        when(settingService.getBoolean(PortalConstants.KEY_CABINET_ENABLED, true)).thenReturn(true);
        when(settingService.getBoolean(PortalConstants.KEY_CABINET_ANONYMOUS, false)).thenReturn(true);

        CabinetShareBO bo = new CabinetShareBO();
        bo.setText("游客留言");
        CabinetVO vo = service.shareText(bo, "127.0.0.1");

        ArgumentCaptor<BlogFileCabinet> captor = ArgumentCaptor.forClass(BlogFileCabinet.class);
        verify(mapper).insert(captor.capture());
        assertNull(captor.getValue().getUserId());
        assertEquals("匿名用户", captor.getValue().getNickname());
        assertNull(vo.getUserId());
        assertEquals("匿名用户", vo.getNickname());
    }

    @Test
    @DisplayName("关闭分享时拒绝寄文本与传文件")
    void shareBlockedWhenDisabled() {
        when(portalUserService.currentUserOrNull()).thenReturn(null);
        when(settingService.getBoolean(PortalConstants.KEY_CABINET_ENABLED, true)).thenReturn(false);

        CabinetShareBO bo = new CabinetShareBO();
        bo.setText("不允许分享");
        BizRuntimeException textError = assertThrows(BizRuntimeException.class,
                () -> service.shareText(bo, "127.0.0.1"));
        assertTrue(textError.getMessage().contains("暂未开放"));

        BizRuntimeException fileError = assertThrows(BizRuntimeException.class,
                () -> service.uploadFile(null, 24, 1, "127.0.0.1"));
        assertTrue(fileError.getMessage().contains("暂未开放"));
        verify(mapper, never()).insert(any(BlogFileCabinet.class));
        verify(storageProvider, never()).getIfAvailable();
    }

    @Test
    @DisplayName("禁止匿名分享时游客寄件需要登录")
    void guestBlockedWhenAnonymousDisabled() {
        when(portalUserService.currentUserOrNull()).thenReturn(null);
        when(settingService.getBoolean(PortalConstants.KEY_CABINET_ENABLED, true)).thenReturn(true);
        when(settingService.getBoolean(PortalConstants.KEY_CABINET_ANONYMOUS, false)).thenReturn(false);

        CabinetShareBO bo = new CabinetShareBO();
        bo.setText("游客留言");
        BizRuntimeException error = assertThrows(BizRuntimeException.class,
                () -> service.shareText(bo, "127.0.0.1"));
        assertTrue(error.getMessage().contains("请先登录"));
        verify(mapper, never()).insert(any(BlogFileCabinet.class));
    }

    @Test
    @DisplayName("上传文件使用 cabinet 模块前缀存储")
    void uploadFileUsesCabinetModule() throws Exception {
        StorageService storage = mock(StorageService.class);
        when(storageProvider.getIfAvailable()).thenReturn(storage);
        when(storage.upload(any(), anyLong(), any(), any(), eq("cabinet")))
                .thenReturn("cabinet/2026/12/8f3c2a1e9b7d4c6ea2f15d0e9b7c4a21.txt");
        when(portalUserService.currentUserOrNull()).thenReturn(null);
        when(settingService.getBoolean(PortalConstants.KEY_CABINET_ENABLED, true)).thenReturn(true);
        when(settingService.getBoolean(PortalConstants.KEY_CABINET_ANONYMOUS, false)).thenReturn(true);

        MultipartFile file = mock(MultipartFile.class);
        when(file.getSize()).thenReturn(5L);
        when(file.getOriginalFilename()).thenReturn("notes.txt");
        when(file.getContentType()).thenReturn("text/plain");
        when(file.getInputStream()).thenReturn(
                new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)));
        CabinetVO vo = service.uploadFile(file, 24, 1, "127.0.0.1");

        ArgumentCaptor<BlogFileCabinet> captor = ArgumentCaptor.forClass(BlogFileCabinet.class);
        verify(mapper).insert(captor.capture());
        assertEquals("cabinet/2026/12/8f3c2a1e9b7d4c6ea2f15d0e9b7c4a21.txt", captor.getValue().getObjectKey());
        assertEquals("notes.txt", vo.getTitle());
        verify(storage).upload(any(), eq(5L), eq("text/plain"), eq("notes.txt"), eq("cabinet"));
    }

    @Test
    @DisplayName("管理端分页按 user_id 展示用户表实时昵称，覆盖历史快照")
    void pageAdminUsesRealtimeNickname() {
        BlogFileCabinet entity = new BlogFileCabinet();
        entity.setId(1L);
        entity.setUserId("390777053445754880");
        entity.setNickname("历史旧昵称");
        Page<BlogFileCabinet> page = new Page<>(1, 20);
        page.setRecords(List.of(entity));
        page.setTotal(1);
        when(mapper.selectCabinetPage(any(), any(), any())).thenReturn(page);
        BlogUser currentUser = new BlogUser();
        currentUser.setLtUuid(390777053445754880L);
        currentUser.setNickname("实时新昵称");
        when(blogUserMapper.selectList(any())).thenReturn(List.of(currentUser));

        PageResult<CabinetVO> result = service.pageAdmin(1, 20, null, false);
        assertEquals(1, result.getRecords().size());
        assertEquals("390777053445754880", result.getRecords().get(0).getUserId());
        assertEquals("实时新昵称", result.getRecords().get(0).getNickname());
    }

    @Test
    @DisplayName("匿名分享展示匿名用户且不查询用户表")
    void pageAdminGuestKeepsAnonymousNickname() {
        BlogFileCabinet entity = new BlogFileCabinet();
        entity.setId(2L);
        entity.setNickname("匿名用户");
        Page<BlogFileCabinet> page = new Page<>(1, 20);
        page.setRecords(List.of(entity));
        page.setTotal(1);
        when(mapper.selectCabinetPage(any(), any(), any())).thenReturn(page);

        PageResult<CabinetVO> result = service.pageAdmin(1, 20, null, false);
        assertEquals("匿名用户", result.getRecords().get(0).getNickname());
        verifyNoInteractions(blogUserMapper);
    }

    @Test
    @DisplayName("管理端查看文本分享内容不消耗取件次数")
    void getContentForAdminReturnsText() {
        BlogFileCabinet entity = new BlogFileCabinet();
        entity.setId(1L);
        entity.setCode("ABC234");
        entity.setTitle("便签");
        entity.setContentType("TEXT");
        entity.setTextContent("完整文本内容");
        entity.setStatus(0);
        when(mapper.selectById(1L)).thenReturn(entity);

        CabinetDetailVO detail = service.getContentForAdmin(1L);
        assertEquals("ABC234", detail.getCode());
        assertEquals("完整文本内容", detail.getText());
        verify(mapper, never()).consumeView(any());
    }

    @Test
    @DisplayName("管理端下载文件分享不消耗取件次数")
    void openFileForAdminDoesNotConsumeView() {
        BlogFileCabinet entity = new BlogFileCabinet();
        entity.setId(2L);
        entity.setCode("ABC235");
        entity.setTitle("notes.txt");
        entity.setContentType("FILE");
        entity.setObjectKey("cabinet/2026/12/abc.txt");
        entity.setMimeType("text/plain");
        entity.setFileSize(5L);
        when(mapper.selectById(2L)).thenReturn(entity);
        StorageService storage = mock(StorageService.class);
        when(storageProvider.getIfAvailable()).thenReturn(storage);
        when(storage.download("cabinet/2026/12/abc.txt"))
                .thenReturn(new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)));

        FileCabinetService.CabinetFile file = service.openFileForAdmin(2L);
        assertEquals("notes.txt", file.title());
        assertEquals("text/plain", file.mimeType());
        verify(mapper, never()).consumeView(any());
    }

    @Test
    @DisplayName("管理端查看不存在的分享抛出业务异常")
    void getContentForAdminMissingThrows() {
        assertThrows(BizRuntimeException.class, () -> service.getContentForAdmin(999L));
    }

    @Test
    @DisplayName("管理员可手动停用与恢复分享且只更新状态列")
    void setStatusUpdatesStatus() {
        when(mapper.update(eq(null), any())).thenReturn(1);

        service.setStatus(1L, 0);
        service.setStatus(1L, 1);

        verify(mapper, times(2)).update(eq(null), any());
        verify(mapper, never()).updateById(any(BlogFileCabinet.class));
        verify(mapper, never()).selectById(anyLong());
    }

    @Test
    @DisplayName("非法状态或空 ID 拒绝设置")
    void setStatusRejectsInvalidInput() {
        assertThrows(BizRuntimeException.class, () -> service.setStatus(null, 0));
        assertThrows(BizRuntimeException.class, () -> service.setStatus(1L, 2));
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("已停用的分享无法取件并给出明确提示")
    void getInfoBlockedWhenDisabled() {
        BlogFileCabinet entity = new BlogFileCabinet();
        entity.setCode("ABC234");
        entity.setStatus(0);
        when(mapper.selectOne(any())).thenReturn(entity);

        BizRuntimeException error = assertThrows(BizRuntimeException.class,
                () -> service.getInfo("ABC234"));
        assertTrue(error.getMessage().contains("已被管理员停用"));
    }

    @Test
    @DisplayName("管理端分页出参包含状态字段")
    void pageAdminIncludesStatus() {
        BlogFileCabinet entity = new BlogFileCabinet();
        entity.setId(3L);
        entity.setStatus(0);
        Page<BlogFileCabinet> page = new Page<>(1, 20);
        page.setRecords(List.of(entity));
        page.setTotal(1);
        when(mapper.selectCabinetPage(any(), any(), any())).thenReturn(page);

        PageResult<CabinetVO> result = service.pageAdmin(1, 20, null, false);
        assertEquals(0, result.getRecords().get(0).getStatus());
    }

    @Test
    @DisplayName("匿名分享取件元信息展示匿名用户且不查用户表")
    void getInfoWithGuestKeepsAnonymousNickname() {
        BlogFileCabinet entity = new BlogFileCabinet();
        entity.setCode("ABC234");
        entity.setStatus(1);
        entity.setNickname("匿名用户");
        when(mapper.selectOne(any())).thenReturn(entity);

        CabinetVO vo = service.getInfo("ABC234");
        assertEquals("匿名用户", vo.getNickname());
        verifyNoInteractions(blogUserMapper);
    }

    @Test
    @DisplayName("取件元信息按 user_id 展示用户表实时昵称")
    void getInfoUsesRealtimeNickname() {
        BlogFileCabinet entity = new BlogFileCabinet();
        entity.setCode("ABC234");
        entity.setUserId("390777053445754880");
        entity.setNickname("历史旧昵称");
        when(mapper.selectOne(any())).thenReturn(entity);
        BlogUser currentUser = new BlogUser();
        currentUser.setNickname("实时新昵称");
        when(blogUserMapper.selectOne(any())).thenReturn(currentUser);

        CabinetVO vo = service.getInfo("ABC234");
        assertEquals("实时新昵称", vo.getNickname());
    }

    @Test
    @DisplayName("口令唯一约束冲突时自动换码重试")
    void insertRetriesOnDuplicateCode() {
        when(portalUserService.currentUserOrNull()).thenReturn(null);
        when(settingService.getBoolean(PortalConstants.KEY_CABINET_ENABLED, true)).thenReturn(true);
        when(settingService.getBoolean(PortalConstants.KEY_CABINET_ANONYMOUS, false)).thenReturn(true);
        when(mapper.insert(any(BlogFileCabinet.class)))
                .thenThrow(new DuplicateKeyException("duplicate key"))
                .thenReturn(1);

        CabinetShareBO bo = new CabinetShareBO();
        bo.setText("重试口令内容");
        CabinetVO vo = service.shareText(bo, "127.0.0.1");

        assertEquals(6, vo.getCode().length());
        verify(mapper, times(2)).insert(any(BlogFileCabinet.class));
    }

    @Test
    @DisplayName("标题与文件名同样执行敏感词校验")
    void sensitiveWordCheckCoversTitleAndFilename() {
        when(portalUserService.currentUserOrNull()).thenReturn(null);
        when(settingService.getBoolean(PortalConstants.KEY_CABINET_ENABLED, true)).thenReturn(true);
        when(settingService.getBoolean(PortalConstants.KEY_CABINET_ANONYMOUS, false)).thenReturn(true);
        when(sensitiveWordEngine.contains(anyString())).thenReturn(false);
        when(sensitiveWordEngine.contains("违禁标题")).thenReturn(true);
        when(sensitiveWordEngine.contains("违禁文件.txt")).thenReturn(true);

        CabinetShareBO bo = new CabinetShareBO();
        bo.setTitle("违禁标题");
        bo.setText("正常正文");
        assertThrows(BizRuntimeException.class, () -> service.shareText(bo, "127.0.0.1"));

        MultipartFile file = mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn("违禁文件.txt");
        assertThrows(BizRuntimeException.class,
                () -> service.uploadFile(file, 24, 1, "127.0.0.1"));
        verify(storageProvider, never()).getIfAvailable();
        verify(mapper, never()).insert(any(BlogFileCabinet.class));
    }

    @Test
    @DisplayName("元信息查询不读取 text_content 大字段")
    void getInfoSelectsWithoutTextContent() {
        BlogFileCabinet entity = new BlogFileCabinet();
        entity.setCode("ABC234");
        entity.setStatus(1);
        @SuppressWarnings("rawtypes")
        ArgumentCaptor<Wrapper> captor = ArgumentCaptor.forClass(Wrapper.class);
        when(mapper.selectOne(captor.capture())).thenReturn(entity);

        service.getInfo("ABC234");

        String sqlSegment = captor.getValue().getSqlSegment();
        assertFalse(sqlSegment.contains("text_content"));
        assertTrue(sqlSegment.contains("code"));
    }

    @Test
    @DisplayName("文件读取失败时返还已扣取的取件次数")
    void openFileRefundsViewWhenStorageFails() {
        BlogFileCabinet entity = new BlogFileCabinet();
        entity.setCode("ABC234");
        entity.setStatus(1);
        entity.setContentType("FILE");
        entity.setObjectKey("cabinet/2026/12/abc.txt");
        entity.setMimeType("text/plain");
        when(mapper.selectOne(any())).thenReturn(entity);
        when(mapper.consumeView("ABC234")).thenReturn(1);
        when(storageProvider.getIfAvailable()).thenReturn(null);

        assertThrows(BizRuntimeException.class, () -> service.openFile("ABC234"));
        verify(mapper).refundView("ABC234");
    }

    @Test
    @DisplayName("失效清理分批批量删除并清理对象")
    void clearInvalidUsesBatchDelete() {
        BlogFileCabinet first = new BlogFileCabinet();
        first.setId(1L);
        first.setObjectKey("cabinet/2026/12/first.txt");
        BlogFileCabinet second = new BlogFileCabinet();
        second.setId(2L);
        when(mapper.selectInvalid(any(), eq(200))).thenReturn(List.of(first, second));
        when(mapper.deleteByIds(any())).thenReturn(2);
        StorageService storage = mock(StorageService.class);
        when(storageProvider.getIfAvailable()).thenReturn(storage);

        assertEquals(2, service.clearInvalid());
        verify(mapper, never()).selectById(anyLong());
        verify(mapper, never()).deleteById(anyLong());
        verify(storage).delete("cabinet/2026/12/first.txt");
    }

    @Test
    @DisplayName("下载危险 MIME 统一降级为二进制并禁止嗅探")
    void safeContentTypeBlocksActiveTypes() {
        assertEquals("application/octet-stream", CabinetDownloadUtils.safeContentType("text/html; charset=UTF-8"));
        assertEquals("application/octet-stream", CabinetDownloadUtils.safeContentType("image/svg+xml"));
        assertEquals("application/pdf", CabinetDownloadUtils.safeContentType("APPLICATION/PDF"));
        assertEquals("application/octet-stream", CabinetDownloadUtils.safeContentType(null));
    }
}
