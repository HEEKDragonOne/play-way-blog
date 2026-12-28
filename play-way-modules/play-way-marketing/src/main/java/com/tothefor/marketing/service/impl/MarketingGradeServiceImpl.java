package com.tothefor.marketing.service.impl;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.util.Condition;
import com.tothefor.grade.api.GradeApi;
import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeLevelBO;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;
import com.tothefor.core.constant.CoreConstants;
import com.tothefor.marketing.service.MarketingGradeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/** 后台等级组件管理服务实现 */
@Service
@RequiredArgsConstructor
public class MarketingGradeServiceImpl implements MarketingGradeService {

    private final GradeApi gradeApi;
    private final AwardApi awardApi;

    @Override
    public List<GradeActivityVO> listActivities(String keyword, Integer status) {
        return gradeApi.listActivities(CoreConstants.DEFAULT_BUSINESS_CODE, keyword, status);
    }

    @Override
    public GradeActivityVO getActivity(Long activityId) {
        return requireOwnedActivity(activityId);
    }

    @Override
    public int createActivity(GradeActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        bo.setBusinessCode(CoreConstants.defaultBusinessCodeIfBlank(bo.getBusinessCode()));
        return gradeApi.createActivity(bo);
    }

    @Override
    public int updateActivity(GradeActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        return gradeApi.updateActivity(bo);
    }

    @Override
    public int changeActivityStatus(Long activityId, Integer status) {
        return gradeApi.updateStatus(activityId, status);
    }

    @Override
    public boolean deleteActivity(Long activityId) {
        return gradeApi.deleteActivity(CoreConstants.DEFAULT_BUSINESS_CODE, activityId);
    }

    @Override
    public List<GradeLevelVO> listLevels(Long activityId) {
        GradeActivityVO activity = requireOwnedActivity(activityId);
        return gradeApi.listLevels(CoreConstants.DEFAULT_BUSINESS_CODE, activity.getGradeCode());
    }

    @Override
    public int addLevel(Long activityId, GradeLevelBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        GradeActivityVO activity = requireOwnedActivity(activityId);
        bo.setBusinessCode(CoreConstants.defaultBusinessCodeIfBlank(bo.getBusinessCode()));
        bo.setGradeCode(activity.getGradeCode());
        validateAwardPoolCode(bo.getAwardPoolCode());
        return gradeApi.addLevel(bo);
    }

    @Override
    public int updateLevel(GradeLevelBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        GradeLevelVO exist = requireOwnedLevel(bo.getId());
        if (!Objects.equals(exist.getAwardPoolCode(), bo.getAwardPoolCode())) {
            validateAwardPoolCode(bo.getAwardPoolCode());
        }
        return gradeApi.updateLevel(bo);
    }

    @Override
    public void deleteLevel(Long levelId) {
        gradeApi.deleteLevel(CoreConstants.DEFAULT_BUSINESS_CODE, levelId);
    }

    @Override
    public List<AwardPoolVO> searchAwardPools(String keyword, int limit) {
        List<AwardPoolVO> pools = awardApi.listPoolsByCondition(CoreConstants.DEFAULT_BUSINESS_CODE, keyword, 1);
        int safeLimit = limit < 1 ? 10 : limit;
        return pools.size() <= safeLimit ? pools : pools.subList(0, safeLimit);
    }

    /** 校验升级奖励奖池存在、属于当前业务且处于启用状态 */
    private void validateAwardPoolCode(String poolCode) {
        if (!StringUtils.hasText(poolCode)) {
            return;
        }
        String trimmed = poolCode.trim();
        boolean exists = awardApi.listPoolsByCondition(CoreConstants.DEFAULT_BUSINESS_CODE, trimmed, 1)
                .stream().anyMatch(pool -> trimmed.equals(pool.getPoolCode()));
        Condition.checkTrue(exists, BizErrors.E23050014.errorCode(), "升级奖励奖池不存在或已禁用: " + trimmed);
    }

    /**
     * 校验目标等级活动属于当前项目
     *
     * @param activityId 活动主键
     */
    private GradeActivityVO requireOwnedActivity(Long activityId) {
        Condition.checkNotNull(activityId, BizErrors.E23000005);
        GradeActivityVO vo = gradeApi.getActivityById(activityId);
        Condition.checkTrue(Objects.nonNull(vo)
                        && CoreConstants.DEFAULT_BUSINESS_CODE.equals(vo.getBusinessCode()),
                BizErrors.E23000007);
        return vo;
    }

    /**
     * 校验目标等级项属于当前项目
     *
     * @param levelId 等级项主键
     */
    private GradeLevelVO requireOwnedLevel(Long levelId) {
        Condition.checkNotNull(levelId, BizErrors.E23090008);
        GradeLevelVO vo = gradeApi.getLevelById(levelId);
        Condition.checkTrue(Objects.nonNull(vo)
                        && CoreConstants.DEFAULT_BUSINESS_CODE.equals(vo.getBusinessCode()),
                BizErrors.E23000007);
        return vo;
    }
}
