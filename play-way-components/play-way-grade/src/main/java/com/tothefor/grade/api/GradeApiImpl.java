package com.tothefor.grade.api;

import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeLevelBO;
import com.tothefor.grade.service.GradeService;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;
import com.tothefor.grade.vo.GradeResultVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 等级 API 默认实现
 */
@Service
public class GradeApiImpl implements GradeApi {

    @Resource
    private GradeService gradeService;


    @Override
    public GradeActivityVO getActiveActivity(String businessCode, String gradeCode) {
        return gradeService.getActiveActivity(businessCode, gradeCode);
    }


    @Override
    public List<GradeLevelVO> getGradeLevels(String businessCode, String gradeCode) {
        return gradeService.getGradeLevels(businessCode, gradeCode);
    }


    @Override
    public GradeResultVO queryGrade(String businessCode, String gradeCode, String userId) {
        return gradeService.queryGrade(businessCode, gradeCode, userId);
    }

    @Override
    public Map<String, GradeResultVO> queryGrades(String businessCode, String gradeCode, List<String> userIds) {
        return gradeService.queryGrades(businessCode, gradeCode, userIds);
    }

    @Override
    public GradeResultVO submitScore(String businessCode, String gradeCode, String userId,
                                     long score, boolean upgradeUnlimited) {
        return gradeService.submitScore(businessCode, gradeCode, userId, score, upgradeUnlimited);
    }


    @Override
    public boolean isMaxGrade(String businessCode, String gradeCode, String userId) {
        return gradeService.isMaxGrade(businessCode, gradeCode, userId);
    }

    @Override
    public GradeResultVO resetGrade(String businessCode, String gradeCode, String userId) {
        return gradeService.resetGrade(businessCode, gradeCode, userId);
    }

    @Override
    public List<GradeActivityVO> listActivities(String businessCode, String keyword, Integer status) {
        return gradeService.listActivities(businessCode, keyword, status);
    }

    @Override
    public GradeActivityVO getActivityById(Long activityId) {
        return gradeService.getActivityById(activityId);
    }

    @Override
    public int createActivity(GradeActivityBO bo) {
        return gradeService.createActivity(bo);
    }

    @Override
    public int updateActivity(GradeActivityBO bo) {
        return gradeService.updateActivity(bo);
    }

    @Override
    public int updateStatus(Long id, Integer status) {
        return gradeService.updateStatus(id, status);
    }

    @Override
    public boolean deleteActivity(String businessCode, Long activityId) {
        return gradeService.deleteActivity(businessCode, activityId);
    }

    @Override
    public List<GradeLevelVO> listLevels(String businessCode, String gradeCode) {
        return gradeService.listLevels(businessCode, gradeCode);
    }

    @Override
    public GradeLevelVO getLevelById(Long levelId) {
        return gradeService.getLevelById(levelId);
    }

    @Override
    public int addLevel(GradeLevelBO bo) {
        return gradeService.addLevel(bo);
    }

    @Override
    public int updateLevel(GradeLevelBO bo) {
        return gradeService.updateLevel(bo);
    }

    @Override
    public void deleteLevel(String businessCode, Long levelId) {
        gradeService.deleteLevel(businessCode, levelId);
    }
}
