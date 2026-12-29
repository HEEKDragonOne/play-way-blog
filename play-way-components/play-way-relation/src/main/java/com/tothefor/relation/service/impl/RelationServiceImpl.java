package com.tothefor.relation.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.util.BizCodeUtils;
import com.tothefor.core.util.Condition;
import com.tothefor.core.util.MapstructUtils;
import com.tothefor.relation.bo.RelationActivityBO;
import com.tothefor.relation.bo.RelationBO;
import com.tothefor.relation.entity.Relation;
import com.tothefor.relation.entity.RelationActivity;
import com.tothefor.relation.mapper.RelationActivityMapper;
import com.tothefor.relation.mapper.RelationMapper;
import com.tothefor.relation.service.RelationService;
import com.tothefor.relation.vo.RelationActivityVO;
import com.tothefor.relation.vo.RelationCountVO;
import com.tothefor.relation.vo.RelationVO;
import com.tothefor.transaction.api.TransactionApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** 关联组件服务实现 */
@Service
@RequiredArgsConstructor
public class RelationServiceImpl implements RelationService {

    private final RelationActivityMapper relationActivityMapper;
    private final RelationMapper relationMapper;
    private final TransactionApi transactionApi;

    @Override
    public RelationActivityVO getActiveActivity(String businessCode, String relationCode) {
        return MapstructUtils.convert(getActiveActivityEntity(businessCode, relationCode), RelationActivityVO.class);
    }

    @Override
    public RelationActivityVO getActivityById(Long activityId) {
        return MapstructUtils.convert(getActivityEntityById(activityId), RelationActivityVO.class);
    }

