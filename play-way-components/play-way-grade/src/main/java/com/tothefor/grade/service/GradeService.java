package com.tothefor.grade.service;

import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeActivityStatusBO;
import com.tothefor.grade.bo.GradeLevelBO;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;
import com.tothefor.grade.vo.GradeResultVO;

import java.util.List;

/**
 * 等级服务接口，定义等级查询、经验升级与等级重置能力。
 *
 * <p>业务下可并行配置多个等级组件，运行时统一通过 businessCode + gradeCode 定位组件；
 * 未传 gradeCode 的重载按业务编码取确定性第一个启用活动，仅用于兼容旧调用。</p>
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface GradeService {

    /**
     * 查询当前启用中且在有效期内的等级活动（兼容旧调用，不指定组件编码）。
     *
     * @param businessCode 业务编码，不能为空
     * @return 等级活动，不存在或不可用时抛出异常
     */
    GradeActivityVO getActiveActivity(String businessCode);

    /**
     * 按业务编码 + 等级组件编码查询当前启用中且在有效期内的等级活动。
     *
     * @param businessCode 业务编码，不能为空
     * @param gradeCode    等级组件编码，为空时按业务编码取第一个启用活动
     * @return 等级活动，不存在或不可用时抛出异常
     */
    GradeActivityVO getActiveActivity(String businessCode, String gradeCode);

    /**
     * 查询业务下全部等级项，按等级 ID 升序（兼容旧调用，不指定组件编码）。
     *
     * @param businessCode 业务编码，不能为空
     * @return 等级项列表，无数据时抛出异常
     */
    List<GradeLevelVO> getGradeLevels(String businessCode);

    /**
     * 按业务编码 + 等级组件编码查询等级项，按等级 ID 升序。
     *
     * @param businessCode 业务编码，不能为空
     * @param gradeCode    等级组件编码，为空时按业务编码自动定位启用活动
     * @return 等级项列表，无数据时抛出异常
     */
    List<GradeLevelVO> getGradeLevels(String businessCode, String gradeCode);

    /**
     * 查询用户当前等级及下一等级、最高等级等完整上下文（兼容旧调用，不指定组件编码）。
     *
     * @param businessCode 业务编码
     * @param userId       用户 ID，不能为空
     * @return 用户等级查询结果
     */
    GradeResultVO queryGrade(String businessCode, String userId);

    /**
     * 按业务编码 + 等级组件编码查询用户当前等级及完整上下文。
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码，为空时按业务编码自动定位启用活动
     * @param userId       用户 ID，不能为空
     * @return 用户等级查询结果
     */
    GradeResultVO queryGrade(String businessCode, String gradeCode, String userId);

    /**
     * 判断用户是否已达最高等级（兼容旧调用，不指定组件编码）。
     *
     * @param businessCode 业务编码
     * @param userId       用户 ID，不能为空
     * @return true-已达最高等级，false-未达到
     */
    boolean isMaxGrade(String businessCode, String userId);

    /**
     * 按业务编码 + 等级组件编码判断用户是否已达最高等级。
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码，为空时按业务编码自动定位启用活动
     * @param userId       用户 ID，不能为空
     * @return true-已达最高等级，false-未达到
     */
    boolean isMaxGrade(String businessCode, String gradeCode, String userId);

    /**
     * 提交经验值并按配置判定升级（兼容旧调用，不指定组件编码）。
     *
     * @param businessCode     业务编码
     * @param userId           用户 ID，不能为空
     * @param score            经验值增量，必须大于 0
     * @param upgradeUnlimited true-可连续跨多级升级，false-单次最多升一级
     * @return 升级后的等级查询结果
     */
    GradeResultVO submitScore(String businessCode, String userId, long score, boolean upgradeUnlimited);

    /**
     * 按业务编码 + 等级组件编码提交经验值并判定升级。
     *
     * @param businessCode     业务编码
     * @param gradeCode        等级组件编码，为空时按业务编码自动定位启用活动
     * @param userId           用户 ID，不能为空
     * @param score            经验值增量，必须大于 0
     * @param upgradeUnlimited true-可连续跨多级升级，false-单次最多升一级
     * @return 升级后的等级查询结果
     */
    GradeResultVO submitScore(String businessCode, String gradeCode, String userId,
                              long score, boolean upgradeUnlimited);

    /**
     * 重置用户等级至最低级并经验清零（兼容旧调用，不指定组件编码）。
     *
     * @param businessCode 业务编码
     * @param userId       用户 ID，不能为空
     * @return 重置后的等级查询结果
     */
    GradeResultVO resetGrade(String businessCode, String userId);

    /**
     * 按业务编码 + 等级组件编码重置用户等级至最低级并经验清零。
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码，为空时按业务编码自动定位启用活动
     * @param userId       用户 ID，不能为空
     * @return 重置后的等级查询结果
     */
    GradeResultVO resetGrade(String businessCode, String gradeCode, String userId);

    /**
     * 查询业务下全部等级活动（含禁用），供后台配置使用。
     *
     * @param businessCode 业务编码，不能为空
     * @return 等级活动列表
     */
    List<GradeActivityVO> listActivities(String businessCode);

    /**
     * 按业务编码、名称/组件编码关键字与状态筛选等级活动。
     *
     * @param businessCode 业务编码，不能为空
     * @param keyword      活动名称或组件编码关键字，可为空
     * @param status       状态：1-启用，0-禁用，null-全部
     * @return 等级活动列表
     */
    List<GradeActivityVO> listActivities(String businessCode, String keyword, Integer status);

    /**
     * 按主键查询等级活动。
     *
     * @param activityId 活动主键，不能为空
     * @return 等级活动，不存在时抛异常
     */
    GradeActivityVO getActivityById(Long activityId);

    /**
     * 新建等级活动，gradeCode 为空时自动生成，默认启用。
     *
     * @param bo 活动入参，businessCode 必填
     * @return 创建后的等级活动
     */
    GradeActivityVO createActivity(GradeActivityBO bo);

    /**
     * 更新等级活动，业务编码与组件编码沿用原值，起止时间为空时清空时间窗。
     *
     * @param bo 活动更新入参，id 必填
     * @return 更新后的等级活动
     */
    GradeActivityVO updateActivity(GradeActivityBO bo);

    /**
     * 启用或禁用等级活动。
     *
     * @param bo 状态变更入参
     * @return 状态变更后的等级活动
     */
    GradeActivityVO changeActivityStatus(GradeActivityStatusBO bo);

    /**
     * 删除等级活动，并级联清理该组件下的等级项与用户等级记录。
     *
     * @param activityId 活动主键
     * @return 删除成功返回 true
     */
    boolean deleteActivity(Long activityId);

    /**
     * 查询指定等级组件下的全部等级项，按等级 ID 升序。
     *
     * @param businessCode 业务编码
     * @param gradeCode    等级组件编码
     * @return 等级项列表
     */
    List<GradeLevelVO> listLevels(String businessCode, String gradeCode);

    /**
     * 按主键查询等级项。
     *
     * @param levelId 等级项主键
     * @return 等级项，不存在时抛异常
     */
    GradeLevelVO getLevelById(Long levelId);

    /**
     * 给等级组件添加等级项。
     *
     * @param bo 等级项入参，businessCode、gradeCode、levelId、levelName、requiredScore 必填
     * @return 添加后的等级项
     */
    GradeLevelVO addLevel(GradeLevelBO bo);

    /**
     * 更新等级项，业务编码、组件编码与等级 ID 沿用原值。
     *
     * @param bo 等级项更新入参，id 必填
     * @return 更新后的等级项
     */
    GradeLevelVO updateLevel(GradeLevelBO bo);

    /**
     * 删除等级项。
     *
     * @param levelId 等级项主键
     */
    void deleteLevel(Long levelId);
}
