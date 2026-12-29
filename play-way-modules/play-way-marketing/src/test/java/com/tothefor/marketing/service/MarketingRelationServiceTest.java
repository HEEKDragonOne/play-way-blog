package com.tothefor.marketing.service;

import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.constant.CoreConstants;
import com.tothefor.core.service.UserNicknameProvider;
import com.tothefor.marketing.service.impl.MarketingRelationServiceImpl;
import com.tothefor.relation.api.RelationApi;
import com.tothefor.relation.bo.RelationActivityBO;
import com.tothefor.relation.vo.RelationActivityVO;
import com.tothefor.relation.vo.RelationVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 验证后台关联组件服务业务编码绑定与归属隔离 */
@ExtendWith(MockitoExtension.class)
class MarketingRelationServiceTest {

    @Mock
    private RelationApi relationApi;
    @Mock
    private ObjectProvider<UserNicknameProvider> nicknameProviderProvider;
    @Mock
    private UserNicknameProvider nicknameProvider;

    @InjectMocks
    private MarketingRelationServiceImpl marketingRelationService;

    private static final String BIZ = CoreConstants.DEFAULT_BUSINESS_CODE;
    private static final String RELATION = "C00000001";

    @BeforeEach
    void verifyConstant() {
        assertEquals("tothefor", BIZ);
    }

    private RelationActivityVO activityVO(String businessCode) {
        RelationActivityVO vo = new RelationActivityVO();
        vo.setId(1L);
        vo.setBusinessCode(businessCode);
        vo.setRelationCode(RELATION);
        vo.setActivityName("好友关系");
        vo.setStatus(1);
        return vo;
    }

    @Test
    @DisplayName("列表查询固定使用默认业务编码")
    void listUsesDefaultBusinessCode() {
        when(relationApi.listActivities(BIZ, "好友", 1)).thenReturn(List.of(activityVO(BIZ)));

        assertEquals(1, marketingRelationService.listActivities("好友", 1).size());
        verify(relationApi).listActivities(BIZ, "好友", 1);
    }

    @Test
    @DisplayName("创建时业务编码为空回填默认值")
    void createDefaultsBusinessCode() {
        RelationActivityBO bo = new RelationActivityBO();
        bo.setActivityName("好友关系");
        when(relationApi.createActivity(any(RelationActivityBO.class))).thenReturn(1);

        marketingRelationService.createActivity(bo);

        ArgumentCaptor<RelationActivityBO> captor = ArgumentCaptor.forClass(RelationActivityBO.class);
        verify(relationApi).createActivity(captor.capture());
        assertEquals(BIZ, captor.getValue().getBusinessCode());
    }

    @Test
    @DisplayName("更新时固定业务编码与组件编码，防止篡改")
    void updateLocksBusinessAndRelationCode() {
        RelationActivityBO bo = new RelationActivityBO();
        bo.setId(1L);
        bo.setBusinessCode("other");
        bo.setRelationCode("FORGED");
        bo.setActivityName("好友关系");
        when(relationApi.getActivityById(1L)).thenReturn(activityVO(BIZ));
        when(relationApi.updateActivity(any(RelationActivityBO.class))).thenReturn(1);

        marketingRelationService.updateActivity(bo);

        ArgumentCaptor<RelationActivityBO> captor = ArgumentCaptor.forClass(RelationActivityBO.class);
        verify(relationApi).updateActivity(captor.capture());
        assertEquals(BIZ, captor.getValue().getBusinessCode());
        assertEquals(RELATION, captor.getValue().getRelationCode());
    }

    @Test
    @DisplayName("状态切换、删除与关系操作拒绝其他业务组件")
    void changeStatusAndDeleteRejectOtherBusiness() {
        when(relationApi.getActivityById(1L)).thenReturn(activityVO("other"));

        assertThrows(BizRuntimeException.class, () -> marketingRelationService.changeActivityStatus(1L, 0));
        assertThrows(BizRuntimeException.class, () -> marketingRelationService.deleteActivity(1L));
        assertThrows(BizRuntimeException.class, () -> marketingRelationService.listRelations(1L, null));
        assertThrows(BizRuntimeException.class, () -> marketingRelationService.deleteRelation(1L, "u1", "u2"));
        verify(relationApi, never()).updateStatus(any(), any());
        verify(relationApi, never()).deleteActivity(any(), any());
        verify(relationApi, never()).listRelations(any(), any(), any());
        verify(relationApi, never()).deleteRelation(any(), any(), any(), any());
    }

    @Test
    @DisplayName("删除当前业务组件时按默认业务编码级联清理")
    void deleteOwnedActivity() {
        when(relationApi.getActivityById(1L)).thenReturn(activityVO(BIZ));
        when(relationApi.deleteActivity(BIZ, 1L)).thenReturn(true);

        assertTrue(marketingRelationService.deleteActivity(1L));
        verify(relationApi).deleteActivity(BIZ, 1L);
    }

    @Test
    @DisplayName("查询与解除关系复用当前组件的业务编码与组件编码")
    void manageRelationsUsesOwnedActivity() {
        when(relationApi.getActivityById(1L)).thenReturn(activityVO(BIZ));
        when(relationApi.listRelations(BIZ, RELATION, "u1")).thenReturn(List.of());
        when(relationApi.deleteRelation(BIZ, RELATION, "u1", "u2")).thenReturn(1);

        assertTrue(marketingRelationService.listRelations(1L, "u1").isEmpty());
        assertEquals(1, marketingRelationService.deleteRelation(1L, "u1", "u2"));
    }

    @Test
    @DisplayName("查询关联关系时按双方用户 ID 批量补充昵称")
    void listRelationsFillsNicknames() {
        RelationVO relation = new RelationVO();
        relation.setId(10L);
        relation.setUserId("u1");
        relation.setTargetUserId("u2");
        when(relationApi.getActivityById(1L)).thenReturn(activityVO(BIZ));
        when(relationApi.listRelations(BIZ, RELATION, null)).thenReturn(List.of(relation));
        when(nicknameProviderProvider.getIfAvailable()).thenReturn(nicknameProvider);
        when(nicknameProvider.findNicknames(any())).thenReturn(Map.of("u1", "小明", "u2", "小红"));

        var list = marketingRelationService.listRelations(1L, null);
        assertEquals(1, list.size());
        assertEquals("u1", list.get(0).getUserId());
        assertEquals("小明", list.get(0).getUserNickname());
        assertEquals("u2", list.get(0).getTargetUserId());
        assertEquals("小红", list.get(0).getTargetUserNickname());
    }
}
