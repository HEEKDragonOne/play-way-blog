package com.tothefor.marketing.service;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.vo.AwardRuleOptionVO;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.grade.api.GradeApi;
import com.tothefor.grade.bo.GradeActivityBO;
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
 * 验证后台等级组件服务创建默认值回填、更新透传实际业务编码与归属隔离。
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

        assertEquals(1, marketingGradeService.listActivities(null, null).size());
        verify(gradeApi).listActivities("tothefor", null, null);
    }

    @Test
    @DisplayName("创建活动时业务编码为空才回填默认值，不做多余置空")
    void createDefaultsOnlyWhenBlank() {
        GradeActivityBO bo = new GradeActivityBO();
        bo.setId(99L);
        bo.setGradeCode("FORGED");
        bo.setActivityName("会员等级");
        when(gradeApi.createActivity(any(GradeActivityBO.class))).thenReturn(activityVO(BIZ));

        marketingGradeService.createActivity(bo);

        ArgumentCaptor<GradeActivityBO> captor = ArgumentCaptor.forClass(GradeActivityBO.class);
        verify(gradeApi).createActivity(captor.capture());
        assertEquals(99L, captor.getValue().getId());
        assertEquals(BIZ, captor.getValue().getBusinessCode());
        assertEquals("FORGED", captor.getValue().getGradeCode());
    }

    @Test
    @DisplayName("创建活动时前端已传业务编码则原样保留")
    void createKeepsPassedBusinessCode() {
        GradeActivityBO bo = new GradeActivityBO();
        bo.setBusinessCode("custom-biz");
        bo.setActivityName("会员等级");
        when(gradeApi.createActivity(any(GradeActivityBO.class))).thenReturn(activityVO("custom-biz"));

        marketingGradeService.createActivity(bo);

        ArgumentCaptor<GradeActivityBO> captor = ArgumentCaptor.forClass(GradeActivityBO.class);
        verify(gradeApi).createActivity(captor.capture());
        assertEquals("custom-biz", captor.getValue().getBusinessCode());
    }

    @Test
    @DisplayName("更新活动透传实际业务编码与入参，不做多余归属预查询")
    void updatePassesThroughBusinessCode() {
        GradeActivityBO bo = new GradeActivityBO();
        bo.setId(2L);
        bo.setBusinessCode("other");
        bo.setGradeCode("FORGED");
        when(gradeApi.updateActivity(any(GradeActivityBO.class))).thenReturn(activityVO(BIZ));

        marketingGradeService.updateActivity(bo);

        ArgumentCaptor<GradeActivityBO> captor = ArgumentCaptor.forClass(GradeActivityBO.class);
        verify(gradeApi).updateActivity(captor.capture());
        assertEquals(2L, captor.getValue().getId());
        assertEquals("other", captor.getValue().getBusinessCode());
        assertEquals("FORGED", captor.getValue().getGradeCode());
        verify(gradeApi, never()).getActivityById(anyLong());
    }

    @Test
    @DisplayName("启停与删除活动直接委派，不做多余查询")
    void changeStatusAndDeleteDelegateWithBusinessCode() {
        when(gradeApi.updateStatus(2L, 0)).thenReturn(1);
        when(gradeApi.deleteActivity(BIZ, 2L)).thenReturn(true);

        assertEquals(1, marketingGradeService.changeActivityStatus(2L, 0));
        assertTrue(marketingGradeService.deleteActivity(2L));

        verify(gradeApi).updateStatus(2L, 0);
        verify(gradeApi, never()).getActivityById(anyLong());
    }

    @Test
    @DisplayName("查询与添加等级项使用活动对应的等级组件编码，业务编码为空才回填默认值")
    void listAndAddLevelsUseOwnedGradeCode() {
        when(gradeApi.getActivityById(1L)).thenReturn(activityVO(BIZ));
        when(gradeApi.listLevels(BIZ, GRADE)).thenReturn(List.of(levelVO(BIZ)));
        when(gradeApi.addLevel(any(GradeLevelBO.class))).thenReturn(levelVO(BIZ));

        assertEquals(1, marketingGradeService.listLevels(1L).size());
        GradeLevelBO bo = new GradeLevelBO();
        bo.setId(88L);
        bo.setGradeCode("FORGED");
        bo.setLevelId(2);
        bo.setLevelName("白银");
        bo.setRequiredScore(100L);
        marketingGradeService.addLevel(1L, bo);

        ArgumentCaptor<GradeLevelBO> captor = ArgumentCaptor.forClass(GradeLevelBO.class);
        verify(gradeApi).addLevel(captor.capture());
        assertEquals(88L, captor.getValue().getId());
        assertEquals(BIZ, captor.getValue().getBusinessCode());
        assertEquals(GRADE, captor.getValue().getGradeCode());
    }

    @Test
    @DisplayName("添加等级项时前端已传业务编码则原样保留")
    void addLevelKeepsPassedBusinessCode() {
        when(gradeApi.getActivityById(1L)).thenReturn(activityVO(BIZ));
        when(gradeApi.addLevel(any(GradeLevelBO.class))).thenReturn(levelVO(BIZ));
        GradeLevelBO bo = new GradeLevelBO();
        bo.setBusinessCode("custom-biz");
        bo.setLevelId(2);
        bo.setLevelName("白银");
        bo.setRequiredScore(100L);
        marketingGradeService.addLevel(1L, bo);

        ArgumentCaptor<GradeLevelBO> captor = ArgumentCaptor.forClass(GradeLevelBO.class);
        verify(gradeApi).addLevel(captor.capture());
        assertEquals("custom-biz", captor.getValue().getBusinessCode());
        assertEquals(GRADE, captor.getValue().getGradeCode());
    }

    @Test
    @DisplayName("更新等级项透传实际业务编码且不覆盖组件编码，删除按默认业务编码委派")
    void updateAndDeleteLevelUseOwnedGradeCode() {
        when(gradeApi.getLevelById(11L)).thenReturn(levelVO(BIZ));
        when(gradeApi.updateLevel(any(GradeLevelBO.class))).thenReturn(levelVO(BIZ));
        GradeLevelBO bo = new GradeLevelBO();
        bo.setId(11L);
        bo.setBusinessCode("other");
        bo.setGradeCode("FORGED");
        marketingGradeService.updateLevel(bo);
        marketingGradeService.deleteLevel(11L);

        ArgumentCaptor<GradeLevelBO> captor = ArgumentCaptor.forClass(GradeLevelBO.class);
        verify(gradeApi).updateLevel(captor.capture());
        assertEquals(11L, captor.getValue().getId());
        assertEquals("other", captor.getValue().getBusinessCode());
        assertEquals("FORGED", captor.getValue().getGradeCode());
        verify(gradeApi).deleteLevel(BIZ, 11L);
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
