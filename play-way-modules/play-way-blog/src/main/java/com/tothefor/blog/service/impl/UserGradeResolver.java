package com.tothefor.blog.service.impl;

import com.tothefor.blog.pojo.vo.UserGradeVO;
import com.tothefor.grade.api.GradeApi;
import com.tothefor.grade.vo.GradeResultVO;
import com.tothefor.core.constant.CoreConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 用户等级信息查询与进度组装，等级组件不可用时降级为空，不影响用户主流程 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserGradeResolver {

    private final GradeApi gradeApi;

    public UserGradeVO resolve(String userId) {
        return resolveBatch(List.of(userId)).get(userId);
    }

    public Map<String, UserGradeVO> resolveBatch(List<String> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        try {
            Map<String, GradeResultVO> grades = gradeApi.queryGrades(
                    CoreConstants.DEFAULT_BUSINESS_CODE, CoreConstants.USER_GRADE_CODE, userIds);
            Map<String, UserGradeVO> result = new HashMap<>(grades.size());
            grades.forEach((userId, grade) -> result.put(userId, toVO(grade)));
            return result;
        } catch (Exception e) {
            log.warn("查询用户等级信息失败，跳过等级展示", e);
            return Map.of();
        }
    }

    private UserGradeVO toVO(GradeResultVO grade) {
        UserGradeVO vo = new UserGradeVO();
        vo.setLevelId(grade.getCurrentGradeId());
        vo.setLevelCode(grade.getCurrentGradeCode());
        vo.setLevelName(grade.getCurrentGradeName());
        vo.setTotalScore(grade.getTotalScore());
        vo.setCurrentLevelScore(grade.getCurrentGradeScore());
        vo.setNextLevelScore(grade.getNextGradeScore());
        vo.setNextNeedScore(grade.getNextNeedScore());
        vo.setMaxLevelId(grade.getMaxGradeId());
        vo.setMaxLevelName(grade.getMaxGradeName());
        vo.setAtMaxGrade(grade.isAtMaxGrade());
        long current = grade.getCurrentGradeScore() == null ? 0L : grade.getCurrentGradeScore();
        long next = grade.getNextGradeScore() == null ? current : grade.getNextGradeScore();
        long total = grade.getTotalScore() == null ? 0L : grade.getTotalScore();
        int percent = grade.isAtMaxGrade() || next <= current
                ? 100
                : (int) Math.min(100, Math.max(0, (total - current) * 100 / (next - current)));
        vo.setProgressPercent(percent);
        return vo;
    }
}
