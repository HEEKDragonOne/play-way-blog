package com.tothefor.grade.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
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
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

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
 * 数据模型：同一业务下可并行配置多个等级组件，活动、等级项、用户等级均以
 * business_code + grade_code 定位，运行时由调用方传入 gradeCode 区分组件；
 * 未传 gradeCode 时按 business_code 取确定性第一个启用活动，兼容旧调用。
 * 奖品发放及发奖记录由 award 模块统一负责，等级项可通过 award_rule_code 关联奖池规则。
 * </p>
 *
 * <p>
 * 并发控制：先获取分布式锁再开启事务（锁范围大于事务范围），避免等锁期间占用数据库连接；
 * 锁 Key 与原子 SQL 均带 business_code / grade_code / user_id，保证多组件互不干扰。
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

    /** 未指定组件编码时的锁 Key 占位符 */
    private static final String DEFAULT_GRADE_CODE = "DEFAULT";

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
     * 构造用户等级维度的锁 Key，带业务编码、等级组件编码与用户 ID，
     * 保证同一业务下不同组件的用户等级操作互不串行。
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码，为空时用 DEFAULT 占位
     * @param userId       用户 ID
     * @return 锁 Key
     */
    private static String gradeUserLockKey(String businessCode, String gradeCode, String userId) {
        return LockKeyUtils.build("grade", businessCode,
                StringUtils.hasText(gradeCode) ? gradeCode.trim() : DEFAULT_GRADE_CODE, userId);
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

    @Override
    public GradeActivityVO getActiveActivity(String businessCode) {
        return getActiveActivity(businessCode, null);
    }

    @Override
    public GradeActivityVO getActiveActivity(String businessCode, String gradeCode) {
        return MapstructUtils.convert(getActiveActivityEntity(businessCode, gradeCode), GradeActivityVO.class);
    }

    /**
     * 查询启用中且在有效期内的等级活动实体。
     *
     * @param businessCode 业务编码，不能为空
     * @param gradeCode    等级组件编码，为空时按业务编码取第一个启用活动
     * @return 等级活动实体，不存在时抛出异常
     */
    private GradeActivity getActiveActivityEntity(String businessCode, String gradeCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        GradeActivity activity = StringUtils.hasText(gradeCode)
                ? gradeActivityMapper.selectActiveByBusinessCodeAndGradeCode(businessCode, gradeCode.trim())
                : gradeActivityMapper.selectActiveByBusinessCode(businessCode);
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

    @Override
    public List<GradeLevelVO> getGradeLevels(String businessCode) {
        return getGradeLevels(businessCode, null);
    }

    @Override
    public List<GradeLevelVO> getGradeLevels(String businessCode, String gradeCode) {
        GradeActivity activity = getActiveActivityEntity(businessCode, gradeCode);
        return MapstructUtils.convert(requireLevels(activity.getBusinessCode(), activity.getGradeCode()),
                GradeLevelVO.class);
    }

    @Override
    public boolean isMaxGrade(String businessCode, String userId) {
        return isMaxGrade(businessCode, null, userId);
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
    public GradeResultVO queryGrade(String businessCode, String userId) {
        return queryGrade(businessCode, null, userId);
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
    public GradeResultVO submitScore(String businessCode, String userId, long score, boolean upgradeUnlimited) {
        return submitScore(businessCode, null, userId, score, upgradeUnlimited);
    }

    @Override
    public GradeResultVO submitScore(String businessCode, String gradeCode, String userId,
                                     long score, boolean upgradeUnlimited) {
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
            return inTransaction(() -> doSubmitScore(resolvedBusinessCode, resolvedGradeCode,
                    userId, score, upgradeUnlimited, activity));
        } finally {
            lockService.unlock(lockKey);
        }
    }

    /**
     * 锁内执行经验累加与升级判定，尽量复用内存中的用户等级状态减少查询次数。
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

        int affected = gradeUserMapper.upgradeLevel(user.getBusinessCode(), user.getGradeCode(), user.getUserId(),
                user.getId(), targetLevel, now);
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

    @Override
    public GradeResultVO resetGrade(String businessCode, String userId) {
        return resetGrade(businessCode, null, userId);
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
            return inTransaction(() -> doResetGrade(resolvedBusinessCode, resolvedGradeCode, userId, activity));
        } finally {
            lockService.unlock(lockKey);
        }
    }

    /**
     * 锁内执行等级重置，使用原子 SQL 只更新允许变更的列。
     */
    private GradeResultVO doResetGrade(String businessCode, String gradeCode, String userId, GradeActivity activity) {
        List<GradeLevel> levels = requireLevels(businessCode, gradeCode);
        GradeUser user = gradeUserMapper.selectByBusinessAndUser(businessCode, gradeCode, userId);
        LocalDateTime now = LocalDateTime.now();
        if (!Objects.nonNull(user)) {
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

    @Override
    public GradeActivityVO updateActivity(GradeActivityBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotNull(bo.getId(), BizErrors.E23000005);
        Condition.checkNotBlank(bo.getActivityName(), BizErrors.E23000003.errorCode(), "活动名称不能为空");
        validateActivityStatus(bo.getStatus());
        validateTimeRange(bo.getStartTime(), bo.getEndTime());
        GradeActivity exist = getActivityEntityById(bo.getId());
        checkBusinessCode(exist.getBusinessCode(), bo.getBusinessCode());

        // 显式写入起止时间（含两端或单端 null），避免 updateById 忽略 null 导致清空失效
        gradeActivityMapper.updateActivity(exist.getBusinessCode(), exist.getGradeCode(), exist.getId(),
                bo.getActivityName().trim(), bo.getStartTime(), bo.getEndTime(),
                Objects.nonNull(bo.getStatus()) ? bo.getStatus() : exist.getStatus(),
                LocalDateTime.now());
        return MapstructUtils.convert(getActivityEntityById(bo.getId()), GradeActivityVO.class);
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

    @Override
    public GradeLevelVO updateLevel(GradeLevelBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotNull(bo.getId(), BizErrors.E23000005);
        validateLevel(false, null, bo.getLevelName(), bo.getRequiredScore());
        GradeLevel exist = getLevelEntityById(bo.getId());
        checkBusinessCode(exist.getBusinessCode(), bo.getBusinessCode());
        validateRequiredScore(exist.getBusinessCode(), exist.getGradeCode(),
                exist.getLevelId(), bo.getRequiredScore(), exist.getId());

        gradeLevelMapper.updateLevel(exist.getBusinessCode(), exist.getGradeCode(), exist.getLevelId(), exist.getId(),
                normalizeCode(bo.getLevelCode()), bo.getLevelName().trim(), bo.getRequiredScore(),
                normalizeCode(bo.getAwardRuleCode()), LocalDateTime.now());
        return MapstructUtils.convert(getLevelEntityById(exist.getId()), GradeLevelVO.class);
    }

    @Override
    public void deleteLevel(String businessCode, Long levelId) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        GradeLevel exist = getLevelEntityById(levelId);
        checkBusinessCode(exist.getBusinessCode(), businessCode);
        gradeLevelMapper.deleteLevel(exist.getBusinessCode(), exist.getGradeCode(), exist.getLevelId(), exist.getId());
    }

    /**
     * 校验入参业务编码与实体归属一致，避免跨业务误改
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
