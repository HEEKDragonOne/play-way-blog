package com.tothefor.grade.service.impl;

import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.service.LockService;
import com.tothefor.core.util.BizCodeUtils;
import com.tothefor.core.util.Condition;
import com.tothefor.core.util.LockKeyUtils;
import com.tothefor.core.util.MapstructUtils;
import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeActivityStatusBO;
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
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 等级服务核心实现，负责活动与等级查询、经验累计升级与等级重置。
 *
 * <p>
 * 数据模型：等级活动负责业务级配置与启用/有效期校验，等级项与用户等级两张业务表
 * 以 business_code 与 grade_code 关联等级组件，活动可参与性由等级活动控制；
 * 奖品发放及发奖记录由 award 模块统一负责，等级项可通过 award_rule_code 关联奖池规则。
 * </p>
 *
 * <p>
 * 并发控制：先获取分布式锁再开启事务（锁范围大于事务范围），避免等锁期间占用数据库连接；
 * 升级、经验累加与重置均由原子 SQL 及唯一键兜底。
 * </p>
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
@RequiredArgsConstructor
public class GradeServiceImpl implements GradeService {

    /** 分布式锁等待时间（秒） */
    private static final long LOCK_WAIT_SECONDS = 3L;

    /** 分布式锁持有时间（秒） */
    private static final long LOCK_LEASE_SECONDS = 30L;

    /** 等级活动 Mapper */
    private final GradeActivityMapper gradeActivityMapper;
    /** 等级项 Mapper */
    private final GradeLevelMapper gradeLevelMapper;
    /** 用户等级 Mapper */
    private final GradeUserMapper gradeUserMapper;
    /** 分布式锁服务 */
    private final LockService lockService;
    /** 事务模板（由自动配置提供，获取锁之后再开启事务） */
    private final ObjectProvider<TransactionTemplate> transactionTemplateProvider;

    /**
     * 构造用户等级维度的锁 Key，用于串行化同一用户的经验提交与重置。
     *
     * @param businessCode 业务编码
     * @param userId      用户 ID
     * @return 锁 Key
     */
    private static String gradeUserLockKey(String businessCode, String userId) {
        return LockKeyUtils.build("grade", businessCode, "user", userId);
    }

    /**
     * 在分布式锁获取成功之后再开启事务，避免等锁期间占用数据库连接。
     *
     * @param action 事务内业务逻辑
     * @param <T>    返回结果类型
     * @return 业务逻辑返回值
     */
    private <T> T inTransaction(Supplier<T> action) {
        TransactionTemplate template = Objects.nonNull(transactionTemplateProvider)
                ? transactionTemplateProvider.getIfAvailable() : null;
        return Objects.nonNull(template) ? template.execute(status -> action.get()) : action.get();
    }

    /**
     * 查询当前启用中且在有效期内的等级活动，并转换为出参对象。
     *
     * @param businessCode 业务编码，不能为空
     * @return 等级活动，不存在或不可用时抛出异常
     */
    @Override
    public GradeActivityVO getActiveActivity(String businessCode) {
        return MapstructUtils.convert(getActiveActivityEntity(businessCode), GradeActivityVO.class);
    }

    /**
     * 查询等级活动实体，供服务内部校验有效期与组装查询结果使用。
     *
     * @param businessCode 业务编码，不能为空
     * @return 等级活动实体，不存在时抛出异常
     */
    private GradeActivity getActiveActivityEntity(String businessCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        GradeActivity activity = gradeActivityMapper.selectActiveByBusinessCode(businessCode);
        if (!Objects.nonNull(activity)) {
            throw new BizRuntimeException(BizErrors.E23090001);
        }
        return activity;
    }

    /**
     * 查询等级组件下等级项配置，空配置直接拒绝，避免后续组装结果时越界。
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码
     * @return 非空等级项列表
     */
    private List<GradeLevel> requireLevels(String businessCode, String gradeCode) {
        List<GradeLevel> levels = gradeLevelMapper.selectByBusinessCodeAndGradeCode(businessCode, gradeCode);
        Condition.checkNotEmpty(levels, BizErrors.E23090002);
        return levels;
    }

    /**
     * 查询启用中等级组件下的全部等级项，并转换为出参对象。
     *
     * @param businessCode 业务编码，不能为空
     * @return 等级项列表，无数据时抛出异常
     */
    @Override
    public List<GradeLevelVO> getGradeLevels(String businessCode) {
        GradeActivity activity = getActiveActivityEntity(businessCode);
        return MapstructUtils.convert(requireLevels(businessCode, activity.getGradeCode()), GradeLevelVO.class);
    }

