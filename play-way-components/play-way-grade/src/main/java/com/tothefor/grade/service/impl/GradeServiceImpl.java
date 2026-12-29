package com.tothefor.grade.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tothefor.award.api.AwardApi;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.service.LockService;
import com.tothefor.core.util.BizCodeUtils;
import com.tothefor.core.util.Condition;
import com.tothefor.core.util.LockKeyUtils;
import com.tothefor.core.util.MapstructUtils;
import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeLevelBO;
import com.tothefor.grade.entity.GradeActivity;
import com.tothefor.grade.entity.GradeLevel;
import com.tothefor.grade.entity.GradeUser;
import com.tothefor.grade.mapper.GradeActivityMapper;
import com.tothefor.grade.mapper.GradeLevelMapper;
import com.tothefor.grade.mapper.GradeUserMapper;
import com.tothefor.grade.service.GradeService;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;
import com.tothefor.grade.vo.GradeResultVO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 等级服务核心实现
 */
@Service
@RequiredArgsConstructor
public class GradeServiceImpl implements GradeService {

    private static final Logger log = LoggerFactory.getLogger(GradeServiceImpl.class);

    /**
     * 分布式锁等待时间
     */
    private static final long LOCK_WAIT_SECONDS = 3L;

    /**
     * 分布式锁持有时间
     */
    private static final long LOCK_LEASE_SECONDS = 30L;

    /**
     * 未指定组件编码时的锁 Key 占位符
     */
    private static final String DEFAULT_GRADE_CODE = "DEFAULT";

    private final GradeActivityMapper gradeActivityMapper;
    private final GradeLevelMapper gradeLevelMapper;
    private final GradeUserMapper gradeUserMapper;
    private final LockService lockService;
    private final AwardApi awardApi;

    /**
     * 构造用户等级维度的锁 Key
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码，为空时用 DEFAULT 占位
     * @param userId       用户 ID
     */
    private static String gradeUserLockKey(String businessCode, String gradeCode, String userId) {
        return LockKeyUtils.build("grade", businessCode,
                StringUtils.hasText(gradeCode) ? gradeCode.trim() : DEFAULT_GRADE_CODE, userId);
    }

    @Override
    public GradeActivityVO getActiveActivity(String businessCode, String gradeCode) {
        return MapstructUtils.convert(getActiveActivityEntity(businessCode, gradeCode), GradeActivityVO.class);
    }

    /**
     * 查询启用中且在有效期内的等级活动实体
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码
     */
    private GradeActivity getActiveActivityEntity(String businessCode, String gradeCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(gradeCode, BizErrors.E23000003.errorCode(), "等级组件编码不能为空");
        GradeActivity activity = gradeActivityMapper.selectActiveByBusinessCodeAndGradeCode(
                businessCode, gradeCode.trim());
        if (!Objects.nonNull(activity)) {
            throw new BizRuntimeException(BizErrors.E23090001);
        }
        return activity;
    }

    /**
     * 查询等级组件下等级项配置
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码
     */
    private List<GradeLevel> requireLevels(String businessCode, String gradeCode) {
        List<GradeLevel> levels = gradeLevelMapper.selectByBusinessCodeAndGradeCode(businessCode, gradeCode);
        Condition.checkNotEmpty(levels, BizErrors.E23090002);
        return levels;
    }

    @Override
    public List<GradeLevelVO> getGradeLevels(String businessCode, String gradeCode) {
        GradeActivity activity = getActiveActivityEntity(businessCode, gradeCode);
        return MapstructUtils.convert(requireLevels(activity.getBusinessCode(), activity.getGradeCode()),
                GradeLevelVO.class);
    }

