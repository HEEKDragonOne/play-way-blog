package com.tothefor.grade.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.tothefor.award.api.AwardApi;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.service.LockService;
import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeLevelBO;
import com.tothefor.grade.entity.GradeActivity;
import com.tothefor.grade.entity.GradeLevel;
import com.tothefor.grade.mapper.GradeActivityMapper;
import com.tothefor.grade.mapper.GradeLevelMapper;
import com.tothefor.grade.mapper.GradeUserMapper;
import com.tothefor.grade.service.impl.GradeServiceImpl;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 等级组件管理配置单元测试 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GradeManageServiceTest {

    private static final String BIZ = "tothefor";
    private static final String GRADE = "L00000001";

    @BeforeAll
    static void initLambdaCache() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                GradeActivity.class);
    }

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

    @BeforeEach
    void setUp() {
        gradeService = new GradeServiceImpl(gradeActivityMapper, gradeLevelMapper, gradeUserMapper,
                lockService, awardApi);
    }

    private GradeActivity activity(Long id, String gradeCode) {
        GradeActivity entity = new GradeActivity();
        entity.setId(id);
        entity.setBusinessCode(BIZ);
        entity.setGradeCode(gradeCode);
        entity.setActivityName("会员等级");
        entity.setStatus(1);
        entity.setStartTime(LocalDateTime.of(2026, 1, 1, 0, 0));
        entity.setEndTime(LocalDateTime.of(2026, 12, 31, 23, 59, 59));
        return entity;
    }

    private GradeLevel level(Long id, int levelId, String name, long requiredScore, String ruleCode) {
        GradeLevel entity = new GradeLevel();
        entity.setId(id);
        entity.setBusinessCode(BIZ);
        entity.setGradeCode(GRADE);
        entity.setLevelId(levelId);
        entity.setLevelCode("L" + levelId);
        entity.setLevelName(name);
        entity.setRequiredScore(requiredScore);
        entity.setAwardPoolCode(ruleCode);
        return entity;
    }

    @Nested
    @DisplayName("等级活动管理")
    class ActivityManageTests {

        @Test
        @DisplayName("createActivity - 自动生成 L 前缀组件编码并默认启用")
        void createGeneratesGradeCode() {
            GradeActivityBO bo = new GradeActivityBO();
            bo.setBusinessCode(BIZ);
            bo.setActivityName("会员等级");
            when(gradeActivityMapper.selectByBusinessCodeAndGradeCode(eq(BIZ), anyString())).thenReturn(null);
            when(gradeActivityMapper.insert(any(GradeActivity.class))).thenReturn(1);

            int created = gradeService.createActivity(bo);

            ArgumentCaptor<GradeActivity> captor = ArgumentCaptor.forClass(GradeActivity.class);
            verify(gradeActivityMapper).insert(captor.capture());
            assertTrue(captor.getValue().getGradeCode().matches("L[0-9A-F]{8}"));
            assertEquals(1, captor.getValue().getStatus());
            assertEquals(1, created);
        }

        @Test
        @DisplayName("createActivity - 起止时间倒置时拒绝")
        void createRejectsInvalidTime() {
            GradeActivityBO bo = new GradeActivityBO();
            bo.setBusinessCode(BIZ);
            bo.setActivityName("会员等级");
            bo.setStartTime(LocalDateTime.of(2026, 6, 1, 0, 0));
            bo.setEndTime(LocalDateTime.of(2026, 1, 1, 0, 0));

            assertThrows(BizRuntimeException.class, () -> gradeService.createActivity(bo));
            verify(gradeActivityMapper, never()).insert(any(GradeActivity.class));
        }

        @Test
        @DisplayName("updateActivity - 清空时间窗时按业务与组件编码显式写入 null 且不覆盖编码")
        void updateClearsTime() {
            GradeActivity exist = activity(7L, GRADE);
            when(gradeActivityMapper.selectById(7L)).thenReturn(exist);
            when(gradeActivityMapper.updateActivity(anyString(), anyString(), anyLong(),
                    anyString(), nullable(String.class), nullable(LocalDateTime.class), nullable(LocalDateTime.class),
                    anyInt(), any())).thenReturn(1);

            GradeActivityBO forged = new GradeActivityBO();
            forged.setId(7L);
            forged.setBusinessCode("hacked");
            forged.setGradeCode("HACKED");
            forged.setActivityName("会员等级 V2");
            forged.setStatus(0);
            assertThrows(BizRuntimeException.class, () -> gradeService.updateActivity(forged));
            verify(gradeActivityMapper, never()).updateActivity(anyString(), anyString(), anyLong(),
                    anyString(), any(), any(), any(), anyInt(), any());

            GradeActivityBO bo = new GradeActivityBO();
            bo.setId(7L);
            bo.setActivityName("会员等级 V2");
            bo.setDescription("# 会员等级介绍");
            bo.setStatus(0);

            int updated = gradeService.updateActivity(bo);

            verify(gradeActivityMapper).updateActivity(eq(BIZ), eq(GRADE), eq(7L),
                    eq("会员等级 V2"), eq("# 会员等级介绍"), isNull(), isNull(), eq(0), any());
            bo.setDescription(null);
            gradeService.updateActivity(bo);
            verify(gradeActivityMapper).updateActivity(eq(BIZ), eq(GRADE), eq(7L),
                    eq("会员等级 V2"), isNull(), isNull(), isNull(), eq(0), any());
            assertEquals(1, updated);
            assertEquals(BIZ, exist.getBusinessCode());
            assertEquals(GRADE, exist.getGradeCode());
        }

        @Test
        @DisplayName("updateStatus - 仅按 id 更新状态与更新时间")
        void changeStatus() {
            when(gradeActivityMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);

            assertEquals(1, gradeService.updateStatus(7L, 0));

            @SuppressWarnings("unchecked")
            ArgumentCaptor<LambdaUpdateWrapper<GradeActivity>> captor =
                    ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
            verify(gradeActivityMapper).update(isNull(), captor.capture());
            String sqlSegment = captor.getValue().getSqlSet() + " " + captor.getValue().getSqlSegment();
            assertTrue(sqlSegment.contains("status"));
            assertTrue(sqlSegment.contains("update_time"));
            assertFalse(sqlSegment.contains("activity_name"));
            assertFalse(sqlSegment.contains("business_code"));
            verify(gradeActivityMapper, never()).selectById(any());
            verify(gradeActivityMapper, never()).updateById(any(GradeActivity.class));
        }

        @Test
        @DisplayName("updateStatus - 拒绝非法状态与空主键")
        void updateStatusInvalid() {
            assertThrows(BizRuntimeException.class, () -> gradeService.updateStatus(7L, 9));
            assertThrows(BizRuntimeException.class, () -> gradeService.updateStatus(null, 0));
            verify(gradeActivityMapper, never()).update(any(), any());
        }

        @Test
        @DisplayName("deleteActivity - 按业务与组件编码级联删除等级项与用户等级")
        void deleteCascades() {
            when(gradeActivityMapper.selectById(7L)).thenReturn(activity(7L, GRADE));
            when(gradeActivityMapper.deleteActivity(anyString(), anyString(), anyLong())).thenReturn(1);

            assertTrue(gradeService.deleteActivity(BIZ, 7L));
            verify(gradeLevelMapper).deleteByGradeCode(BIZ, GRADE);
            verify(gradeUserMapper).deleteByGradeCode(BIZ, GRADE);
            verify(gradeActivityMapper).deleteActivity(BIZ, GRADE, 7L);
        }
    }

    @Nested
    @DisplayName("等级项管理")
    class LevelManageTests {

        @Test
        @DisplayName("addLevel - 校验组件存在、等级 ID 唯一与经验递增，并保存奖励规则编码")
        void addLevel() {
            when(gradeActivityMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE)).thenReturn(activity(7L, GRADE));
            when(gradeLevelMapper.selectByLevelId(BIZ, GRADE, 2)).thenReturn(null);
            when(gradeLevelMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE))
                    .thenReturn(Arrays.asList(level(1L, 1, "青铜", 0L, null), level(2L, 3, "黄金", 500L, null)));
            when(gradeLevelMapper.insert(any(GradeLevel.class))).thenReturn(1);

            GradeLevelBO bo = new GradeLevelBO();
            bo.setBusinessCode(BIZ);
            bo.setGradeCode(GRADE);
            bo.setLevelId(2);
            bo.setLevelCode("L2");
            bo.setLevelName("白银");
            bo.setRequiredScore(100L);
            bo.setAwardPoolCode(" R00000002 ");

            int created = gradeService.addLevel(bo);

            ArgumentCaptor<GradeLevel> captor = ArgumentCaptor.forClass(GradeLevel.class);
            verify(gradeLevelMapper).insert(captor.capture());
            assertEquals("R00000002", captor.getValue().getAwardPoolCode());
            assertEquals(2, captor.getValue().getLevelId());
            assertEquals(1, created);
        }

        @Test
        @DisplayName("addLevel - 经验值不满足递增关系时拒绝")
        void addRejectsNonIncreasingScore() {
            when(gradeActivityMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE)).thenReturn(activity(7L, GRADE));
            when(gradeLevelMapper.selectByLevelId(BIZ, GRADE, 2)).thenReturn(null);
            when(gradeLevelMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE))
                    .thenReturn(Arrays.asList(level(1L, 1, "青铜", 0L, null), level(2L, 3, "黄金", 500L, null)));

            GradeLevelBO bo = new GradeLevelBO();
            bo.setBusinessCode(BIZ);
            bo.setGradeCode(GRADE);
            bo.setLevelId(2);
            bo.setLevelName("白银");
            bo.setRequiredScore(600L);

            assertThrows(BizRuntimeException.class, () -> gradeService.addLevel(bo));
            verify(gradeLevelMapper, never()).insert(any(GradeLevel.class));
        }

        @Test
        @DisplayName("listLevels - 按组件编码查询等级项")
        void listLevels() {
            List<GradeLevel> levels = Arrays.asList(level(1L, 1, "青铜", 0L, null));
            when(gradeLevelMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE)).thenReturn(levels);

            List<GradeLevelVO> result = gradeService.listLevels(BIZ, GRADE);

            assertEquals(1, result.size());
            assertEquals("青铜", result.get(0).getLevelName());
            verify(gradeLevelMapper).selectByBusinessCodeAndGradeCode(BIZ, GRADE);
        }

        @Test
        @DisplayName("updateLevel - 可清空升级奖励奖池并保持等级 ID 不变")
        void updateLevelClearsAwardPool() {
            GradeLevel exist = level(5L, 2, "白银", 100L, "P00000002");
            when(gradeLevelMapper.selectById(5L)).thenReturn(exist);
            when(gradeLevelMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE))
                    .thenReturn(Arrays.asList(level(1L, 1, "青铜", 0L, null), exist, level(6L, 3, "黄金", 500L, null)));
            when(gradeLevelMapper.updateLevel(anyString(), anyString(), anyInt(), anyLong(),
                    nullable(String.class), anyString(), anyLong(), nullable(String.class), any())).thenReturn(1);

            GradeLevelBO bo = new GradeLevelBO();
            bo.setId(5L);
            bo.setLevelId(99);
            bo.setLevelCode("L2");
            bo.setLevelName("白银会员");
            bo.setRequiredScore(120L);
            bo.setAwardPoolCode("");

            assertEquals(1, gradeService.updateLevel(bo));
            verify(gradeLevelMapper).updateLevel(eq(BIZ), eq(GRADE), eq(2), eq(5L),
                    eq("L2"), eq("白银会员"), eq(120L), isNull(), any());
        }

        @Test
        @DisplayName("deleteLevel - 按业务与组件编码删除存在的等级项")
        void deleteLevel() {
            when(gradeLevelMapper.selectById(5L)).thenReturn(level(5L, 2, "白银", 100L, null));
            gradeService.deleteLevel(BIZ, 5L);
            verify(gradeLevelMapper).deleteLevel(BIZ, GRADE, 2, 5L);
        }
    }
}
