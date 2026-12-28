package com.tothefor.grade.service;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.service.LockService;
import com.tothefor.grade.entity.GradeActivity;
import com.tothefor.grade.entity.GradeLevel;
import com.tothefor.grade.entity.GradeUser;
import com.tothefor.grade.mapper.GradeActivityMapper;
import com.tothefor.grade.mapper.GradeLevelMapper;
import com.tothefor.grade.mapper.GradeUserMapper;
import com.tothefor.grade.service.impl.GradeServiceImpl;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;
import com.tothefor.grade.vo.GradeResultVO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 等级模块单元测试 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GradeServiceTest {

    private static final String BIZ = "biz-grade-001";
    private static final String GRADE = "L00000001";
    private static final String USER = "user-001";

    @Mock
    private GradeActivityMapper gradeActivityMapper;

    @Mock
    private GradeLevelMapper gradeLevelMapper;

    @Mock
    private GradeUserMapper gradeUserMapper;

    @Mock
    private LockService lockService;

    @Mock
    private AwardApi awardApi;

    private GradeServiceImpl gradeService;

    private List<GradeLevel> threeLevels() {
        return Arrays.asList(
                level(1, "L1", "青铜", 0L, null),
                level(2, "L2", "白银", 100L, "A00000002"),
                level(3, "L3", "黄金", 500L, "A00000003")
        );
    }

    private GradeLevel level(int id, String code, String name, long required, String poolCode) {
        GradeLevel level = new GradeLevel();
        level.setBusinessCode(BIZ);
        level.setLevelId(id);
        level.setLevelCode(code);
        level.setLevelName(name);
        level.setRequiredScore(required);
        level.setAwardPoolCode(poolCode);
        return level;
    }

    private GradeUser user(int level, long total) {
        GradeUser user = new GradeUser();
        user.setId(99L);
        user.setBusinessCode(BIZ);
        user.setGradeCode(GRADE);
        user.setUserId(USER);
        user.setCurrentLevelId(level);
        user.setTotalScore(total);
        return user;
    }

    private GradeUser userWithId(long id, int level, long total) {
        GradeUser u = user(level, total);
        u.setId(id);
        return u;
    }

    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 1, 0, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 12, 31, 23, 59, 59);

    private GradeActivity activeActivity() {
        GradeActivity activity = new GradeActivity();
        activity.setId(7L);
        activity.setBusinessCode(BIZ);
        activity.setGradeCode(GRADE);
        activity.setActivityName("等级活动");
        activity.setStartTime(START);
        activity.setEndTime(END);
        activity.setStatus(1);
        return activity;
    }

    @BeforeEach
    void stubActiveActivity() {
        gradeService = new GradeServiceImpl(gradeActivityMapper, gradeLevelMapper, gradeUserMapper,
                lockService, awardApi);
        lenient().when(gradeActivityMapper.selectActiveByBusinessCodeAndGradeCode(anyString(), anyString()))
                .thenReturn(activeActivity());
    }

    private void lockAcquired() {
        lenient().when(lockService.tryLock(anyString(), eq(3L), eq(30L), any(TimeUnit.class)))
                .thenReturn(true);
    }

    private void stubLevels() {
        lenient().when(gradeLevelMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE)).thenReturn(threeLevels());
    }

    @Nested
    @DisplayName("活动校验")
    class ActivityTests {

        @Test
        @DisplayName("getActiveActivity - 返回启用中且在有效期内的活动")
        void testGetActiveActivity() {
            GradeActivityVO activity = gradeService.getActiveActivity(BIZ, GRADE);
            assertNotNull(activity);
            assertEquals(BIZ, activity.getBusinessCode());
            assertEquals(START, activity.getStartTime());
            assertEquals(END, activity.getEndTime());
        }

        @Test
        @DisplayName("getActiveActivity - gradeCode 为空 → 抛异常")
        void testGradeCodeBlank() {
            assertThrows(BizRuntimeException.class, () -> gradeService.getActiveActivity(BIZ, ""));
            assertThrows(BizRuntimeException.class, () -> gradeService.getActiveActivity(BIZ, null));
        }

        @Test
        @DisplayName("活动不存在/未启用/过期 → 各入口均拒绝")
        void testNoActiveActivity() {
            when(gradeActivityMapper.selectActiveByBusinessCodeAndGradeCode(BIZ, GRADE)).thenReturn(null);

            assertThrows(BizRuntimeException.class, () -> gradeService.getGradeLevels(BIZ, GRADE));
            assertThrows(BizRuntimeException.class, () -> gradeService.queryGrade(BIZ, GRADE, USER));
            assertThrows(BizRuntimeException.class, () -> gradeService.submitScore(BIZ, GRADE, USER, 10, false));
            assertThrows(BizRuntimeException.class, () -> gradeService.resetGrade(BIZ, GRADE, USER));

            verify(gradeActivityMapper, atLeastOnce()).selectActiveByBusinessCodeAndGradeCode(BIZ, GRADE);
            verify(gradeUserMapper, never()).insert(any(GradeUser.class));
        }

        @Test
        @DisplayName("queryGrade - 结果带活动起止时间")
        void testGradeResultTime() {
            stubLevels();
            when(gradeUserMapper.selectByBusinessAndUser(BIZ, GRADE, USER)).thenReturn(null);

            GradeResultVO result = gradeService.queryGrade(BIZ, GRADE, USER);

            assertEquals(START, result.getStartTime());
            assertEquals(END, result.getEndTime());
        }
    }

    @Nested
    @DisplayName("配置查询")
    class ConfigTests {

        @Test
        @DisplayName("getGradeLevels - businessCode 为空 → 抛异常")
        void testParamEmpty() {
            assertThrows(BizRuntimeException.class, () -> gradeService.getGradeLevels("", GRADE));
        }

        @Test
        @DisplayName("getGradeLevels - 按 businessCode 直接查询并返回 awardPoolCode")
        void testGetLevelsByBusiness() {
            when(gradeLevelMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE)).thenReturn(threeLevels());
            List<GradeLevelVO> levels = gradeService.getGradeLevels(BIZ, GRADE);
            assertEquals(3, levels.size());
            assertEquals("A00000002", levels.get(1).getAwardPoolCode());
            assertNull(levels.get(0).getAwardPoolCode());
            verify(gradeLevelMapper).selectByBusinessCodeAndGradeCode(BIZ, GRADE);
        }

        @Test
        @DisplayName("getGradeLevels - 等级项为空 → 抛异常")
        void testNoLevels() {
            when(gradeLevelMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE)).thenReturn(new ArrayList<>());
            assertThrows(BizRuntimeException.class, () -> gradeService.getGradeLevels(BIZ, GRADE));
        }

        @Test
        @DisplayName("queryGrade - 用户未初始化 → 返回默认 1 级")
        void testQueryGradeDefault() {
            when(gradeLevelMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE)).thenReturn(threeLevels());
            when(gradeUserMapper.selectByBusinessAndUser(BIZ, GRADE, USER)).thenReturn(null);

            GradeResultVO result = gradeService.queryGrade(BIZ, GRADE, USER);

            assertEquals(1, result.getCurrentGradeId());
            assertEquals(0L, result.getTotalScore());
            assertFalse(result.isUpgraded());
            assertEquals(100L, result.getNextNeedScore());
        }

        @Test
        @DisplayName("queryGrades - 批量查询含未初始化用户，且空列表不查库")
        void testQueryGrades() {
            assertTrue(gradeService.queryGrades(BIZ, GRADE, List.of()).isEmpty());
            verify(gradeUserMapper, never()).selectByBusinessAndUserIds(anyString(), anyString(), anyList());

            when(gradeLevelMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE)).thenReturn(threeLevels());
            GradeUser existing = user(2, 180L);
            existing.setUserId("u2");
            when(gradeUserMapper.selectByBusinessAndUserIds(BIZ, GRADE, List.of(USER, "u2")))
                    .thenReturn(List.of(existing));

            Map<String, GradeResultVO> results = gradeService.queryGrades(BIZ, GRADE, List.of(USER, "u2"));
            assertEquals(2, results.size());
            assertEquals(1, results.get(USER).getCurrentGradeId());
            assertEquals(0L, results.get(USER).getTotalScore());
            assertEquals(2, results.get("u2").getCurrentGradeId());
            assertEquals("白银", results.get("u2").getCurrentGradeName());
            assertEquals(320L, results.get("u2").getNextNeedScore());
        }
    }

    @Nested
    @DisplayName("提交经验值与升级")
    class SubmitScoreTests {

        @Test
        @DisplayName("参数校验")
        void testParamCheck() {
            assertThrows(BizRuntimeException.class, () -> gradeService.submitScore("", GRADE, USER, 10, true));
            assertThrows(BizRuntimeException.class, () -> gradeService.submitScore(BIZ, GRADE, USER, 0, true));
            assertThrows(BizRuntimeException.class, () -> gradeService.submitScore(BIZ, GRADE, "", 10, true));
            assertThrows(BizRuntimeException.class, () -> gradeService.submitScore(BIZ, GRADE, USER, -1, true));
        }

        @Test
        @DisplayName("锁获取失败 → 抛异常，不写库")
        void testLockFailed() {
            when(lockService.tryLock(anyString(), eq(3L), eq(30L), any(TimeUnit.class)))
                    .thenReturn(false);
            assertThrows(BizRuntimeException.class, () -> gradeService.submitScore(BIZ, GRADE, USER, 10, true));
            verify(gradeUserMapper, never()).insert(any(GradeUser.class));
            verify(gradeUserMapper, never()).increaseScore(anyString(), anyString(), anyString(), anyLong(), anyLong(), any());
        }

        @Test
        @DisplayName("首次提交 → 初始化用户等级记录，不触发升级")
        void testFirstInitNoUpgrade() {
            lockAcquired();
            stubLevels();

            GradeUser newlyInserted = userWithId(1L, 1, 50L);
            when(gradeUserMapper.selectByBusinessAndUser(BIZ, GRADE, USER))
                    .thenReturn(null)
                    .thenReturn(newlyInserted);
            doAnswer(invocation -> {
                GradeUser u = invocation.getArgument(0);
                u.setId(1L);
                return 1;
            }).when(gradeUserMapper).insert(any(GradeUser.class));

            GradeResultVO result = gradeService.submitScore(BIZ, GRADE, USER, 50, false);

            assertEquals(1, result.getCurrentGradeId());
            assertEquals(50L, result.getTotalScore());
            assertFalse(result.isUpgraded());
            assertNotNull(result.getNextGrade());
            assertEquals(50L, result.getNextNeedScore());
            verify(gradeUserMapper, times(1)).insert(any(GradeUser.class));
            verify(gradeUserMapper, never()).upgradeLevel(anyString(), anyString(), anyString(), anyLong(), anyInt(), any());
            verify(lockService).unlock(anyString());
        }

        @Test
        @DisplayName("单次升级 - upgradeUnlimited=false 只升一级")
        void testSingleUpgrade() {
            lockAcquired();
            stubLevels();

            GradeUser before = userWithId(99L, 1, 50L);
            when(gradeUserMapper.selectByBusinessAndUser(BIZ, GRADE, USER)).thenReturn(before);
            when(gradeUserMapper.increaseScore(eq(BIZ), eq(GRADE), eq(USER), eq(99L), eq(100L), any())).thenReturn(1);
            when(gradeUserMapper.upgradeLevel(eq(BIZ), eq(GRADE), eq(USER), eq(99L), eq(2), any())).thenReturn(1);
            AwardRecordVO award = new AwardRecordVO();
            award.setPrizeName("10积分");
            award.setPrizeValue(10L);
            when(awardApi.sendByPool(BIZ, "A00000002", USER, GRADE)).thenReturn(award);

            GradeResultVO result = gradeService.submitScore(BIZ, GRADE, USER, 100, false);

            assertTrue(result.isUpgraded());
            assertEquals(2, result.getCurrentGradeId());
            assertEquals(150L, result.getTotalScore());
            assertEquals(award, result.getUpgradeAward());
            verify(gradeUserMapper, times(1)).selectByBusinessAndUser(BIZ, GRADE, USER);
            verify(awardApi).sendByPool(BIZ, "A00000002", USER, GRADE);
        }

        @Test
        @DisplayName("升级目标等级未配置发奖规则 - 不触发定向发奖")
        void testUpgradeWithoutRuleDoesNotSendAward() {
            lockAcquired();
            List<GradeLevel> levels = threeLevels();
            levels.forEach(lv -> lv.setAwardPoolCode(null));
            when(gradeLevelMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE)).thenReturn(levels);

            when(gradeUserMapper.selectByBusinessAndUser(BIZ, GRADE, USER)).thenReturn(userWithId(99L, 1, 50L));
            when(gradeUserMapper.increaseScore(eq(BIZ), eq(GRADE), eq(USER), eq(99L), eq(100L), any())).thenReturn(1);
            when(gradeUserMapper.upgradeLevel(eq(BIZ), eq(GRADE), eq(USER), eq(99L), eq(2), any())).thenReturn(1);

            GradeResultVO result = gradeService.submitScore(BIZ, GRADE, USER, 100, false);
            assertTrue(result.isUpgraded());
            assertNull(result.getUpgradeAward());
            verify(awardApi, never()).sendByPool(anyString(), anyString(), anyString(), anyString());
        }

        @Test
        @DisplayName("升级发奖失败 - 降级不影响升级结果")
        void testUpgradeAwardFailureDoesNotBlockUpgrade() {
            lockAcquired();
            stubLevels();
            when(gradeUserMapper.selectByBusinessAndUser(BIZ, GRADE, USER)).thenReturn(userWithId(99L, 1, 50L));
            when(gradeUserMapper.increaseScore(eq(BIZ), eq(GRADE), eq(USER), eq(99L), eq(100L), any())).thenReturn(1);
            when(gradeUserMapper.upgradeLevel(eq(BIZ), eq(GRADE), eq(USER), eq(99L), eq(2), any())).thenReturn(1);
            doThrow(new RuntimeException("库存不足")).when(awardApi).sendByPool(BIZ, "A00000002", USER, GRADE);

            GradeResultVO result = gradeService.submitScore(BIZ, GRADE, USER, 100, false);

            assertTrue(result.isUpgraded());
            assertEquals(2, result.getCurrentGradeId());
            assertNull(result.getUpgradeAward());
            verify(lockService).unlock(anyString());
        }

        @Test
        @DisplayName("跨多级升级 - upgradeUnlimited=true 一次升到最高")
        void testUpgradeAll() {
            lockAcquired();
            stubLevels();

            GradeUser before = userWithId(99L, 1, 50L);
            when(gradeUserMapper.selectByBusinessAndUser(BIZ, GRADE, USER)).thenReturn(before);
            when(gradeUserMapper.increaseScore(eq(BIZ), eq(GRADE), eq(USER), eq(99L), eq(1950L), any())).thenReturn(1);
            when(gradeUserMapper.upgradeLevel(eq(BIZ), eq(GRADE), eq(USER), eq(99L), eq(3), any())).thenReturn(1);

            GradeResultVO result = gradeService.submitScore(BIZ, GRADE, USER, 1950, true);

            assertTrue(result.isUpgraded());
            assertEquals(3, result.getCurrentGradeId());
            assertTrue(result.isAtMaxGrade());
        }

        @Test
        @DisplayName("已最高等级 - 不再重复升级")
        void testAlreadyMaxLevel() {
            lockAcquired();
            stubLevels();

            GradeUser u = userWithId(99L, 3, 10000L);
            GradeUser u2 = userWithId(99L, 3, 10100L);
            when(gradeUserMapper.selectByBusinessAndUser(BIZ, GRADE, USER))
                    .thenReturn(u).thenReturn(u2);
            when(gradeUserMapper.increaseScore(eq(BIZ), eq(GRADE), eq(USER), eq(99L), eq(100L), any())).thenReturn(1);

            GradeResultVO result = gradeService.submitScore(BIZ, GRADE, USER, 100, false);

            assertEquals(3, result.getCurrentGradeId());
            assertEquals(10100L, result.getTotalScore());
            assertFalse(result.isUpgraded());
            verify(gradeUserMapper, never()).upgradeLevel(anyString(), anyString(), anyString(), anyLong(), anyInt(), any());
        }

        @Test
        @DisplayName("并发升级失败 - 不返回升级成功")
        void testUpgradeRaceReturnsNotUpgraded() {
            lockAcquired();
            stubLevels();
            when(gradeUserMapper.selectByBusinessAndUser(BIZ, GRADE, USER))
                    .thenReturn(userWithId(99L, 1, 50L));
            when(gradeUserMapper.selectById(99L)).thenReturn(userWithId(99L, 2, 150L));
            when(gradeUserMapper.increaseScore(eq(BIZ), eq(GRADE), eq(USER), eq(99L), eq(100L), any())).thenReturn(1);
            when(gradeUserMapper.upgradeLevel(eq(BIZ), eq(GRADE), eq(USER), eq(99L), eq(2), any())).thenReturn(0);

            GradeResultVO result = gradeService.submitScore(BIZ, GRADE, USER, 100, false);

            assertFalse(result.isUpgraded());
            assertEquals(2, result.getCurrentGradeId());
            verify(lockService).unlock(anyString());
        }

        @Test
        @DisplayName("等级配置为空 - queryGrade/resetGrade 统一抛业务异常，不越界")
        void testEmptyLevelsRejected() {
            stubLevels();
            when(gradeLevelMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE)).thenReturn(new ArrayList<>());

            BizRuntimeException ex = assertThrows(BizRuntimeException.class, () -> gradeService.queryGrade(BIZ, GRADE, USER));
            assertTrue(ex.getMessage().contains("未配置等级项"));
            assertThrows(BizRuntimeException.class, () -> gradeService.resetGrade(BIZ, GRADE, USER));
        }

        @Test
        @DisplayName("等级 ID 不连续 - 下一等级取大于当前等级的最小等级")
        void testNonContiguousLevels() {
            when(gradeLevelMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE)).thenReturn(Arrays.asList(
                    level(1, "L1", "青铜", 0L, null),
                    level(3, "L3", "白银", 100L, "A00000003"),
                    level(5, "L5", "黄金", 500L, "A00000005")
            ));
            when(gradeUserMapper.selectByBusinessAndUser(BIZ, GRADE, USER)).thenReturn(userWithId(99L, 3, 100L));

            GradeResultVO result = gradeService.queryGrade(BIZ, GRADE, USER);

            assertEquals(3, result.getCurrentGradeId());
            assertEquals(5, result.getNextGradeId());
            assertEquals(5, result.getMaxGradeId());
            assertEquals(400L, result.getNextNeedScore());
        }

        @Test
        @DisplayName("isMaxGrade - 使用 selectMaxLevel 查询最高等级")
        void testIsMaxGradeUsesSelectMaxLevel() {
            GradeLevel max = level(5, "L5", "黄金", 500L, null);
            when(gradeLevelMapper.selectMaxLevelByGradeCode(BIZ, GRADE)).thenReturn(max);
            when(gradeUserMapper.selectByBusinessAndUser(BIZ, GRADE, USER)).thenReturn(userWithId(99L, 5, 600L));

            assertTrue(gradeService.isMaxGrade(BIZ, GRADE, USER));
            verify(gradeLevelMapper, never()).selectByBusinessCodeAndGradeCode(BIZ, GRADE);
        }
    }

    @Nested
    @DisplayName("重置等级")
    class ResetTests {

        @Test
        @DisplayName("重置到 1 级，经验清零")
        void testResetExisting() {
            lockAcquired();
            stubLevels();
            GradeUser u = userWithId(99L, 3, 5000L);
            when(gradeUserMapper.selectByBusinessAndUser(BIZ, GRADE, USER)).thenReturn(u);
            when(gradeUserMapper.resetLevel(eq(BIZ), eq(GRADE), eq(USER), eq(99L), any())).thenReturn(1);

            GradeResultVO result = gradeService.resetGrade(BIZ, GRADE, USER);

            assertEquals(1, result.getCurrentGradeId());
            assertEquals(0L, result.getTotalScore());
            verify(gradeUserMapper).resetLevel(eq(BIZ), eq(GRADE), eq(USER), eq(99L), any());
            verify(gradeUserMapper, never()).updateById(any(GradeUser.class));
            verify(lockService).unlock(anyString());
        }

        @Test
        @DisplayName("用户不存在 - 直接初始化 1 级")
        void testResetInit() {
            lockAcquired();
            stubLevels();
            when(gradeUserMapper.selectByBusinessAndUser(BIZ, GRADE, USER)).thenReturn(null);
            when(gradeUserMapper.insert(any(GradeUser.class))).thenReturn(1);

            GradeResultVO result = gradeService.resetGrade(BIZ, GRADE, USER);

            assertEquals(1, result.getCurrentGradeId());
            assertEquals(0L, result.getTotalScore());
        }
    }
}
