package com.tothefor.marketing.service;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.vo.AwardRuleOptionVO;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.grade.api.GradeApi;
import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeActivityStatusBO;
import com.tothefor.grade.bo.GradeLevelBO;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;
import com.tothefor.marketing.constant.MarketingConstants;
import com.tothefor.marketing.service.impl.MarketingGradeServiceImpl;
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
 * 验证后台等级组件服务所有调用均使用默认业务编码，并做归属隔离。
 */
@ExtendWith(MockitoExtension.class)
class MarketingGradeServiceTest {

    @Mock
    private GradeApi gradeApi;

    @Mock
    private AwardApi awardApi;

    @InjectMocks
    private MarketingGradeServiceImpl marketingGradeService;

    private static final String BIZ = MarketingConstants.DEFAULT_BUSINESS_CODE;
    private static final String GRADE = "L00000001";

    @BeforeEach
    void verifyConstant() {
        assertEquals("tothefor", BIZ);
    }

    private GradeActivityVO activityVO(String businessCode) {
        GradeActivityVO vo = new GradeActivityVO();
        vo.setId(1L);
        vo.setBusinessCode(businessCode);
        vo.setGradeCode(GRADE);
        vo.setActivityName("会员等级");
        vo.setStatus(1);
        return vo;
    }

    private GradeLevelVO levelVO(String businessCode) {
        GradeLevelVO vo = new GradeLevelVO();
        vo.setId(10L);
        vo.setBusinessCode(businessCode);
        vo.setGradeCode(GRADE);
        vo.setLevelId(2);
        vo.setLevelName("白银");
        vo.setRequiredScore(100L);
        return vo;
    }

    @Test
    @DisplayName("列表查询固定使用默认业务编码")
    void listUsesDefaultBusinessCode() {
        when(gradeApi.listActivities(BIZ, null, null)).thenReturn(List.of(activityVO(BIZ)));

        assertEquals(1, marketingGradeService.listActivities().size());
        verify(gradeApi).listActivities("tothefor", null, null);
    }

    @Test
    @DisplayName("创建活动覆盖业务编码与 id，并清空组件编码交由后端生成")
    void createOverridesBusinessCode() {
        GradeActivityBO bo = new GradeActivityBO();
        bo.setId(99L);
        bo.setBusinessCode("other");
        bo.setGradeCode("FORGED");
        bo.setActivityName("会员等级");
        when(gradeApi.createActivity(any(GradeActivityBO.class))).thenReturn(activityVO(BIZ));

        marketingGradeService.createActivity(bo);

        ArgumentCaptor<GradeActivityBO> captor = ArgumentCaptor.forClass(GradeActivityBO.class);
        verify(gradeApi).createActivity(captor.capture());
        assertNull(captor.getValue().getId());
        assertEquals(BIZ, captor.getValue().getBusinessCode());
        assertNull(captor.getValue().getGradeCode());
    }

    @Test
    @DisplayName("更新活动覆盖业务编码与组件编码，禁止跨业务篡改")
    void updateRejectsForeignActivityAndProtectsCodes() {
        when(gradeApi.getActivityById(1L)).thenReturn(activityVO("other"));

        GradeActivityBO bo = new GradeActivityBO();
        bo.setBusinessCode("other");
        bo.setGradeCode("FORGED");
        assertThrows(BizRuntimeException.class, () -> marketingGradeService.updateActivity(1L, bo));
        verify(gradeApi, never()).updateActivity(any(GradeActivityBO.class));

        when(gradeApi.getActivityById(2L)).thenReturn(activityVO(BIZ));
        when(gradeApi.updateActivity(any(GradeActivityBO.class))).thenReturn(activityVO(BIZ));
        marketingGradeService.updateActivity(2L, bo);

        ArgumentCaptor<GradeActivityBO> captor = ArgumentCaptor.forClass(GradeActivityBO.class);
        verify(gradeApi).updateActivity(captor.capture());
        assertEquals(2L, captor.getValue().getId());
        assertEquals(BIZ, captor.getValue().getBusinessCode());
        assertNull(captor.getValue().getGradeCode());
    }