    @Override
    public List<RelationActivityVO> listActivities(String businessCode, String keyword, Integer status) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        String safeKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return MapstructUtils.convert(
                relationActivityMapper.selectActivitiesByCondition(businessCode, safeKeyword, status),
                RelationActivityVO.class);
    }

    @Override
    public int createActivity(RelationActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        Condition.checkNotBlank(bo.getActivityName(), BizErrors.E23000003.errorCode(), "关联组件名称不能为空");
        validateStatus(bo.getStatus());
        validateTimeRange(bo.getStartTime(), bo.getEndTime());

        String relationCode = normalizeCode(bo.getRelationCode());
        if (!Objects.nonNull(relationCode)) {
            relationCode = BizCodeUtils.relationCode();
        } else if (Objects.nonNull(relationActivityMapper.selectByBusinessCodeAndRelationCode(
                bo.getBusinessCode().trim(), relationCode))) {
            throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "关联组件编码已存在");
        }

        LocalDateTime now = LocalDateTime.now();
        RelationActivity entity = MapstructUtils.convert(bo, RelationActivity.class);
        entity.setBusinessCode(bo.getBusinessCode().trim());
        entity.setRelationCode(relationCode);
        entity.setActivityName(bo.getActivityName().trim());
        entity.setStatus(Objects.nonNull(bo.getStatus()) ? bo.getStatus() : 1);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        int rows = relationActivityMapper.insert(entity);
        if (rows <= 0) {
            throw new BizRuntimeException(BizErrors.E23000010);
        }
        return rows;
    }

    @Override
    public int updateActivity(RelationActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotNull(bo.getId(), BizErrors.E23000005);
        Condition.checkNotBlank(bo.getActivityName(), BizErrors.E23000003.errorCode(), "关联组件名称不能为空");
        validateStatus(bo.getStatus());
        validateTimeRange(bo.getStartTime(), bo.getEndTime());

        RelationActivity exist = getActivityEntityById(bo.getId());
        checkBusinessCode(exist.getBusinessCode(), bo.getBusinessCode());
        return relationActivityMapper.updateActivity(exist.getBusinessCode(), exist.getRelationCode(), exist.getId(),
                bo.getActivityName().trim(), bo.getDescription(), bo.getStartTime(), bo.getEndTime(),
                Objects.nonNull(bo.getStatus()) ? bo.getStatus() : exist.getStatus(), LocalDateTime.now());
    }

    @Override
    public int updateStatus(Long id, Integer status) {
        Condition.checkNotNull(id, BizErrors.E23000005);
        Condition.checkNotNull(status, BizErrors.E23000003.errorCode(), "关联组件状态不能为空");
        validateStatus(status);
        return relationActivityMapper.update(null, Wrappers.lambdaUpdate(RelationActivity.class)
                .set(RelationActivity::getStatus, status)
                .set(RelationActivity::getUpdateTime, LocalDateTime.now())
                .eq(RelationActivity::getId, id));
    }

    @Override
    public boolean deleteActivity(String businessCode, Long activityId) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        RelationActivity exist = getActivityEntityById(activityId);
        checkBusinessCode(exist.getBusinessCode(), businessCode);
        return transactionApi.execute(status -> {
            relationMapper.deleteByRelationCode(exist.getBusinessCode(), exist.getRelationCode());
            return relationActivityMapper.deleteActivity(exist.getBusinessCode(), exist.getRelationCode(), exist.getId()) > 0;
        });
    }

    @Override
    public int createRelation(RelationBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        Condition.checkNotBlank(bo.getRelationCode(), BizErrors.E23000003.errorCode(), "关联组件编码不能为空");
        Condition.checkNotBlank(bo.getUserId(), BizErrors.E23000009);
        Condition.checkNotBlank(bo.getTargetUserId(), BizErrors.E23000003.errorCode(), "目标用户ID不能为空");
        String userId = bo.getUserId().trim();
        String targetUserId = bo.getTargetUserId().trim();
        Condition.checkFalse(userId.equals(targetUserId), BizErrors.E23000003.errorCode(), "不能与自己建立关联");

        String businessCode = bo.getBusinessCode().trim();
        String relationCode = bo.getRelationCode().trim();
        getActiveActivityEntity(businessCode, relationCode);
        if (Objects.nonNull(relationMapper.selectPair(businessCode, relationCode, userId, targetUserId))) {
            throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "关联关系已存在");
        }

        LocalDateTime now = LocalDateTime.now();
        Relation entity = MapstructUtils.convert(bo, Relation.class);
        entity.setBusinessCode(businessCode);
        entity.setRelationCode(relationCode);
        entity.setUserId(userId);
        entity.setTargetUserId(targetUserId);
        entity.setStatus(1);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        int rows = relationMapper.insert(entity);
        if (rows <= 0) {
            throw new BizRuntimeException(BizErrors.E23000010);
        }
        return rows;
    }

    @Override
    public int deleteRelation(String businessCode, String relationCode, String userId, String targetUserId) {
        validatePairParams(businessCode, relationCode, userId, targetUserId);
        return relationMapper.deletePair(businessCode.trim(), relationCode.trim(), userId.trim(), targetUserId.trim());
    }

    @Override
    public boolean hasRelation(String businessCode, String relationCode, String userId, String targetUserId) {
        validatePairParams(businessCode, relationCode, userId, targetUserId);
        return relationMapper.existsPair(businessCode.trim(), relationCode.trim(), userId.trim(), targetUserId.trim()) > 0;
    }

    @Override
    public List<RelationVO> listRelations(String businessCode, String relationCode, String userId) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(relationCode, BizErrors.E23000003.errorCode(), "关联组件编码不能为空");
        String safeUserId = StringUtils.hasText(userId) ? userId.trim() : null;
        return MapstructUtils.convert(relationMapper.selectByUser(
                businessCode.trim(), relationCode.trim(), safeUserId, 1), RelationVO.class);
    }

    @Override
    public RelationCountVO countByUser(String businessCode, String relationCode, String userId) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(relationCode, BizErrors.E23000003.errorCode(), "关联组件编码不能为空");
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        RelationCountVO count = relationMapper.countByUser(
                businessCode.trim(), relationCode.trim(), userId.trim());
        return Objects.nonNull(count) ? count : new RelationCountVO();
    }

    private RelationActivity getActiveActivityEntity(String businessCode, String relationCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(relationCode, BizErrors.E23000003.errorCode(), "关联组件编码不能为空");
        RelationActivity activity = relationActivityMapper.selectActiveByBusinessCodeAndRelationCode(
                businessCode.trim(), relationCode.trim());
        if (!Objects.nonNull(activity)) {
            throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "关联组件不存在或未在有效期内");
        }
        return activity;
    }

    private RelationActivity getActivityEntityById(Long activityId) {
        Condition.checkNotNull(activityId, BizErrors.E23000005);
        RelationActivity activity = relationActivityMapper.selectById(activityId);
        if (!Objects.nonNull(activity)) {
            throw new BizRuntimeException(BizErrors.E23000005.errorCode(), "关联组件不存在");
        }
        return activity;
    }

    private static void validatePairParams(String businessCode, String relationCode,
                                           String userId, String targetUserId) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(relationCode, BizErrors.E23000003.errorCode(), "关联组件编码不能为空");
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        Condition.checkNotBlank(targetUserId, BizErrors.E23000003.errorCode(), "目标用户ID不能为空");
    }

    private static void checkBusinessCode(String expected, String actual) {
        if (StringUtils.hasText(actual)) {
            Condition.checkTrue(expected.equals(actual.trim()), BizErrors.E23000007);
        }
    }

    private static void validateStatus(Integer status) {
        Condition.checkTrue(!Objects.nonNull(status) || status == 0 || status == 1,
                BizErrors.E23000003.errorCode(), "关联组件状态只能为 0 或 1");
    }

    private static void validateTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if (Objects.nonNull(startTime) && Objects.nonNull(endTime) && !startTime.isBefore(endTime)) {
            throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "结束时间必须晚于开始时间");
        }
    }

    private static String normalizeCode(String code) {
        if (!Objects.nonNull(code)) {
            return null;
        }
        String trimmed = code.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