    /**
     * 判断用户是否已达最高等级，未初始化的用户按最低级处理。
     *
     * @param businessCode 业务编码
     * @param userId      用户 ID，不能为空
     * @return true-已达最高等级，false-未达到
     */
    @Override
    public boolean isMaxGrade(String businessCode, String userId) {
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        GradeActivity activity = getActiveActivityEntity(businessCode);
        GradeLevel max = gradeLevelMapper.selectMaxLevelByGradeCode(businessCode, activity.getGradeCode());
        if (!Objects.nonNull(max) || !Objects.nonNull(max.getLevelId())) {
            return true;
        }
        GradeUser user = gradeUserMapper.selectByBusinessAndUser(businessCode, activity.getGradeCode(), userId);
        if (!Objects.nonNull(user)) {
            return max.getLevelId() <= 1;
        }
        return user.getCurrentLevelId() >= max.getLevelId();
    }

    /**
     * 查询用户当前等级及完整上下文。
     *
     * @param businessCode 业务编码
     * @param userId       用户 ID，不能为空
     * @return 用户等级查询结果
     */
    @Override
    public GradeResultVO queryGrade(String businessCode, String userId) {
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        GradeActivity activity = getActiveActivityEntity(businessCode);
        List<GradeLevel> levels = requireLevels(businessCode, activity.getGradeCode());
        GradeUser user = gradeUserMapper.selectByBusinessAndUser(businessCode, activity.getGradeCode(), userId);
        return doBuildGradeResult(levels, user, activity);
    }

    /**
     * 提交经验值并在分布式锁与事务内完成升级判定，单次最多提升一级或可连续跨级。
     *
     * @param businessCode     业务编码
     * @param userId           用户 ID，不能为空
     * @param score            经验值增量，必须大于 0
     * @param upgradeUnlimited true-可连续跨多级升级，false-单次最多升一级
     * @return 升级后的等级查询结果
     */
    @Override
    public GradeResultVO submitScore(String businessCode, String userId, long score, boolean upgradeUnlimited) {
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        Condition.checkPositive(score, BizErrors.E23090003);
        GradeActivity activity = getActiveActivityEntity(businessCode);

        String lockKey = gradeUserLockKey(businessCode, userId);
        boolean locked = lockService.tryLock(lockKey, LOCK_WAIT_SECONDS, LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
        if (!locked) {
            throw new BizRuntimeException(BizErrors.E23000006);
        }
        try {
            return inTransaction(() -> doSubmitScore(businessCode, userId, score, upgradeUnlimited, activity));
        } finally {
            lockService.unlock(lockKey);
        }
    }

    /**
     * 锁内执行经验累加与升级判定，尽量复用内存中的用户等级状态减少查询次数。
     */
    private GradeResultVO doSubmitScore(String businessCode, String userId, long score,
                                        boolean upgradeUnlimited, GradeActivity activity) {
        List<GradeLevel> levels = requireLevels(businessCode, activity.getGradeCode());
        GradeUser user = gradeUserMapper.selectByBusinessAndUser(businessCode, activity.getGradeCode(), userId);
        LocalDateTime now = LocalDateTime.now();
        if (!Objects.nonNull(user)) {
            user = new GradeUser();
            user.setBusinessCode(businessCode);
            user.setGradeCode(activity.getGradeCode());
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
            if (gradeUserMapper.increaseScore(user.getId(), score) <= 0) {
                throw new BizRuntimeException(BizErrors.E23000010);
            }
            user.setTotalScore(Objects.requireNonNullElse(user.getTotalScore(), 0L) + score);
            user.setLastScoreTime(now);
        }

        boolean upgraded = tryUpgrade(user, levels, upgradeUnlimited, now);
        GradeResultVO result = doBuildGradeResult(levels, user, activity);
        result.setUpgraded(upgraded);
        return result;
    }

    /**
     * 尝试升级，在已有锁与事务内执行。
     *
     * @param user             用户等级实体
     * @param levels           等级项实体列表
     * @param upgradeUnlimited true-可连续跨多级升级，false-单次最多升一级
     * @param now              当前时间
     * @return true 表示本次确实升了一级
     */
    private boolean tryUpgrade(GradeUser user, List<GradeLevel> levels, boolean upgradeUnlimited, LocalDateTime now) {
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
            return false;
        }

        int affected = gradeUserMapper.upgradeLevel(user.getId(), targetLevel, now);
        if (affected <= 0) {
            // 原子升级失败说明并发下已被其他请求升级，不能返回升级成功
            GradeUser fresh = gradeUserMapper.selectById(user.getId());
            if (Objects.nonNull(fresh)) {
                user.setCurrentLevelId(fresh.getCurrentLevelId());
            }
            return false;
        }
        user.setCurrentLevelId(targetLevel);
        return true;
    }

