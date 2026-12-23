package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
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
    @DisplayName("管理员可手动停用与恢复分享")
    void setStatusUpdatesStatus() {
        BlogFileCabinet entity = new BlogFileCabinet();
        entity.setId(1L);
        entity.setStatus(1);
        when(mapper.selectById(1L)).thenReturn(entity);

        service.setStatus(1L, 0);
        assertEquals(0, entity.getStatus());
        service.setStatus(1L, 1);
        verify(mapper, times(2)).updateById(entity);
        assertEquals(1, entity.getStatus());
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
}