    @Test
    @DisplayName("启停与删除活动均先校验归属")
    void changeStatusAndDeleteCheckOwnership() {
        when(gradeApi.getActivityById(1L)).thenReturn(activityVO("other"));
        assertThrows(BizRuntimeException.class, () -> marketingGradeService.changeActivityStatus(1L, 0));
        assertThrows(BizRuntimeException.class, () -> marketingGradeService.deleteActivity(1L));
        verify(gradeApi, never()).changeActivityStatus(any(GradeActivityStatusBO.class));
        verify(gradeApi, never()).deleteActivity(anyLong());

        when(gradeApi.getActivityById(2L)).thenReturn(activityVO(BIZ));
        when(gradeApi.changeActivityStatus(any(GradeActivityStatusBO.class))).thenReturn(activityVO(BIZ));
        when(gradeApi.deleteActivity(2L)).thenReturn(true);

        marketingGradeService.changeActivityStatus(2L, 0);
        assertTrue(marketingGradeService.deleteActivity(2L));

        ArgumentCaptor<GradeActivityStatusBO> captor = ArgumentCaptor.forClass(GradeActivityStatusBO.class);
        verify(gradeApi).changeActivityStatus(captor.capture());
        assertEquals(2L, captor.getValue().getActivityId());
        assertEquals(0, captor.getValue().getStatus());
    }

    @Test
    @DisplayName("查询与添加等级项使用活动对应的等级组件编码")
    void listAndAddLevelsUseOwnedGradeCode() {
        when(gradeApi.getActivityById(1L)).thenReturn(activityVO(BIZ));
        when(gradeApi.listLevels(BIZ, GRADE)).thenReturn(List.of(levelVO(BIZ)));
        when(gradeApi.addLevel(any(GradeLevelBO.class))).thenReturn(levelVO(BIZ));

        assertEquals(1, marketingGradeService.listLevels(1L).size());
        GradeLevelBO bo = new GradeLevelBO();
        bo.setBusinessCode("other");
        bo.setGradeCode("FORGED");
        bo.setLevelId(2);
        bo.setLevelName("白银");
        bo.setRequiredScore(100L);
        marketingGradeService.addLevel(1L, bo);

        ArgumentCaptor<GradeLevelBO> captor = ArgumentCaptor.forClass(GradeLevelBO.class);
        verify(gradeApi).addLevel(captor.capture());
        assertNull(captor.getValue().getId());
        assertEquals(BIZ, captor.getValue().getBusinessCode());
        assertEquals(GRADE, captor.getValue().getGradeCode());
    }

    @Test
    @DisplayName("更新与删除等级项校验归属并保护业务编码与组件编码")
    void updateAndDeleteLevelCheckOwnership() {
        when(gradeApi.getLevelById(10L)).thenReturn(levelVO("other"));
        GradeLevelBO bo = new GradeLevelBO();
        bo.setBusinessCode("other");
        bo.setGradeCode("FORGED");
        assertThrows(BizRuntimeException.class, () -> marketingGradeService.updateLevel(10L, bo));
        assertThrows(BizRuntimeException.class, () -> marketingGradeService.deleteLevel(10L));
        verify(gradeApi, never()).updateLevel(any(GradeLevelBO.class));
        verify(gradeApi, never()).deleteLevel(anyLong());

        when(gradeApi.getLevelById(11L)).thenReturn(levelVO(BIZ));
        when(gradeApi.updateLevel(any(GradeLevelBO.class))).thenReturn(levelVO(BIZ));
        marketingGradeService.updateLevel(11L, bo);
        marketingGradeService.deleteLevel(11L);

        ArgumentCaptor<GradeLevelBO> captor = ArgumentCaptor.forClass(GradeLevelBO.class);
        verify(gradeApi).updateLevel(captor.capture());
        assertEquals(11L, captor.getValue().getId());
        assertEquals(BIZ, captor.getValue().getBusinessCode());
        assertEquals(GRADE, captor.getValue().getGradeCode());
        verify(gradeApi).deleteLevel(11L);
    }

    @Test
    @DisplayName("搜索奖池规则候选项固定使用默认业务编码并透传条数")
    void searchAwardRulesUsesDefaultBusinessCode() {
        AwardRuleOptionVO option = new AwardRuleOptionVO();
        option.setRuleCode("R00000001");
        option.setPoolName("必中抽奖");
        option.setGoodsName("10积分");
        when(awardApi.searchRuleOptions(BIZ, "积分", 10)).thenReturn(List.of(option));

        List<AwardRuleOptionVO> result = marketingGradeService.searchAwardRules("积分", 10);

        assertEquals(1, result.size());
        assertEquals("R00000001", result.get(0).getRuleCode());
        verify(awardApi).searchRuleOptions("tothefor", "积分", 10);
    }
}
