package com.tothefor.marketing.service;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.bo.AwardPoolBO;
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
 * 验证后台奖池与规则服务创建默认值回填、更新透传实际业务编码，不产生多余归属预查询。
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

        assertEquals(1, marketingAwardService.listPools(null, null).size());
        verify(awardApi).listPoolsByCondition("tothefor", null, null);
    }

    @Test
    @DisplayName("创建奖池时业务编码为空才回填默认值，不做多余置空")
    void createDefaultsOnlyWhenBlank() {
        AwardPoolBO bo = new AwardPoolBO();
        bo.setId(99L);
        bo.setPoolCode("A88888888");
        bo.setPoolName("新奖池");
        when(awardApi.createPool(any(AwardPoolBO.class))).thenReturn(poolVO(BIZ));

        marketingAwardService.createPool(bo);

        ArgumentCaptor<AwardPoolBO> captor = ArgumentCaptor.forClass(AwardPoolBO.class);
        verify(awardApi).createPool(captor.capture());
        assertEquals(BIZ, captor.getValue().getBusinessCode());
        assertEquals(99L, captor.getValue().getId());
        assertEquals("A88888888", captor.getValue().getPoolCode());
    }

    @Test
    @DisplayName("创建奖池时前端已传业务编码则原样保留")
    void createKeepsPassedBusinessCode() {
        AwardPoolBO bo = new AwardPoolBO();
        bo.setBusinessCode("custom-biz");
        bo.setPoolName("新奖池");
        when(awardApi.createPool(any(AwardPoolBO.class))).thenReturn(poolVO("custom-biz"));

        marketingAwardService.createPool(bo);

        ArgumentCaptor<AwardPoolBO> captor = ArgumentCaptor.forClass(AwardPoolBO.class);
        verify(awardApi).createPool(captor.capture());
        assertEquals("custom-biz", captor.getValue().getBusinessCode());
    }

    @Test
    @DisplayName("更新奖池透传实际业务编码与入参，不做多余归属预查询")
    void updatePassesThroughBusinessCode() {
        AwardPoolBO bo = new AwardPoolBO();
        bo.setId(1L);
        bo.setBusinessCode("other");
        bo.setPoolCode("HACKED");
        when(awardApi.updatePool(any(AwardPoolBO.class))).thenReturn(poolVO(BIZ));

        marketingAwardService.updatePool(bo);

        ArgumentCaptor<AwardPoolBO> captor = ArgumentCaptor.forClass(AwardPoolBO.class);
        verify(awardApi).updatePool(captor.capture());
        assertEquals("other", captor.getValue().getBusinessCode());
        assertEquals("HACKED", captor.getValue().getPoolCode());
        verify(awardApi, never()).getPoolById(anyLong());
    }

    @Test
    @DisplayName("删除当前项目奖池直接按默认业务编码委派")
    void deleteOwnedPool() {
        when(awardApi.deletePool(BIZ, 1L)).thenReturn(true);

        assertTrue(marketingAwardService.deletePool(1L));
        verify(awardApi).deletePool(BIZ, 1L);
        verify(awardApi, never()).getPoolById(anyLong());
    }

    @Test
    @DisplayName("状态切换直接按 id 与 status 委派，不做多余查询")
    void changeStatusOwnedPool() {
        when(awardApi.updateStatus(1L, 0)).thenReturn(1);

        assertEquals(1, marketingAwardService.changePoolStatus(1L, 0));

        verify(awardApi).updateStatus(1L, 0);
        verify(awardApi, never()).getPoolById(anyLong());
    }

    @Test
    @DisplayName("添加规则绑定当前项目奖池编码，业务编码为空才回填默认值")
    void addRuleBindsOwnedPool() {
        when(awardApi.getPoolById(1L)).thenReturn(poolVO(BIZ));
        AwardRuleBO bo = new AwardRuleBO();
        bo.setId(88L);
        bo.setPoolCode("A99999999");
        bo.setGoodsCode("points_10");
        when(awardApi.addRule(any(AwardRuleBO.class))).thenReturn(ruleVO(BIZ));

        marketingAwardService.addRule(1L, bo);

        ArgumentCaptor<AwardRuleBO> captor = ArgumentCaptor.forClass(AwardRuleBO.class);
        verify(awardApi).addRule(captor.capture());
        assertEquals(BIZ, captor.getValue().getBusinessCode());
        assertEquals("A00000001", captor.getValue().getPoolCode());
        assertEquals(88L, captor.getValue().getId());
    }

    @Test
    @DisplayName("添加规则时前端已传业务编码则原样保留")
    void addRuleKeepsPassedBusinessCode() {
        when(awardApi.getPoolById(1L)).thenReturn(poolVO(BIZ));
        AwardRuleBO bo = new AwardRuleBO();
        bo.setBusinessCode("custom-biz");
        bo.setGoodsCode("points_10");
        when(awardApi.addRule(any(AwardRuleBO.class))).thenReturn(ruleVO(BIZ));

        marketingAwardService.addRule(1L, bo);

        ArgumentCaptor<AwardRuleBO> captor = ArgumentCaptor.forClass(AwardRuleBO.class);
        verify(awardApi).addRule(captor.capture());
        assertEquals("custom-biz", captor.getValue().getBusinessCode());
        assertEquals("A00000001", captor.getValue().getPoolCode());
    }

    @Test
    @DisplayName("更新规则透传实际业务编码，删除按默认业务编码委派，不做多余归属预查询")
    void updateAndDeleteRulePassThroughBusinessCode() {
        AwardRuleBO bo = new AwardRuleBO();
        bo.setId(10L);
        bo.setBusinessCode("other");
        bo.setPoolCode("HACKED");
        when(awardApi.updateRule(any(AwardRuleBO.class))).thenReturn(ruleVO(BIZ));

        marketingAwardService.updateRule(bo);
        marketingAwardService.deleteRule(10L);

        ArgumentCaptor<AwardRuleBO> captor = ArgumentCaptor.forClass(AwardRuleBO.class);
        verify(awardApi).updateRule(captor.capture());
        assertEquals("other", captor.getValue().getBusinessCode());
        assertEquals("HACKED", captor.getValue().getPoolCode());
        verify(awardApi).deleteRule(BIZ, 10L);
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