    /**
     * 重置用户等级至最低级，经验清零。
     *
     * @param businessCode 业务编码
     * @param userId       用户 ID，不能为空
     * @return 重置后的等级查询结果
     */
    @Override
    public GradeResultVO resetGrade(String businessCode, String userId) {
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        GradeActivity activity = getActiveActivityEntity(businessCode);

        String lockKey = gradeUserLockKey(businessCode, userId);
        boolean locked = lockService.tryLock(lockKey, LOCK_WAIT_SECONDS, LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
        if (!locked) {
            throw new BizRuntimeException(BizErrors.E23000006);
        }
        try {
            return inTransaction(() -> doResetGrade(businessCode, userId, activity));
        } finally {
            lockService.unlock(lockKey);
        }
    }

    /**
     * 锁内执行等级重置，使用原子 SQL 只更新允许变更的列。
     */
    private GradeResultVO doResetGrade(String businessCode, String userId, GradeActivity activity) {
        List<GradeLevel> levels = requireLevels(businessCode, activity.getGradeCode());
        GradeUser user = gradeUserMapper.selectByBusinessAndUser(businessCode, activity.getGradeCode(), userId);
        LocalDateTime now = LocalDateTime.now();
        if (!Objects.nonNull(user)) {
            user = new GradeUser();
            user.setBusinessCode(businessCode);
            user.setGradeCode(activity.getGradeCode());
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
            if (gradeUserMapper.resetLevel(user.getId(), now) <= 0) {
                throw new BizRuntimeException(BizErrors.E23000010);
            }
            user.setCurrentLevelId(1);
            user.setTotalScore(0L);
        }
        return doBuildGradeResult(levels, user, activity);
    }

    /**
     * 组装用户等级查询结果，当前等级与下一等级配置转换为出参对象。
     *
     * @param levels   非空等级项实体列表
     * @param user     用户等级实体，未初始化时传 null
     * @param activity 等级活动实体
     * @return 用户等级查询结果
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

    /**
     * 查询业务下全部等级活动（含禁用），供后台配置使用。
     *
     * @param businessCode 业务编码，不能为空
     * @return 等级活动列表
     */
    @Override
    public List<GradeActivityVO> listActivities(String businessCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        return MapstructUtils.convert(gradeActivityMapper.selectByBusinessCode(businessCode), GradeActivityVO.class);
    }

    /**
     * 按主键查询等级活动。
     *
     * @param activityId 活动主键，不能为空
     * @return 等级活动，不存在时抛异常
     */
    @Override
    public GradeActivityVO getActivityById(Long activityId) {
        return MapstructUtils.convert(getActivityEntityById(activityId), GradeActivityVO.class);
    }

    /**
     * 新建等级活动，gradeCode 为空时自动生成，默认启用。
     *
     * @param bo 活动入参，businessCode 与 activityName 必填
     * @return 创建后的等级活动
     */
    @Override
    public GradeActivityVO createActivity(GradeActivityBO bo) {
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
        if (gradeActivityMapper.insert(entity) <= 0) {
            throw new BizRuntimeException(BizErrors.E23000010);
        }
        return MapstructUtils.convert(entity, GradeActivityVO.class);
    }

    /**
     * 更新等级活动，业务编码与组件编码沿用原值，起止时间均为空时清空时间窗。
     *
     * @param bo 活动更新入参，id 必填
     * @return 更新后的等级活动
     */
    @Override
    public GradeActivityVO updateActivity(GradeActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotNull(bo.getId(), BizErrors.E23000005);
        Condition.checkNotBlank(bo.getActivityName(), BizErrors.E23000003.errorCode(), "活动名称不能为空");
        validateActivityStatus(bo.getStatus());
        validateTimeRange(bo.getStartTime(), bo.getEndTime());
        GradeActivity exist = getActivityEntityById(bo.getId());

        boolean clearTime = !Objects.nonNull(bo.getStartTime()) && !Objects.nonNull(bo.getEndTime());
        GradeActivity entity = MapstructUtils.convert(bo, GradeActivity.class);
        entity.setBusinessCode(exist.getBusinessCode());
        entity.setGradeCode(exist.getGradeCode());
        entity.setActivityName(bo.getActivityName().trim());
        entity.setStatus(Objects.nonNull(bo.getStatus()) ? bo.getStatus() : exist.getStatus());
        entity.setCreateTime(exist.getCreateTime());
        entity.setUpdateTime(LocalDateTime.now());
        gradeActivityMapper.updateById(entity);
        if (clearTime) {
            gradeActivityMapper.clearTime(bo.getId());
        }
        return MapstructUtils.convert(getActivityEntityById(bo.getId()), GradeActivityVO.class);
    }

    /**
     * 启用或禁用等级活动，仅更新状态与更新时间。
     *
     * @param bo 状态变更入参
     * @return 状态变更后的等级活动
     */
    @Override
    public GradeActivityVO changeActivityStatus(GradeActivityStatusBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotNull(bo.getActivityId(), BizErrors.E23000005);
        validateActivityStatus(bo.getStatus());
        Condition.checkNotNull(bo.getStatus(), BizErrors.E23000003.errorCode(), "活动状态不能为空");
        getActivityEntityById(bo.getActivityId());
        GradeActivity update = new GradeActivity();
        update.setId(bo.getActivityId());
        update.setStatus(bo.getStatus());
        update.setUpdateTime(LocalDateTime.now());
        gradeActivityMapper.updateById(update);
        return MapstructUtils.convert(getActivityEntityById(bo.getActivityId()), GradeActivityVO.class);
    }

    /**
     * 删除等级活动，并级联清理该组件下的等级项与用户等级记录。
     *
     * @param activityId 活动主键
     * @return 删除成功返回 true
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteActivity(Long activityId) {
        GradeActivity exist = getActivityEntityById(activityId);
        gradeLevelMapper.deleteByGradeCode(exist.getBusinessCode(), exist.getGradeCode());
        gradeUserMapper.deleteByGradeCode(exist.getBusinessCode(), exist.getGradeCode());
        return gradeActivityMapper.deleteById(activityId) > 0;
    }

    /**
     * 查询指定等级组件下的全部等级项，按等级 ID 升序。
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码
     * @return 等级项列表
     */
    @Override
    public List<GradeLevelVO> listLevels(String businessCode, String gradeCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(gradeCode, BizErrors.E23000003.errorCode(), "等级组件编码不能为空");
        return MapstructUtils.convert(
                gradeLevelMapper.selectByBusinessCodeAndGradeCode(businessCode, gradeCode), GradeLevelVO.class);
    }

    /**
     * 按主键查询等级项。
     *
     * @param levelId 等级项主键
     * @return 等级项，不存在时抛异常
     */
    @Override
    public GradeLevelVO getLevelById(Long levelId) {
        return MapstructUtils.convert(getLevelEntityById(levelId), GradeLevelVO.class);
    }

    /**
     * 给等级组件添加等级项，校验等级 ID 唯一且所需经验随等级递增。
     *
     * @param bo 等级项入参
     * @return 添加后的等级项
     */
    @Override
    public GradeLevelVO addLevel(GradeLevelBO bo) {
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
        entity.setAwardRuleCode(normalizeCode(bo.getAwardRuleCode()));
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        if (gradeLevelMapper.insert(entity) <= 0) {
            throw new BizRuntimeException(BizErrors.E23000010);
        }
        return MapstructUtils.convert(entity, GradeLevelVO.class);
    }

    /**
     * 更新等级项，业务编码、组件编码与等级 ID 沿用原值。
     *
     * @param bo 等级项更新入参，id 必填
     * @return 更新后的等级项
     */
    @Override
    public GradeLevelVO updateLevel(GradeLevelBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotNull(bo.getId(), BizErrors.E23000005);
        validateLevel(false, null, bo.getLevelName(), bo.getRequiredScore());
        GradeLevel exist = getLevelEntityById(bo.getId());
        validateRequiredScore(exist.getBusinessCode(), exist.getGradeCode(),
                exist.getLevelId(), bo.getRequiredScore(), exist.getId());

        GradeLevel entity = MapstructUtils.convert(bo, GradeLevel.class);
        entity.setBusinessCode(exist.getBusinessCode());
        entity.setGradeCode(exist.getGradeCode());
        entity.setLevelId(exist.getLevelId());
        entity.setLevelName(bo.getLevelName().trim());
        entity.setLevelCode(normalizeCode(bo.getLevelCode()));
        entity.setAwardRuleCode(normalizeCode(bo.getAwardRuleCode()));
        entity.setCreateTime(exist.getCreateTime());
        entity.setUpdateTime(LocalDateTime.now());
        gradeLevelMapper.updateById(entity);
        return MapstructUtils.convert(getLevelEntityById(exist.getId()), GradeLevelVO.class);
    }

    /**
     * 删除等级项。
     *
     * @param levelId 等级项主键
     */
    @Override
    public void deleteLevel(Long levelId) {
        getLevelEntityById(levelId);
        gradeLevelMapper.deleteById(levelId);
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
