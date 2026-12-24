package com.tothefor.marketing.service;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.bo.AwardPoolStatusBO;
import com.tothefor.award.bo.AwardRuleBO;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.award.vo.AwardRuleVO;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.marketing.constant.MarketingConstants;
import com.tothefor.marketing.service.impl.MarketingAwardServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 验证后台奖池与规则服务所有调用均使用默认业务编码，并做归属隔离。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class MarketingAwardServiceTest {

    @Mock
    private AwardApi awardApi;

    @InjectMocks
    private MarketingAwardServiceImpl marketingAwardService;

    private static final String BIZ = MarketingConstants.DEFAULT_BUSINESS_CODE;

    @BeforeEach
    void verifyConstant() {
        assertEquals("tothefor", BIZ);
    }

    private AwardPoolVO poolVO(String businessCode) {
        AwardPoolVO vo = new AwardPoolVO();
        vo.setId(1L);
        vo.setBusinessCode(businessCode);
        vo.setPoolCode("A00000001");
        vo.setPoolName("测试奖池");
        vo.setStatus(1);
        return vo;
    }

    private AwardRuleVO ruleVO(String businessCode) {
        AwardRuleVO vo = new AwardRuleVO();
        vo.setId(10L);
        vo.setBusinessCode(businessCode);
        vo.setPoolCode("A00000001");
        vo.setRuleCode("R00000001");
        vo.setGoodsCode("points_10");
        return vo;
    }

    @Test
    @DisplayName("列表查询固定使用默认业务编码")
    void listUsesDefaultBusinessCode() {
        when(awardApi.listPoolsByCondition(BIZ, null, null)).thenReturn(List.of(poolVO(BIZ)));

        assertEquals(1, marketingAwardService.listPools().size());
        verify(awardApi).listPoolsByCondition("tothefor", null, null);
    }

    @Test
    @DisplayName("创建奖池覆盖业务编码与 id，并清空池编码交由后端生成")
    void createOverridesBusinessCode() {
        AwardPoolBO bo = new AwardPoolBO();
        bo.setId(99L);
        bo.setBusinessCode("other");
        bo.setPoolCode("A88888888");
        bo.setPoolName("新奖池");
        when(awardApi.createPool(any(AwardPoolBO.class))).thenReturn(poolVO(BIZ));

        marketingAwardService.createPool(bo);

        ArgumentCaptor<AwardPoolBO> captor = ArgumentCaptor.forClass(AwardPoolBO.class);
        verify(awardApi).createPool(captor.capture());
        assertEquals(BIZ, captor.getValue().getBusinessCode());
        assertNull(captor.getValue().getId());
        assertNull(captor.getValue().getPoolCode());
    }

    @Test
    @DisplayName("更新非当前业务的奖池 → 拒绝")
    void updateOtherBusinessRejected() {
        when(awardApi.getPoolById(1L)).thenReturn(poolVO("other"));

        assertThrows(BizRuntimeException.class, () -> marketingAwardService.updatePool(1L, new AwardPoolBO()));
        verify(awardApi, never()).updatePool(any());
    }

    @Test
    @DisplayName("删除当前项目奖池 → 校验归属并调用发奖组件删除")
    void deleteOwnedPool() {
        when(awardApi.getPoolById(1L)).thenReturn(poolVO(BIZ));
        when(awardApi.deletePool(1L)).thenReturn(true);

        assertTrue(marketingAwardService.deletePool(1L));
        verify(awardApi).deletePool(1L);
    }

    @Test
    @DisplayName("删除非当前业务的奖池 → 拒绝")
    void deleteOtherBusinessPoolRejected() {
        when(awardApi.getPoolById(1L)).thenReturn(poolVO("other"));

        assertThrows(BizRuntimeException.class, () -> marketingAwardService.deletePool(1L));
        verify(awardApi, never()).deletePool(any());
    }

    @Test
    @DisplayName("状态切换按默认业务编码隔离并传递目标状态")
    void changeStatusOwnedPool() {
        when(awardApi.getPoolById(1L)).thenReturn(poolVO(BIZ));
        when(awardApi.changePoolStatus(any(AwardPoolStatusBO.class))).thenReturn(poolVO(BIZ));

        marketingAwardService.changePoolStatus(1L, 0);

        ArgumentCaptor<AwardPoolStatusBO> captor = ArgumentCaptor.forClass(AwardPoolStatusBO.class);
        verify(awardApi).changePoolStatus(captor.capture());
        assertEquals(1L, captor.getValue().getPoolId());
        assertEquals(0, captor.getValue().getStatus());
    }

    @Test
    @DisplayName("添加规则强制绑定当前项目的奖池编码")
    void addRuleBindsOwnedPool() {
        when(awardApi.getPoolById(1L)).thenReturn(poolVO(BIZ));
        AwardRuleBO bo = new AwardRuleBO();
        bo.setId(88L);
        bo.setBusinessCode("other");
        bo.setPoolCode("A99999999");
        bo.setGoodsCode("points_10");
        when(awardApi.addRule(any(AwardRuleBO.class))).thenReturn(ruleVO(BIZ));

        marketingAwardService.addRule(1L, bo);

        ArgumentCaptor<AwardRuleBO> captor = ArgumentCaptor.forClass(AwardRuleBO.class);
        verify(awardApi).addRule(captor.capture());
        assertEquals(BIZ, captor.getValue().getBusinessCode());
        assertEquals("A00000001", captor.getValue().getPoolCode());
        assertNull(captor.getValue().getId());
    }

    @Test
    @DisplayName("更新或删除非当前业务的规则 → 拒绝")
    void ruleOtherBusinessRejected() {
        when(awardApi.getRuleById(10L)).thenReturn(ruleVO("other"));

        assertThrows(BizRuntimeException.class, () -> marketingAwardService.updateRule(10L, new AwardRuleBO()));
        assertThrows(BizRuntimeException.class, () -> marketingAwardService.deleteRule(10L));
        verify(awardApi, never()).updateRule(any());
        verify(awardApi, never()).deleteRule(anyLong());
    }

    @Test
    @DisplayName("规则列表与试抽均按当前项目的奖池编码执行")
    void listRulesAndTryDraw() {
        when(awardApi.getPoolById(1L)).thenReturn(poolVO(BIZ));
        when(awardApi.listRulesByPoolCode(BIZ, "A00000001")).thenReturn(List.of(ruleVO(BIZ)));
        when(awardApi.randomRuleByPoolCode(BIZ, "A00000001")).thenReturn(ruleVO(BIZ));

        assertEquals(1, marketingAwardService.listRules(1L).size());
        assertEquals("R00000001", marketingAwardService.tryDraw(1L).getRuleCode());
        verify(awardApi).listRulesByPoolCode(BIZ, "A00000001");
        verify(awardApi).randomRuleByPoolCode(BIZ, "A00000001");
    }
}
