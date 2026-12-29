package com.tothefor.marketing.service;

import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.constant.CoreConstants;
import com.tothefor.core.service.LockService;
import com.tothefor.marketing.service.impl.MarketingFollowServiceImpl;
import com.tothefor.marketing.vo.MarketingFollowVO;
import com.tothefor.relation.api.RelationApi;
import com.tothefor.relation.bo.RelationBO;
import com.tothefor.relation.vo.RelationCountVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 前台关注业务单元测试 */
@ExtendWith(MockitoExtension.class)
class MarketingFollowServiceTest {

    @Mock
    private RelationApi relationApi;

    @Mock
    private LockService lockService;

    private MarketingFollowServiceImpl service;

    private static final String BIZ = CoreConstants.DEFAULT_BUSINESS_CODE;
    private static final String CODE = CoreConstants.FOLLOW_RELATION_CODE;

    @BeforeEach
    void setUp() {
        service = new MarketingFollowServiceImpl(relationApi, lockService);
    }

    @Test
    @DisplayName("关注统计按默认业务编码与关注组件编码查询")
    void profileMapsCountsAndFollowed() {
        RelationCountVO count = new RelationCountVO();
        count.setSourceCount(4);
        count.setTargetCount(7);
        when(relationApi.countByUser(BIZ, CODE, "u2")).thenReturn(count);
        when(relationApi.hasRelation(BIZ, CODE, "u1", "u2")).thenReturn(true);

        MarketingFollowVO vo = service.profile("u1", "u2");
        assertEquals(7, vo.getFollowerCount());
        assertEquals(4, vo.getFollowingCount());
        assertTrue(vo.isFollowed());

        MarketingFollowVO guest = service.profile(null, "u2");
        assertFalse(guest.isFollowed());

        MarketingFollowVO self = service.profile("u2", "u2");
        assertFalse(self.isFollowed());
    }

    @Test
    @DisplayName("关注：按关注组件建立关系且已关注时幂等")
    void followUsesFollowComponentAndIsIdempotent() {
        when(relationApi.hasRelation(BIZ, CODE, "u1", "u2")).thenReturn(false);
        when(relationApi.createRelation(any(RelationBO.class))).thenReturn(1);

        service.follow("u1", "u2");

        ArgumentCaptor<RelationBO> captor = ArgumentCaptor.forClass(RelationBO.class);
        verify(relationApi).createRelation(captor.capture());
        assertEquals(BIZ, captor.getValue().getBusinessCode());
        assertEquals(CODE, captor.getValue().getRelationCode());
        assertEquals("u1", captor.getValue().getUserId());
        assertEquals("u2", captor.getValue().getTargetUserId());
        verify(lockService).lock(any(), any(Duration.class));
        verify(lockService).unlock(any());

        when(relationApi.hasRelation(BIZ, CODE, "u1", "u2")).thenReturn(true);
        service.follow("u1", "u2");
        verify(relationApi, times(1)).createRelation(any(RelationBO.class));
    }

    @Test
    @DisplayName("禁止关注或取消关注自己")
    void rejectSelfFollow() {
        assertThrows(BizRuntimeException.class, () -> service.follow("u1", "u1"));
        assertThrows(BizRuntimeException.class, () -> service.unfollow("u1", "u1"));
        verify(relationApi, never()).createRelation(any());
        verify(relationApi, never()).deleteRelation(any(), any(), any(), any());
    }

    @Test
    @DisplayName("取消关注按关注组件编码删除指定方向关系")
    void unfollowUsesFollowComponent() {
        service.unfollow(" u1 ", " u2 ");
        verify(relationApi).deleteRelation(BIZ, CODE, "u1", "u2");
    }
}
