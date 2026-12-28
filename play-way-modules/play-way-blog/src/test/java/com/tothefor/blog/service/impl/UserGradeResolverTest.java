package com.tothefor.blog.service.impl;

import com.tothefor.blog.pojo.vo.UserGradeVO;
import com.tothefor.grade.api.GradeApi;
import com.tothefor.grade.vo.GradeResultVO;
import com.tothefor.core.constant.CoreConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserGradeResolverTest {

    @Mock
    private GradeApi gradeApi;

    private UserGradeResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new UserGradeResolver(gradeApi);
    }

    @Test
    @DisplayName("按组件编码批量解析等级并计算当前等级内进度百分比")
    void resolveBatchComputesProgress() {
        GradeResultVO a = new GradeResultVO();
        a.setCurrentGradeId(2);
        a.setCurrentGradeCode("L002");
        a.setCurrentGradeName("研墨试笔");
        a.setTotalScore(180L);
        a.setCurrentGradeScore(100L);
        a.setNextGradeScore(300L);
        a.setNextNeedScore(120L);
        a.setAtMaxGrade(false);

        GradeResultVO max = new GradeResultVO();
        max.setCurrentGradeId(100);
        max.setCurrentGradeCode("L100");
        max.setCurrentGradeName("墨圣");
        max.setTotalScore(495000L);
        max.setCurrentGradeScore(495000L);
        max.setAtMaxGrade(true);
        max.setMaxGradeName("墨圣");

        when(gradeApi.queryGrades(CoreConstants.DEFAULT_BUSINESS_CODE,
                CoreConstants.USER_GRADE_CODE, List.of("u1", "u2")))
                .thenReturn(Map.of("u1", a, "u2", max));

        Map<String, UserGradeVO> result = resolver.resolveBatch(List.of("u1", "u2"));
        assertEquals(2, result.size());
        assertEquals("研墨试笔", result.get("u1").getLevelName());
        assertEquals(40, result.get("u1").getProgressPercent());
        assertEquals(120L, result.get("u1").getNextNeedScore());
        assertEquals(100, result.get("u2").getProgressPercent());
        assertTrue(result.get("u2").isAtMaxGrade());
        verify(gradeApi, never()).listActivities(anyString(), anyString(), any());
    }

    @Test
    @DisplayName("等级组件不可用时降级为空，不影响用户接口")
    void resolveBatchFallsBackWhenGradeApiFails() {
        when(gradeApi.queryGrades(anyString(), anyString(), anyList()))
                .thenThrow(new RuntimeException("grade unavailable"));
        assertTrue(resolver.resolveBatch(List.of("u1")).isEmpty());
        assertNull(resolver.resolve("u1"));
        assertTrue(resolver.resolveBatch(List.of()).isEmpty());
    }
}