    @Override
    public boolean isMaxGrade(String businessCode, String gradeCode, String userId) {
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        GradeActivity activity = getActiveActivityEntity(businessCode, gradeCode);
        String resolvedGradeCode = activity.getGradeCode();
        GradeLevel max = gradeLevelMapper.selectMaxLevelByGradeCode(activity.getBusinessCode(), resolvedGradeCode);
        if (!Objects.nonNull(max) || !Objects.nonNull(max.getLevelId())) {
            return true;
        }
        GradeUser user = gradeUserMapper.selectByBusinessAndUser(activity.getBusinessCode(), resolvedGradeCode, userId);
        if (!Objects.nonNull(user)) {
            return max.getLevelId() <= 1;
        }
        return user.getCurrentLevelId() >= max.getLevelId();
    }

    @Override
    public GradeResultVO queryGrade(String businessCode, String gradeCode, String userId) {
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        GradeActivity activity = getActiveActivityEntity(businessCode, gradeCode);
        String resolvedBusinessCode = activity.getBusinessCode();
        String resolvedGradeCode = activity.getGradeCode();
        List<GradeLevel> levels = requireLevels(resolvedBusinessCode, resolvedGradeCode);
        GradeUser user = gradeUserMapper.selectByBusinessAndUser(resolvedBusinessCode, resolvedGradeCode, userId);
        return doBuildGradeResult(levels, user, activity);
    }

