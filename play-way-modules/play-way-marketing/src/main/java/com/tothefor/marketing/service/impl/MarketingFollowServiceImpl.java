package com.tothefor.marketing.service.impl;

import com.tothefor.core.BizErrors;
import com.tothefor.core.constant.CoreConstants;
import com.tothefor.core.service.LockService;
import com.tothefor.core.util.Condition;
import com.tothefor.core.util.LockKeyUtils;
import com.tothefor.marketing.service.MarketingFollowService;
import com.tothefor.marketing.vo.MarketingFollowVO;
import com.tothefor.relation.api.RelationApi;
import com.tothefor.relation.bo.RelationBO;
import com.tothefor.relation.vo.RelationCountVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Objects;

/** 前台用户关注实现：基于关注组件的用户关联关系 */
@Service
@RequiredArgsConstructor
public class MarketingFollowServiceImpl implements MarketingFollowService {

    private static final Duration LOCK_LEASE = Duration.ofSeconds(10);

    private final RelationApi relationApi;
    private final LockService lockService;

    @Override
    public MarketingFollowVO profile(String currentUserId, String targetUserId) {
        Condition.checkNotBlank(targetUserId, BizErrors.E23000009);
        String target = targetUserId.trim();
        RelationCountVO count = relationApi.countByUser(CoreConstants.DEFAULT_BUSINESS_CODE,
                CoreConstants.FOLLOW_RELATION_CODE, target);
        MarketingFollowVO vo = new MarketingFollowVO();
        vo.setFollowerCount(Objects.nonNull(count) ? count.getTargetCount() : 0);
        vo.setFollowingCount(Objects.nonNull(count) ? count.getSourceCount() : 0);
        vo.setFollowed(StringUtils.hasText(currentUserId)
                && !currentUserId.trim().equals(target)
                && relationApi.hasRelation(CoreConstants.DEFAULT_BUSINESS_CODE,
                        CoreConstants.FOLLOW_RELATION_CODE, currentUserId.trim(), target));
        return vo;
    }

    @Override
    public void follow(String currentUserId, String targetUserId) {
        Condition.checkNotBlank(currentUserId, BizErrors.E23000009);
        Condition.checkNotBlank(targetUserId, BizErrors.E23000003.errorCode(), "目标用户ID不能为空");
        String uid = currentUserId.trim();
        String target = targetUserId.trim();
        Condition.checkFalse(uid.equals(target), BizErrors.E23000003.errorCode(), "不能关注自己");

        String lockKey = LockKeyUtils.build("follow", CoreConstants.DEFAULT_BUSINESS_CODE,
                CoreConstants.FOLLOW_RELATION_CODE, uid, target);
        lockService.lock(lockKey, LOCK_LEASE);
        try {
            if (relationApi.hasRelation(CoreConstants.DEFAULT_BUSINESS_CODE,
                    CoreConstants.FOLLOW_RELATION_CODE, uid, target)) {
                return;
            }
            RelationBO bo = new RelationBO();
            bo.setBusinessCode(CoreConstants.DEFAULT_BUSINESS_CODE);
            bo.setRelationCode(CoreConstants.FOLLOW_RELATION_CODE);
            bo.setUserId(uid);
            bo.setTargetUserId(target);
            relationApi.createRelation(bo);
        } finally {
            lockService.unlock(lockKey);
        }
    }

    @Override
    public void unfollow(String currentUserId, String targetUserId) {
        Condition.checkNotBlank(currentUserId, BizErrors.E23000009);
        Condition.checkNotBlank(targetUserId, BizErrors.E23000003.errorCode(), "目标用户ID不能为空");
        String uid = currentUserId.trim();
        String target = targetUserId.trim();
        Condition.checkFalse(uid.equals(target), BizErrors.E23000003.errorCode(), "不能取消关注自己");
        relationApi.deleteRelation(CoreConstants.DEFAULT_BUSINESS_CODE,
                CoreConstants.FOLLOW_RELATION_CODE, uid, target);
    }
}
