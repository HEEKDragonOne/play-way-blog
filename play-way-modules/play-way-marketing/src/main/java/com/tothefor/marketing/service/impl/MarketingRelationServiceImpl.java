package com.tothefor.marketing.service.impl;

import com.tothefor.core.BizErrors;
import com.tothefor.core.constant.CoreConstants;
import com.tothefor.core.service.UserNicknameProvider;
import com.tothefor.core.util.Condition;
import com.tothefor.core.util.MapstructUtils;
import com.tothefor.marketing.service.MarketingRelationService;
import com.tothefor.marketing.vo.MarketingRelationVO;
import com.tothefor.relation.api.RelationApi;
import com.tothefor.relation.bo.RelationActivityBO;
import com.tothefor.relation.vo.RelationActivityVO;
import com.tothefor.relation.vo.RelationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** 后台关联组件管理服务实现 */
@Service
@RequiredArgsConstructor
public class MarketingRelationServiceImpl implements MarketingRelationService {

    private final RelationApi relationApi;
    private final ObjectProvider<UserNicknameProvider> nicknameProviderProvider;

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
    public List<MarketingRelationVO> listRelations(Long activityId, String userId) {
        RelationActivityVO activity = requireOwnedActivity(activityId);
        List<RelationVO> relations = relationApi.listRelations(
                activity.getBusinessCode(), activity.getRelationCode(), userId);
        if (relations.isEmpty()) {
            return List.of();
        }
        Set<String> userIds = relations.stream()
                .flatMap(r -> Stream.of(r.getUserId(), r.getTargetUserId()))
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        UserNicknameProvider provider = nicknameProviderProvider == null
                ? null : nicknameProviderProvider.getIfAvailable();
        Map<String, String> nicknames = provider == null ? Map.of() : provider.findNicknames(userIds);
        return relations.stream().map(r -> {
            MarketingRelationVO vo = MapstructUtils.convert(r, MarketingRelationVO.class);
            vo.setUserNickname(nicknames.get(r.getUserId()));
            vo.setTargetUserNickname(nicknames.get(r.getTargetUserId()));
            return vo;
        }).toList();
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
