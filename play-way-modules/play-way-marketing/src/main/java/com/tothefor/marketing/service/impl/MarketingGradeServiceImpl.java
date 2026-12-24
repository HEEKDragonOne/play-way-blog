package com.tothefor.marketing.service.impl;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.vo.AwardRuleOptionVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.util.Condition;
import com.tothefor.grade.api.GradeApi;
import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeActivityStatusBO;
import com.tothefor.grade.bo.GradeLevelBO;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;
import com.tothefor.marketing.constant.MarketingConstants;
import com.tothefor.marketing.service.MarketingGradeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 后台等级组件管理服务实现，所有对等级组件的调用均固定传入默认业务编码。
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
    public List<GradeActivityVO> listActivities() {
        return gradeApi.listActivities(MarketingConstants.DEFAULT_BUSINESS_CODE);
    }

    @Override
    public GradeActivityVO getActivity(Long activityId) {
        return requireOwnedActivity(activityId);
    }

    @Override
    public GradeActivityVO createActivity(GradeActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        bo.setId(null);
        bo.setBusinessCode(MarketingConstants.DEFAULT_BUSINESS_CODE);
        bo.setGradeCode(null);
        return gradeApi.createActivity(bo);
    }

    @Override
    public GradeActivityVO updateActivity(Long activityId, GradeActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        requireOwnedActivity(activityId);
        bo.setId(activityId);
        bo.setBusinessCode(MarketingConstants.DEFAULT_BUSINESS_CODE);
        bo.setGradeCode(null);
        return gradeApi.updateActivity(bo);
    }

    @Override
    public GradeActivityVO changeActivityStatus(Long activityId, Integer status) {
        requireOwnedActivity(activityId);
        GradeActivityStatusBO bo = new GradeActivityStatusBO();
        bo.setActivityId(activityId);
        bo.setStatus(status);
        return gradeApi.changeActivityStatus(bo);
    }

    @Override
    public boolean deleteActivity(Long activityId) {
        requireOwnedActivity(activityId);
        return gradeApi.deleteActivity(activityId);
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
        bo.setId(null);
        bo.setBusinessCode(MarketingConstants.DEFAULT_BUSINESS_CODE);
        bo.setGradeCode(activity.getGradeCode());
        return gradeApi.addLevel(bo);
    }

    @Override
    public GradeLevelVO updateLevel(Long levelId, GradeLevelBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        GradeLevelVO exist = requireOwnedLevel(levelId);
        bo.setId(levelId);
        bo.setBusinessCode(MarketingConstants.DEFAULT_BUSINESS_CODE);
        bo.setGradeCode(exist.getGradeCode());
        return gradeApi.updateLevel(bo);
    }

    @Override
    public void deleteLevel(Long levelId) {
        requireOwnedLevel(levelId);
        gradeApi.deleteLevel(levelId);
    }

    @Override
    public List<AwardRuleOptionVO> searchAwardRules(String keyword, int limit) {
        return awardApi.searchRuleOptions(MarketingConstants.DEFAULT_BUSINESS_CODE, keyword, limit);
    }

    /**
     * 校验目标等级活动属于当前项目，避免跨业务读取或篡改。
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
     * 校验目标等级项属于当前项目，避免跨业务读取或篡改。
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
