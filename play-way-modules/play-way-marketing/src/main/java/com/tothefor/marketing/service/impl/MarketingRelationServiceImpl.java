package com.tothefor.marketing.service.impl;

import com.tothefor.core.BizErrors;
import com.tothefor.core.constant.CoreConstants;
import com.tothefor.core.util.Condition;
import com.tothefor.marketing.service.MarketingRelationService;
import com.tothefor.relation.api.RelationApi;
import com.tothefor.relation.bo.RelationActivityBO;
import com.tothefor.relation.vo.RelationActivityVO;
import com.tothefor.relation.vo.RelationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/** 后台关联组件管理服务实现 */
@Service
@RequiredArgsConstructor
public class MarketingRelationServiceImpl implements MarketingRelationService {

    private final RelationApi relationApi;

    @Override
    public List<RelationActivityVO> listActivities(String keyword, Integer status) {
        return relationApi.listActivities(CoreConstants.DEFAULT_BUSINESS_CODE, keyword, status);
    }

    @Override
    public RelationActivityVO getActivity(Long activityId) {
        return requireOwnedActivity(activityId);
    }

    @Override
    public int createActivity(RelationActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        bo.setBusinessCode(CoreConstants.defaultBusinessCodeIfBlank(bo.getBusinessCode()));
        return relationApi.createActivity(bo);
    }

    @Override
    public int updateActivity(RelationActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        RelationActivityVO exist = requireOwnedActivity(bo.getId());
        bo.setBusinessCode(exist.getBusinessCode());
        bo.setRelationCode(exist.getRelationCode());
        return relationApi.updateActivity(bo);
    }

    @Override
    public int changeActivityStatus(Long activityId, Integer status) {
        requireOwnedActivity(activityId);
        return relationApi.updateStatus(activityId, status);
    }

    @Override
    public boolean deleteActivity(Long activityId) {
        requireOwnedActivity(activityId);
        return relationApi.deleteActivity(CoreConstants.DEFAULT_BUSINESS_CODE, activityId);
    }

    @Override
    public List<RelationVO> listRelations(Long activityId, String userId) {
        RelationActivityVO activity = requireOwnedActivity(activityId);
        return relationApi.listRelations(activity.getBusinessCode(), activity.getRelationCode(), userId);
    }

    @Override
    public int deleteRelation(Long activityId, String userId, String targetUserId) {
        RelationActivityVO activity = requireOwnedActivity(activityId);
        return relationApi.deleteRelation(activity.getBusinessCode(), activity.getRelationCode(), userId, targetUserId);
    }

    private RelationActivityVO requireOwnedActivity(Long activityId) {
        Condition.checkNotNull(activityId, BizErrors.E23000005);
        RelationActivityVO vo = relationApi.getActivityById(activityId);
        Condition.checkTrue(Objects.nonNull(vo)
                        && CoreConstants.DEFAULT_BUSINESS_CODE.equals(vo.getBusinessCode()),
                BizErrors.E23000007);
        return vo;
    }
}
