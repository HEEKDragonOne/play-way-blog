package com.tothefor.grade.api;

import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeActivityStatusBO;
import com.tothefor.grade.bo.GradeLevelBO;
import com.tothefor.grade.service.GradeService;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;
import com.tothefor.grade.vo.GradeResultVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 等级 API 默认实现，仅将调用委派给等级服务。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
public class GradeApiImpl implements GradeApi {

    /** 等级服务 */
    @Resource
    private GradeService gradeService;

    @Override
    public GradeActivityVO getActiveActivity(String businessCode) {
        return gradeService.getActiveActivity(businessCode);
    }

    @Override
    public GradeActivityVO getActiveActivity(String businessCode, String gradeCode) {
        return gradeService.getActiveActivity(businessCode, gradeCode);
    }

    @Override
    public List<GradeLevelVO> getGradeLevels(String businessCode) {
        return gradeService.getGradeLevels(businessCode);
    }

    @Override
    public List<GradeLevelVO> getGradeLevels(String businessCode, String gradeCode) {
        return gradeService.getGradeLevels(businessCode, gradeCode);
    }

    @Override
    public GradeResultVO queryGrade(String businessCode, String userId) {
        return gradeService.queryGrade(businessCode, userId);
    }

    @Override
    public GradeResultVO queryGrade(String businessCode, String gradeCode, String userId) {
        return gradeService.queryGrade(businessCode, gradeCode, userId);
    }

    @Override
    public boolean isMaxGrade(String businessCode, String userId) {
        return gradeService.isMaxGrade(businessCode, userId);
    }

    @Override
    public boolean isMaxGrade(String businessCode, String gradeCode, String userId) {
        return gradeService.isMaxGrade(businessCode, gradeCode, userId);
    }

    @Override
    public GradeResultVO submitScore(String businessCode, String userId, long score) {
        return gradeService.submitScore(businessCode, null, userId, score, false);
    }

    @Override
    public GradeResultVO submitScore(String businessCode, String gradeCode, String userId, long score) {
        return gradeService.submitScore(businessCode, gradeCode, userId, score, false);
    }

    @Override
    public GradeResultVO submitScore(String businessCode, String userId, long score, boolean upgradeUnlimited) {
        return gradeService.submitScore(businessCode, null, userId, score, upgradeUnlimited);
    }

    @Override
    public GradeResultVO submitScore(String businessCode, String gradeCode, String userId,
                                     long score, boolean upgradeUnlimited) {
        return gradeService.submitScore(businessCode, gradeCode, userId, score, upgradeUnlimited);
    }

    @Override
    public GradeResultVO submitScoreUpgradeAll(String businessCode, String userId, long score) {
        return gradeService.submitScore(businessCode, null, userId, score, true);
    }

    @Override
    public GradeResultVO submitScoreUpgradeAll(String businessCode, String gradeCode, String userId, long score) {
        return gradeService.submitScore(businessCode, gradeCode, userId, score, true);
    }

    @Override
    public GradeResultVO resetGrade(String businessCode, String userId) {
        return gradeService.resetGrade(businessCode, null, userId);
    }

    @Override
    public GradeResultVO resetGrade(String businessCode, String gradeCode, String userId) {
        return gradeService.resetGrade(businessCode, gradeCode, userId);
    }

    @Override
    public List<GradeActivityVO> listActivities(String businessCode) {
        return gradeService.listActivities(businessCode);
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
    public GradeActivityVO createActivity(GradeActivityBO bo) {
        return gradeService.createActivity(bo);
    }

    @Override
    public GradeActivityVO updateActivity(GradeActivityBO bo) {
        return gradeService.updateActivity(bo);
    }

    @Override
    public GradeActivityVO changeActivityStatus(GradeActivityStatusBO bo) {
        return gradeService.changeActivityStatus(bo);
    }

    @Override
    public boolean deleteActivity(Long activityId) {
        return gradeService.deleteActivity(activityId);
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
    public GradeLevelVO addLevel(GradeLevelBO bo) {
        return gradeService.addLevel(bo);
    }

    @Override
    public GradeLevelVO updateLevel(GradeLevelBO bo) {
        return gradeService.updateLevel(bo);
    }

    @Override
    public void deleteLevel(Long levelId) {
        gradeService.deleteLevel(levelId);
    }
}