    @Override
    public Map<String, GradeResultVO> queryGrades(String businessCode, String gradeCode, List<String> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        GradeActivity activity = getActiveActivityEntity(businessCode, gradeCode);
        String resolvedBusinessCode = activity.getBusinessCode();
        String resolvedGradeCode = activity.getGradeCode();
        List<GradeLevel> levels = requireLevels(resolvedBusinessCode, resolvedGradeCode);
        Map<String, GradeUser> userMap = gradeUserMapper.selectByBusinessAndUserIds(
                resolvedBusinessCode, resolvedGradeCode, userIds.stream().distinct().toList()).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(GradeUser::getUserId, Function.identity(), (a, b) -> b));
        Map<String, GradeResultVO> result = new HashMap<>(userIds.size());
        for (String userId : userIds) {
            result.put(userId, doBuildGradeResult(levels, userMap.get(userId), activity));
        }
        return result;
    }

    @Override
    public GradeResultVO submitScore(String businessCode, String gradeCode, String userId, long score, boolean upgradeUnlimited) {
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        Condition.checkPositive(score, BizErrors.E23090003);
        GradeActivity activity = getActiveActivityEntity(businessCode, gradeCode);
        String resolvedBusinessCode = activity.getBusinessCode();
        String resolvedGradeCode = activity.getGradeCode();

        String lockKey = gradeUserLockKey(resolvedBusinessCode, resolvedGradeCode, userId);
        boolean locked = lockService.tryLock(lockKey, LOCK_WAIT_SECONDS, LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
        if (!locked) {
            throw new BizRuntimeException(BizErrors.E23000006);
        }
        try {
            return doSubmitScore(resolvedBusinessCode, resolvedGradeCode, userId, score, upgradeUnlimited, activity);
        } finally {
            lockService.unlock(lockKey);
        }
    }

    /**
     * 锁内执行经验累加与升级判定，尽量复用内存中的用户等级状态减少查询次数
     */
    private GradeResultVO doSubmitScore(String businessCode, String gradeCode, String userId, long score,
                                        boolean upgradeUnlimited, GradeActivity activity) {
        List<GradeLevel> levels = requireLevels(businessCode, gradeCode);
        GradeUser user = gradeUserMapper.selectByBusinessAndUser(businessCode, gradeCode, userId);
        LocalDateTime now = LocalDateTime.now();
        if (!Objects.nonNull(user)) {
            user = new GradeUser();
            user.setBusinessCode(businessCode);
            user.setGradeCode(gradeCode);
            user.setUserId(userId);
            user.setCurrentLevelId(1);
            user.setTotalScore(score);
            user.setLastScoreTime(now);
            user.setCreateTime(now);
            user.setUpdateTime(now);
            if (gradeUserMapper.insert(user) <= 0) {
                throw new BizRuntimeException(BizErrors.E23000010);
            }
        } else {
            if (gradeUserMapper.increaseScore(businessCode, gradeCode, userId, user.getId(), score, now) <= 0) {
                throw new BizRuntimeException(BizErrors.E23000010);
            }
            user.setTotalScore(Objects.requireNonNullElse(user.getTotalScore(), 0L) + score);
            user.setLastScoreTime(now);
        }

        UpgradeOutcome outcome = tryUpgrade(user, levels, upgradeUnlimited, now);
        GradeResultVO result = doBuildGradeResult(levels, user, activity);
        result.setUpgraded(outcome.upgraded());
        result.setUpgradeAward(outcome.award());
        return result;
    }

    /** 升级判定结果与升级奖励记录 */
    private record UpgradeOutcome(boolean upgraded, AwardRecordVO award) {
    }

    /**
     * 尝试升级
     *
     * @param user             用户等级实体
     * @param levels           等级项实体列表
     * @param upgradeUnlimited true-可连续跨多级升级，false-单次最多升一级
     * @param now              当前时间
     */
    private UpgradeOutcome tryUpgrade(GradeUser user, List<GradeLevel> levels, boolean upgradeUnlimited, LocalDateTime now) {
        int currentLevel = user.getCurrentLevelId();
        int targetLevel = currentLevel;

        for (GradeLevel lv : levels) {
            if (lv.getLevelId() <= currentLevel) {
                continue;
            }
            if (user.getTotalScore() >= lv.getRequiredScore()) {
                targetLevel = lv.getLevelId();
                if (!upgradeUnlimited) {
                    break;
                }
            } else {
                break;
            }
        }

        if (targetLevel <= currentLevel) {
            return new UpgradeOutcome(false, null);
        }

        int affected = gradeUserMapper.upgradeLevel(user.getBusinessCode(), user.getGradeCode(), user.getUserId(),
                user.getId(), targetLevel, now);
        if (affected <= 0) {
            // 原子升级失败说明并发下已被其他请求升级，不能返回升级成功
            GradeUser fresh = gradeUserMapper.selectById(user.getId());
            if (Objects.nonNull(fresh)) {
                user.setCurrentLevelId(fresh.getCurrentLevelId());
            }
            return new UpgradeOutcome(false, null);
        }
        user.setCurrentLevelId(targetLevel);
        return new UpgradeOutcome(true, sendUpgradeAward(user, levels, targetLevel));
    }

    /** 升级成功后按目标等级配置的奖池发奖，发奖失败降级不影响升级结果 */
    private AwardRecordVO sendUpgradeAward(GradeUser user, List<GradeLevel> levels, int targetLevel) {
        GradeLevel target = levels.stream()
                .filter(lv -> Objects.nonNull(lv.getLevelId()) && lv.getLevelId() == targetLevel)
                .findFirst().orElse(null);
        if (Objects.isNull(target) || !StringUtils.hasText(target.getAwardPoolCode())) {
            return null;
        }
        String poolCode = target.getAwardPoolCode().trim();
        try {
            return awardApi.sendByPool(user.getBusinessCode(), poolCode, user.getUserId(), user.getGradeCode());
        } catch (Exception e) {
            log.warn("等级升级发奖失败，不影响升级结果: businessCode={}, gradeCode={}, levelId={}, poolCode={}, userId={}",
                    user.getBusinessCode(), user.getGradeCode(), targetLevel, poolCode, user.getUserId(), e);
            return null;
        }
    }

    @Override
    public GradeResultVO resetGrade(String businessCode, String gradeCode, String userId) {
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        GradeActivity activity = getActiveActivityEntity(businessCode, gradeCode);
        String resolvedBusinessCode = activity.getBusinessCode();
        String resolvedGradeCode = activity.getGradeCode();

        String lockKey = gradeUserLockKey(resolvedBusinessCode, resolvedGradeCode, userId);
        boolean locked = lockService.tryLock(lockKey, LOCK_WAIT_SECONDS, LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
        if (!locked) {
            throw new BizRuntimeException(BizErrors.E23000006);
        }
        try {
            return doResetGrade(resolvedBusinessCode, resolvedGradeCode, userId, activity);
        } finally {
            lockService.unlock(lockKey);
        }
    }

    /**
     * 锁内执行等级重置，使用原子 SQL 只更新允许变更的列
     */
    private GradeResultVO doResetGrade(String businessCode, String gradeCode, String userId, GradeActivity activity) {
        List<GradeLevel> levels = requireLevels(businessCode, gradeCode);
        GradeUser user = gradeUserMapper.selectByBusinessAndUser(businessCode, gradeCode, userId);
        LocalDateTime now = LocalDateTime.now();
        if (Objects.isNull(user)) {
            user = new GradeUser();
            user.setBusinessCode(businessCode);
            user.setGradeCode(gradeCode);
            user.setUserId(userId);
            user.setCurrentLevelId(1);
            user.setTotalScore(0L);
            user.setLastScoreTime(now);
            user.setCreateTime(now);
            user.setUpdateTime(now);
            if (gradeUserMapper.insert(user) <= 0) {
                throw new BizRuntimeException(BizErrors.E23000010);
            }
        } else {
            if (gradeUserMapper.resetLevel(businessCode, gradeCode, userId, user.getId(), now) <= 0) {
                throw new BizRuntimeException(BizErrors.E23000010);
            }
            user.setCurrentLevelId(1);
            user.setTotalScore(0L);
        }
        return doBuildGradeResult(levels, user, activity);
    }

    /**
     * 组装用户等级查询结果
     *
     * @param levels   非空等级项实体列表
     * @param user     用户等级实体，未初始化时传 null
     * @param activity 等级活动实体
     */
    private GradeResultVO doBuildGradeResult(List<GradeLevel> levels, GradeUser user, GradeActivity activity) {
        Condition.checkNotEmpty(levels, BizErrors.E23090002);

        int currentLevel;
        long totalScore;
        if (!Objects.nonNull(user)) {
            currentLevel = 1;
            totalScore = 0L;
        } else {
            currentLevel = Objects.nonNull(user.getCurrentLevelId()) ? user.getCurrentLevelId() : 1;
            totalScore = Objects.nonNull(user.getTotalScore()) ? user.getTotalScore() : 0L;
        }

        GradeLevel currentConfig = levels.stream()
                .filter(lv -> Objects.nonNull(lv.getLevelId()) && lv.getLevelId() == currentLevel)
                .findFirst().orElse(null);

        // 等级 ID 可能不连续，取大于当前等级的最小等级作为下一级
        GradeLevel nextConfig = levels.stream()
                .filter(lv -> Objects.nonNull(lv.getLevelId()) && lv.getLevelId() > currentLevel)
                .min(Comparator.comparingInt(GradeLevel::getLevelId))
                .orElse(null);

        GradeLevel maxConfig = levels.stream()
                .filter(lv -> Objects.nonNull(lv.getLevelId()))
                .max(Comparator.comparingInt(GradeLevel::getLevelId))
                .orElse(null);
        boolean atMax = currentLevel >= maxConfig.getLevelId();

        GradeResultVO result = new GradeResultVO();
        result.setGradeCode(Objects.nonNull(activity) ? activity.getGradeCode() : null);
        result.setStartTime(Objects.nonNull(activity) ? activity.getStartTime() : null);
        result.setEndTime(Objects.nonNull(activity) ? activity.getEndTime() : null);
        result.setUpgraded(false);
        result.setTotalScore(totalScore);
        result.setCurrentGradeId(currentLevel);
        result.setCurrentGradeCode(Objects.nonNull(currentConfig) ? currentConfig.getLevelCode() : null);
        result.setCurrentGradeName(Objects.nonNull(currentConfig) ? currentConfig.getLevelName() : null);
        result.setCurrentGradeScore(Objects.nonNull(currentConfig) ? currentConfig.getRequiredScore() : 0L);
        result.setCurrentGrade(Objects.nonNull(currentConfig)
                ? MapstructUtils.convert(currentConfig, GradeLevelVO.class) : null);
        result.setMaxGradeId(maxConfig.getLevelId());
        result.setMaxGradeCode(maxConfig.getLevelCode());
        result.setMaxGradeName(maxConfig.getLevelName());
        result.setAtMaxGrade(atMax);

        if (Objects.nonNull(nextConfig)) {
            long gap = nextConfig.getRequiredScore() - totalScore;
            if (gap < 0) {
                gap = 0;
            }
            result.setNextGradeId(nextConfig.getLevelId());
            result.setNextGradeCode(nextConfig.getLevelCode());
            result.setNextGradeName(nextConfig.getLevelName());
            result.setNextNeedScore(gap);
            result.setNextGradeScore(nextConfig.getRequiredScore());
            result.setNextGrade(MapstructUtils.convert(nextConfig, GradeLevelVO.class));
        } else {
            result.setNextGradeId(null);
            result.setNextNeedScore(0L);
            result.setNextGradeScore(0L);
        }
        return result;
    }

    @Override
    public List<GradeActivityVO> listActivities(String businessCode, String keyword, Integer status) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        String safeKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return MapstructUtils.convert(
                gradeActivityMapper.selectActivitiesByCondition(businessCode, safeKeyword, status),
                GradeActivityVO.class);
    }

    @Override
    public GradeActivityVO getActivityById(Long activityId) {
        return MapstructUtils.convert(getActivityEntityById(activityId), GradeActivityVO.class);
    }

    @Override
    public int createActivity(GradeActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        Condition.checkNotBlank(bo.getActivityName(), BizErrors.E23000003.errorCode(), "活动名称不能为空");
        validateActivityStatus(bo.getStatus());
        validateTimeRange(bo.getStartTime(), bo.getEndTime());

        String gradeCode = normalizeCode(bo.getGradeCode());
        if (!Objects.nonNull(gradeCode)) {
            gradeCode = BizCodeUtils.gradeCode();
        }
        if (Objects.nonNull(gradeActivityMapper.selectByBusinessCodeAndGradeCode(bo.getBusinessCode(), gradeCode))) {
            throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "等级组件编码已存在");
        }

        LocalDateTime now = LocalDateTime.now();
        GradeActivity entity = MapstructUtils.convert(bo, GradeActivity.class);
        entity.setGradeCode(gradeCode);
        entity.setActivityName(bo.getActivityName().trim());
        entity.setStatus(Objects.nonNull(bo.getStatus()) ? bo.getStatus() : 1);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        int rows = gradeActivityMapper.insert(entity);
        if (rows <= 0) {
            throw new BizRuntimeException(BizErrors.E23000010);
        }
        return rows;
    }

    @Override
    public int updateActivity(GradeActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotNull(bo.getId(), BizErrors.E23000005);
        Condition.checkNotBlank(bo.getActivityName(), BizErrors.E23000003.errorCode(), "活动名称不能为空");
        validateActivityStatus(bo.getStatus());
        validateTimeRange(bo.getStartTime(), bo.getEndTime());
        GradeActivity exist = getActivityEntityById(bo.getId());
        checkBusinessCode(exist.getBusinessCode(), bo.getBusinessCode());

        // 显式写入介绍与起止时间（含 null），避免 updateById 忽略 null 导致清空失效
        return gradeActivityMapper.updateActivity(exist.getBusinessCode(), exist.getGradeCode(), exist.getId(),
                bo.getActivityName().trim(), bo.getDescription(), bo.getStartTime(), bo.getEndTime(),
                Objects.nonNull(bo.getStatus()) ? bo.getStatus() : exist.getStatus(),
                LocalDateTime.now());
    }

    @Override
    public int updateStatus(Long id, Integer status) {
        Condition.checkNotNull(id, BizErrors.E23000005);
        Condition.checkTrue(Objects.nonNull(status) && (status == 0 || status == 1),
                BizErrors.E23000003.errorCode(), "活动状态只能为 0 或 1");
        return gradeActivityMapper.update(null, Wrappers.lambdaUpdate(GradeActivity.class)
                .set(GradeActivity::getStatus, status)
                .set(GradeActivity::getUpdateTime, LocalDateTime.now())
                .eq(GradeActivity::getId, id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteActivity(String businessCode, Long activityId) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        GradeActivity exist = getActivityEntityById(activityId);
        checkBusinessCode(exist.getBusinessCode(), businessCode);
        gradeLevelMapper.deleteByGradeCode(exist.getBusinessCode(), exist.getGradeCode());
        gradeUserMapper.deleteByGradeCode(exist.getBusinessCode(), exist.getGradeCode());
        return gradeActivityMapper.deleteActivity(exist.getBusinessCode(), exist.getGradeCode(), exist.getId()) > 0;
    }

    @Override
    public List<GradeLevelVO> listLevels(String businessCode, String gradeCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(gradeCode, BizErrors.E23000003.errorCode(), "等级组件编码不能为空");
        return MapstructUtils.convert(
                gradeLevelMapper.selectByBusinessCodeAndGradeCode(businessCode, gradeCode), GradeLevelVO.class);
    }

    @Override
    public GradeLevelVO getLevelById(Long levelId) {
        return MapstructUtils.convert(getLevelEntityById(levelId), GradeLevelVO.class);
    }

    @Override
    public int addLevel(GradeLevelBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        Condition.checkNotBlank(bo.getGradeCode(), BizErrors.E23000003.errorCode(), "等级组件编码不能为空");
        requireActivityByCode(bo.getBusinessCode(), bo.getGradeCode());
        validateLevel(true, bo.getLevelId(), bo.getLevelName(), bo.getRequiredScore());
        if (Objects.nonNull(gradeLevelMapper.selectByLevelId(
                bo.getBusinessCode(), bo.getGradeCode(), bo.getLevelId()))) {
            throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "等级 ID 已存在: " + bo.getLevelId());
        }
        validateRequiredScore(bo.getBusinessCode(), bo.getGradeCode(), bo.getLevelId(), bo.getRequiredScore(), null);

        LocalDateTime now = LocalDateTime.now();
        GradeLevel entity = MapstructUtils.convert(bo, GradeLevel.class);
        entity.setLevelName(bo.getLevelName().trim());
        entity.setLevelCode(normalizeCode(bo.getLevelCode()));
        entity.setAwardPoolCode(normalizeCode(bo.getAwardPoolCode()));
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        int rows = gradeLevelMapper.insert(entity);
        if (rows <= 0) {
            throw new BizRuntimeException(BizErrors.E23000010);
        }
        return rows;
    }

    @Override
    public int updateLevel(GradeLevelBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotNull(bo.getId(), BizErrors.E23000005);
        validateLevel(false, null, bo.getLevelName(), bo.getRequiredScore());
        GradeLevel exist = getLevelEntityById(bo.getId());
        checkBusinessCode(exist.getBusinessCode(), bo.getBusinessCode());
        validateRequiredScore(exist.getBusinessCode(), exist.getGradeCode(),
                exist.getLevelId(), bo.getRequiredScore(), exist.getId());

        return gradeLevelMapper.updateLevel(exist.getBusinessCode(), exist.getGradeCode(), exist.getLevelId(),
                exist.getId(), normalizeCode(bo.getLevelCode()), bo.getLevelName().trim(), bo.getRequiredScore(),
                normalizeCode(bo.getAwardPoolCode()), LocalDateTime.now());
    }

    @Override
    public void deleteLevel(String businessCode, Long levelId) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        GradeLevel exist = getLevelEntityById(levelId);
        checkBusinessCode(exist.getBusinessCode(), businessCode);
        gradeLevelMapper.deleteLevel(exist.getBusinessCode(), exist.getGradeCode(), exist.getLevelId(), exist.getId());
    }

    /**
     * 校验入参业务编码与实体归属一致
     */
    private void checkBusinessCode(String expected, String actual) {
        if (StringUtils.hasText(actual)) {
            Condition.checkTrue(expected.equals(actual.trim()), BizErrors.E23000007);
        }
    }

    private GradeActivity getActivityEntityById(Long activityId) {
        Condition.checkNotNull(activityId, BizErrors.E23000005);
        GradeActivity activity = gradeActivityMapper.selectById(activityId);
        if (!Objects.nonNull(activity)) {
            throw new BizRuntimeException(BizErrors.E23090001.errorCode(), "等级活动不存在: " + activityId);
        }
        return activity;
    }

    private GradeLevel getLevelEntityById(Long levelId) {
        Condition.checkNotNull(levelId, BizErrors.E23090008);
        GradeLevel level = gradeLevelMapper.selectById(levelId);
        if (!Objects.nonNull(level)) {
            throw new BizRuntimeException(BizErrors.E23090008.errorCode(), "等级项不存在: " + levelId);
        }
        return level;
    }

    private void requireActivityByCode(String businessCode, String gradeCode) {
        GradeActivity activity = gradeActivityMapper.selectByBusinessCodeAndGradeCode(businessCode, gradeCode);
        if (!Objects.nonNull(activity)) {
            throw new BizRuntimeException(BizErrors.E23090001.errorCode(), "等级组件不存在: " + gradeCode);
        }
    }

    private void validateActivityStatus(Integer status) {
        Condition.checkTrue(!Objects.nonNull(status) || status == 0 || status == 1,
                BizErrors.E23000003.errorCode(), "活动状态只能为 0 或 1");
    }

    private void validateTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if (Objects.nonNull(startTime) && Objects.nonNull(endTime) && !startTime.isBefore(endTime)) {
            throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "结束时间必须晚于开始时间");
        }
    }

    private void validateLevel(boolean create, Integer levelId, String levelName, Long requiredScore) {
        if (create) {
            Condition.checkNotNull(levelId, BizErrors.E23000003.errorCode(), "等级 ID 不能为空");
            Condition.checkTrue(levelId >= 1, BizErrors.E23000003.errorCode(), "等级 ID 必须从 1 开始");
        }
        Condition.checkNotBlank(levelName, BizErrors.E23000003.errorCode(), "等级名称不能为空");
        Condition.checkNotNull(requiredScore, BizErrors.E23000003.errorCode(), "所需累计经验值不能为空");
        Condition.checkTrue(requiredScore >= 0, BizErrors.E23000003.errorCode(), "所需累计经验值不能为负数");
    }

    private void validateRequiredScore(String businessCode, String gradeCode, Integer levelId,
                                       long requiredScore, Long excludeId) {
        List<GradeLevel> levels = gradeLevelMapper.selectByBusinessCodeAndGradeCode(businessCode, gradeCode);
        for (GradeLevel lv : levels) {
            if (Objects.nonNull(excludeId) && excludeId.equals(lv.getId())) {
                continue;
            }
            if (Objects.isNull(lv.getLevelId()) || Objects.isNull(lv.getRequiredScore())) {
                continue;
            }
            if (lv.getLevelId() < levelId && lv.getRequiredScore() >= requiredScore) {
                throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "所需经验值必须高于低等级");
            }
            if (lv.getLevelId() > levelId && lv.getRequiredScore() <= requiredScore) {
                throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "所需经验值必须低于高等级");
            }
        }
    }

    private String normalizeCode(String code) {
        if (!Objects.nonNull(code)) {
            return null;
        }
        String trimmed = code.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
