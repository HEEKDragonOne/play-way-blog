package com.tothefor.grade.service;

import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.service.LockService;
import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeActivityStatusBO;
import com.tothefor.grade.bo.GradeLevelBO;
import com.tothefor.grade.entity.GradeActivity;
import com.tothefor.grade.entity.GradeLevel;
import com.tothefor.grade.mapper.GradeActivityMapper;
import com.tothefor.grade.mapper.GradeLevelMapper;
import com.tothefor.grade.mapper.GradeUserMapper;
import com.tothefor.grade.service.impl.GradeServiceImpl;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;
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
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 等级组件管理配置单元测试，覆盖活动与等级项的创建、更新、启停、删除与校验。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GradeManageServiceTest {

    private static final String BIZ = "tothefor";
    private static final String GRADE = "L00000001";

    @Mock
    private GradeActivityMapper gradeActivityMapper;
    @Mock
    private GradeLevelMapper gradeLevelMapper;
    @Mock
    private GradeUserMapper gradeUserMapper;
    @Mock
    private LockService lockService;

    @SuppressWarnings("unchecked")
    private final ObjectProvider<TransactionTemplate> transactionTemplateProvider = mock(ObjectProvider.class);

    private GradeServiceImpl gradeService;

    @BeforeEach
    void setUp() {
        gradeService = new GradeServiceImpl(gradeActivityMapper, gradeLevelMapper, gradeUserMapper,
                lockService, transactionTemplateProvider);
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
        entity.setAwardRuleCode(ruleCode);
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

            GradeActivityVO created = gradeService.createActivity(bo);

            ArgumentCaptor<GradeActivity> captor = ArgumentCaptor.forClass(GradeActivity.class);
            verify(gradeActivityMapper).insert(captor.capture());
            assertTrue(captor.getValue().getGradeCode().matches("L[0-9A-F]{8}"));
            assertEquals(1, captor.getValue().getStatus());
            assertEquals(captor.getValue().getGradeCode(), created.getGradeCode());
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
        @DisplayName("updateActivity - 清空时间窗时显式调用 clearTime 且不覆盖编码")
        void updateClearsTime() {
            GradeActivity exist = activity(7L, GRADE);
            when(gradeActivityMapper.selectById(7L)).thenReturn(exist);
            when(gradeActivityMapper.updateById(any(GradeActivity.class))).thenReturn(1);

            GradeActivityBO bo = new GradeActivityBO();
            bo.setId(7L);
            bo.setBusinessCode("hacked");
            bo.setGradeCode("HACKED");
            bo.setActivityName("会员等级 V2");
            bo.setStatus(0);

            GradeActivityVO updated = gradeService.updateActivity(bo);

            ArgumentCaptor<GradeActivity> captor = ArgumentCaptor.forClass(GradeActivity.class);
            verify(gradeActivityMapper).updateById(captor.capture());
            assertEquals(BIZ, captor.getValue().getBusinessCode());
            assertEquals(GRADE, captor.getValue().getGradeCode());
            verify(gradeActivityMapper).clearTime(7L);
            assertNotNull(updated);
            assertEquals("会员等级 V2", captor.getValue().getActivityName());
            assertEquals(0, captor.getValue().getStatus());
        }

        @Test
        @DisplayName("changeActivityStatus - 仅更新状态")
        void changeStatus() {
            when(gradeActivityMapper.selectById(7L)).thenReturn(activity(7L, GRADE));
            when(gradeActivityMapper.updateById(any(GradeActivity.class))).thenReturn(1);

            GradeActivityStatusBO bo = new GradeActivityStatusBO();
            bo.setActivityId(7L);
            bo.setStatus(0);

            assertNotNull(gradeService.changeActivityStatus(bo));
            ArgumentCaptor<GradeActivity> captor = ArgumentCaptor.forClass(GradeActivity.class);
            verify(gradeActivityMapper).updateById(captor.capture());
            assertEquals(0, captor.getValue().getStatus());
            assertNull(captor.getValue().getActivityName());
        }

        @Test
        @DisplayName("deleteActivity - 级联删除等级项与用户等级")
        void deleteCascades() {
            when(gradeActivityMapper.selectById(7L)).thenReturn(activity(7L, GRADE));
            when(gradeActivityMapper.deleteById(7L)).thenReturn(1);

            assertTrue(gradeService.deleteActivity(7L));
            verify(gradeLevelMapper).deleteByGradeCode(BIZ, GRADE);
            verify(gradeUserMapper).deleteByGradeCode(BIZ, GRADE);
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
            bo.setAwardRuleCode(" R00000002 ");

            GradeLevelVO created = gradeService.addLevel(bo);

            assertEquals("R00000002", created.getAwardRuleCode());
            assertEquals(2, created.getLevelId());
            verify(gradeLevelMapper).insert(any(GradeLevel.class));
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
        @DisplayName("updateLevel - 可清空升级奖励规则并保持等级 ID 不变")
        void updateLevelClearsAwardRule() {
            GradeLevel exist = level(5L, 2, "白银", 100L, "R00000002");
            when(gradeLevelMapper.selectById(5L)).thenReturn(exist);
            when(gradeLevelMapper.selectByBusinessCodeAndGradeCode(BIZ, GRADE))
                    .thenReturn(Arrays.asList(level(1L, 1, "青铜", 0L, null), exist, level(6L, 3, "黄金", 500L, null)));
            when(gradeLevelMapper.updateById(any(GradeLevel.class))).thenReturn(1);

            GradeLevelBO bo = new GradeLevelBO();
            bo.setId(5L);
            bo.setLevelId(99);
            bo.setLevelCode("L2");
            bo.setLevelName("白银会员");
            bo.setRequiredScore(120L);
            bo.setAwardRuleCode("");

            assertNotNull(gradeService.updateLevel(bo));
            ArgumentCaptor<GradeLevel> captor = ArgumentCaptor.forClass(GradeLevel.class);
            verify(gradeLevelMapper).updateById(captor.capture());
            assertEquals(2, captor.getValue().getLevelId());
            assertEquals(GRADE, captor.getValue().getGradeCode());
            assertNull(captor.getValue().getAwardRuleCode());
        }

        @Test
        @DisplayName("deleteLevel - 删除存在的等级项")
        void deleteLevel() {
            when(gradeLevelMapper.selectById(5L)).thenReturn(level(5L, 2, "白银", 100L, null));
            gradeService.deleteLevel(5L);
            verify(gradeLevelMapper).deleteById(5L);
        }
    }
}
