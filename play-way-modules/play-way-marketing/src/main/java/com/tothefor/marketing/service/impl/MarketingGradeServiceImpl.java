package com.tothefor.marketing.service.impl;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.constant.AwardConstants;
import com.tothefor.award.vo.AwardRuleOptionVO;
import com.tothefor.award.vo.AwardRuleVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.util.Condition;
import com.tothefor.grade.api.GradeApi;
import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeLevelBO;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;
import com.tothefor.marketing.constant.MarketingConstants;
import com.tothefor.marketing.service.MarketingGradeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * 后台等级组件管理服务实现，创建时缺省业务编码回填默认值，更新与操作按实际业务编码执行。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
@RequiredArgsConstructor
public class MarketingGradeServiceImpl implements MarketingGradeService {

    private final GradeApi gradeApi;
    private final AwardApi awardApi;

    @Override
    public List<GradeActivityVO> listActivities(String keyword, Integer status) {
        return gradeApi.listActivities(MarketingConstants.DEFAULT_BUSINESS_CODE, keyword, status);
    }

    @Override
    public GradeActivityVO getActivity(Long activityId) {
        return requireOwnedActivity(activityId);
    }

    @Override
    public GradeActivityVO createActivity(GradeActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        bo.setBusinessCode(MarketingConstants.defaultBusinessCodeIfBlank(bo.getBusinessCode()));
        return gradeApi.createActivity(bo);
    }

    @Override
    public GradeActivityVO updateActivity(GradeActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        return gradeApi.updateActivity(bo);
    }

    @Override
    public int changeActivityStatus(Long activityId, Integer status) {
        return gradeApi.updateStatus(activityId, status);
    }

    @Override
    public boolean deleteActivity(Long activityId) {
        return gradeApi.deleteActivity(MarketingConstants.DEFAULT_BUSINESS_CODE, activityId);
    }

    @Override
    public List<GradeLevelVO> listLevels(Long activityId) {
        GradeActivityVO activity = requireOwnedActivity(activityId);
        return gradeApi.listLevels(MarketingConstants.DEFAULT_BUSINESS_CODE, activity.getGradeCode());
    }

    @Override
    public GradeLevelVO addLevel(Long activityId, GradeLevelBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        GradeActivityVO activity = requireOwnedActivity(activityId);
        bo.setBusinessCode(MarketingConstants.defaultBusinessCodeIfBlank(bo.getBusinessCode()));
        bo.setGradeCode(activity.getGradeCode());
        validateAwardRuleCode(bo.getAwardRuleCode());
        return gradeApi.addLevel(bo);
    }

    @Override
    public GradeLevelVO updateLevel(GradeLevelBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        GradeLevelVO exist = requireOwnedLevel(bo.getId());
        if (!Objects.equals(exist.getAwardRuleCode(), bo.getAwardRuleCode())) {
            validateAwardRuleCode(bo.getAwardRuleCode());
        }
        return gradeApi.updateLevel(bo);
    }

    @Override
    public void deleteLevel(Long levelId) {
        gradeApi.deleteLevel(MarketingConstants.DEFAULT_BUSINESS_CODE, levelId);
    }

    @Override
    public List<AwardRuleOptionVO> searchAwardRules(String keyword, int limit) {
        return awardApi.searchRuleOptions(MarketingConstants.DEFAULT_BUSINESS_CODE, keyword, limit);
    }

    /**
     * 校验升级奖励规则存在、属于当前业务且不是系统兜底规则
     */
    private void validateAwardRuleCode(String ruleCode) {
        if (!StringUtils.hasText(ruleCode)) {
            return;
        }
        String trimmed = ruleCode.trim();
        AwardRuleVO rule = awardApi.getRuleByCode(MarketingConstants.DEFAULT_BUSINESS_CODE, trimmed);
        Condition.checkTrue(Objects.nonNull(rule)
                        && Objects.nonNull(rule.getStatus()) && rule.getStatus() == 1
                        && !Boolean.TRUE.equals(rule.getFallback())
                        && !AwardConstants.SYSTEM_THANKS_GOODS_CODE.equalsIgnoreCase(rule.getGoodsCode()),
                BizErrors.E23050020.errorCode(), "升级奖励规则不存在或已禁用: " + trimmed);
    }

    /**
     * 校验目标等级活动属于当前项目，用于需要 gradeCode 的下游调用。
     *
     * @param activityId 活动主键
     * @return 等级活动
     */
    private GradeActivityVO requireOwnedActivity(Long activityId) {
        Condition.checkNotNull(activityId, BizErrors.E23000005);
        GradeActivityVO vo = gradeApi.getActivityById(activityId);
        Condition.checkTrue(Objects.nonNull(vo)
                        && MarketingConstants.DEFAULT_BUSINESS_CODE.equals(vo.getBusinessCode()),
                BizErrors.E23000007);
        return vo;
    }

    /**
     * 校验目标等级项属于当前项目，用于更新时取 gradeCode 与对比奖励规则。
     *
     * @param levelId 等级项主键
     * @return 等级项
     */
    private GradeLevelVO requireOwnedLevel(Long levelId) {
        Condition.checkNotNull(levelId, BizErrors.E23090008);
        GradeLevelVO vo = gradeApi.getLevelById(levelId);
        Condition.checkTrue(Objects.nonNull(vo)
                        && MarketingConstants.DEFAULT_BUSINESS_CODE.equals(vo.getBusinessCode()),
                BizErrors.E23000007);
        return vo;
    }
}
