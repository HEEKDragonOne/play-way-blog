package com.tothefor.marketing.service;

import com.tothefor.award.vo.AwardRuleOptionVO;
import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeLevelBO;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;

import java.util.List;

/** 后台等级组件管理服务 */
public interface MarketingGradeService {

    /**
     * 按活动名称/组件编码关键字与状态查询当前项目下的等级活动
     *
     * @param keyword 关键字，可为空
     * @param status  状态：1-启用，0-禁用，null-全部
     */
    List<GradeActivityVO> listActivities(String keyword, Integer status);

    /**
     * 按主键查询当前项目下的等级活动
     *
     * @param activityId 活动主键
     */
    GradeActivityVO getActivity(Long activityId);

    /**
     * 新建等级活动，业务编码由后端固定，组件编码自动生成
     *
     * @param bo 活动入参
     */
    GradeActivityVO createActivity(GradeActivityBO bo);

    /**
     * 更新当前项目下的等级活动，业务编码与组件编码不允许被覆盖
     *
     * @param bo 活动入参
     */
    GradeActivityVO updateActivity(GradeActivityBO bo);

    /**
     * 按主键启用或禁用等级活动
     *
     * @param activityId 活动主键
     * @param status     目标状态：1-启用，0-禁用
     */
    int changeActivityStatus(Long activityId, Integer status);

    /**
     * 删除当前项目下的等级活动，并级联清理等级项与用户等级记录，返回是否成功
     *
     * @param activityId 活动主键
     */
    boolean deleteActivity(Long activityId);

    /**
     * 查询等级活动下的全部等级项
     *
     * @param activityId 活动主键
     */
    List<GradeLevelVO> listLevels(Long activityId);

    /**
     * 给等级活动添加等级项
     *
     * @param activityId 活动主键
     * @param bo         等级项入参
     */
    GradeLevelVO addLevel(Long activityId, GradeLevelBO bo);

    /**
     * 更新当前项目下的等级项，业务编码、组件编码与等级 ID 不允许被覆盖
     *
     * @param bo 等级项入参
     */
    GradeLevelVO updateLevel(GradeLevelBO bo);

    /**
     * 删除当前项目下的等级项
     *
     * @param levelId 等级项主键
     */
    void deleteLevel(Long levelId);

    /**
     * 按关键字远程搜索可用于等级升级奖励的奖池规则，业务编码固定为当前项目
     *
     * @param keyword 奖池名 / 道具名 / 规则编码 / 道具编码关键字，可为空
     * @param limit   最多返回条数，默认 10
     */
    List<AwardRuleOptionVO> searchAwardRules(String keyword, int limit);
}
