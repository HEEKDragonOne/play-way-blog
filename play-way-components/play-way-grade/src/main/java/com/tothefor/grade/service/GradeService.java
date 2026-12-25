package com.tothefor.grade.service;

import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeLevelBO;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;
import com.tothefor.grade.vo.GradeResultVO;

import java.util.List;

/** 等级服务接口 */
public interface GradeService {

    /**
     * 查询当前启用中且在有效期内的等级活动
     *
     * @param businessCode 业务编码
     */
    GradeActivityVO getActiveActivity(String businessCode);

    /**
     * 按业务编码 + 等级组件编码查询当前启用中且在有效期内的等级活动
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码，为空时按业务编码取第一个启用活动
     */
    GradeActivityVO getActiveActivity(String businessCode, String gradeCode);

    /**
     * 查询业务下全部等级项
     *
     * @param businessCode 业务编码
     */
    List<GradeLevelVO> getGradeLevels(String businessCode);

    /**
     * 按业务编码 + 等级组件编码查询等级项
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码，为空时按业务编码自动定位启用活动
     */
    List<GradeLevelVO> getGradeLevels(String businessCode, String gradeCode);

    /**
     * 查询用户当前等级及下一等级、最高等级等完整上下文
     *
     * @param businessCode 业务编码
     * @param userId       用户 ID
     */
    GradeResultVO queryGrade(String businessCode, String userId);

    /**
     * 按业务编码 + 等级组件编码查询用户当前等级及完整上下文
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码，为空时按业务编码自动定位启用活动
     * @param userId       用户 ID
     */
    GradeResultVO queryGrade(String businessCode, String gradeCode, String userId);

    /**
     * 返回是否成功
     *
     * @param businessCode 业务编码
     * @param userId       用户 ID
     */
    boolean isMaxGrade(String businessCode, String userId);

    /**
     * 返回是否成功
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码，为空时按业务编码自动定位启用活动
     * @param userId       用户 ID
     */
    boolean isMaxGrade(String businessCode, String gradeCode, String userId);

    /**
     * 提交经验值并按配置判定升级
     *
     * @param businessCode     业务编码
     * @param userId           用户 ID
     * @param score            经验值增量，必须大于 0
     * @param upgradeUnlimited true-可连续跨多级升级，false-单次最多升一级
     */
    GradeResultVO submitScore(String businessCode, String userId, long score, boolean upgradeUnlimited);

    /**
     * 按业务编码 + 等级组件编码提交经验值并判定升级
     *
     * @param businessCode     业务编码
     * @param gradeCode        等级组件编码，为空时按业务编码自动定位启用活动
     * @param userId           用户 ID
     * @param score            经验值增量，必须大于 0
     * @param upgradeUnlimited true-可连续跨多级升级，false-单次最多升一级
     */
    GradeResultVO submitScore(String businessCode, String gradeCode, String userId,
                              long score, boolean upgradeUnlimited);

    /**
     * 重置用户等级至最低级并经验清零
     *
     * @param businessCode 业务编码
     * @param userId       用户 ID
     */
    GradeResultVO resetGrade(String businessCode, String userId);

    /**
     * 按业务编码 + 等级组件编码重置用户等级至最低级并经验清零
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码，为空时按业务编码自动定位启用活动
     * @param userId       用户 ID
     */
    GradeResultVO resetGrade(String businessCode, String gradeCode, String userId);

    /**
     * 按业务编码、名称/组件编码关键字与状态筛选等级活动
     *
     * @param businessCode 业务编码
     * @param keyword      活动名称或组件编码关键字，可为空
     * @param status       状态：1-启用，0-禁用，null-全部
     */
    List<GradeActivityVO> listActivities(String businessCode, String keyword, Integer status);

    /**
     * 按主键查询等级活动
     *
     * @param activityId 活动主键
     */
    GradeActivityVO getActivityById(Long activityId);

    /**
     * 新建等级活动，gradeCode 为空时自动生成，默认启用
     *
     * @param bo 活动入参，businessCode 必填
     */
    GradeActivityVO createActivity(GradeActivityBO bo);

    /**
     * 更新等级活动，业务编码与组件编码沿用原值，起止时间为空时清空时间窗
     *
     * @param bo 活动更新入参，id 必填
     */
    GradeActivityVO updateActivity(GradeActivityBO bo);

    /**
     * 按主键直接更新等级活动状态与更新时间
     *
     * @param id     活动主键
     * @param status 目标状态：1-启用，0-禁用
     */
    int updateStatus(Long id, Integer status);

    /**
     * 删除等级活动，并级联清理该组件下的等级项与用户等级记录，返回是否成功
     *
     * @param businessCode 业务编码
     * @param activityId   活动主键
     */
    boolean deleteActivity(String businessCode, Long activityId);

    /**
     * 查询指定等级组件下的全部等级项
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码
     */
    List<GradeLevelVO> listLevels(String businessCode, String gradeCode);

    /**
     * 按主键查询等级项
     *
     * @param levelId 等级项主键
     */
    GradeLevelVO getLevelById(Long levelId);

    /**
     * 给等级组件添加等级项
     *
     * @param bo 等级项入参，businessCode、gradeCode、levelId、levelName、requiredScore 必填
     */
    GradeLevelVO addLevel(GradeLevelBO bo);

    /**
     * 更新等级项，业务编码、组件编码与等级 ID 沿用原值
     *
     * @param bo 等级项更新入参，id 必填
     */
    GradeLevelVO updateLevel(GradeLevelBO bo);

    /**
     * 删除等级项
     *
     * @param businessCode 业务编码
     * @param levelId      等级项主键
     */
    void deleteLevel(String businessCode, Long levelId);
}
