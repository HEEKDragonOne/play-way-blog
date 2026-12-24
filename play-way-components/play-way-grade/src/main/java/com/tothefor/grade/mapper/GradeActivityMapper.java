package com.tothefor.grade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.grade.entity.GradeActivity;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 等级活动配置 Mapper，所有读写均以 business_code + grade_code 定位组件
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface GradeActivityMapper extends BaseMapper<GradeActivity> {

    /**
     * 按业务编码查询启用中的等级活动（未指定组件编码时按 id 升序取第一个，保证结果确定）
     */
    GradeActivity selectActiveByBusinessCode(@Param("businessCode") String businessCode);

    /**
     * 按业务编码与等级组件编码查询启用中且在有效期内的活动
     */
    GradeActivity selectActiveByBusinessCodeAndGradeCode(@Param("businessCode") String businessCode,
                                                         @Param("gradeCode") String gradeCode);

    /**
     * 按业务编码查询全部等级活动（含禁用），供后台管理使用
     */
    List<GradeActivity> selectByBusinessCode(@Param("businessCode") String businessCode);

    /**
     * 按业务编码、关键字与状态筛选等级活动，供后台条件查询使用
     */
    List<GradeActivity> selectActivitiesByCondition(@Param("businessCode") String businessCode,
                                                    @Param("keyword") String keyword,
                                                    @Param("status") Integer status);

    /**
     * 按业务编码与等级组件编码查询活动
     */
    GradeActivity selectByBusinessCodeAndGradeCode(@Param("businessCode") String businessCode,
                                                   @Param("gradeCode") String gradeCode);

    /**
     * 按业务编码 + 组件编码 + 活动主键更新活动配置，显式置空起止时间
     */
    int updateActivity(@Param("businessCode") String businessCode,
                       @Param("gradeCode") String gradeCode,
                       @Param("activityId") Long activityId,
                       @Param("activityName") String activityName,
                       @Param("startTime") LocalDateTime startTime,
                       @Param("endTime") LocalDateTime endTime,
                       @Param("status") Integer status,
                       @Param("now") LocalDateTime now);

    /**
     * 按业务编码 + 组件编码 + 活动主键更新活动状态
     */
    int updateStatus(@Param("businessCode") String businessCode,
                     @Param("gradeCode") String gradeCode,
                     @Param("activityId") Long activityId,
                     @Param("status") Integer status,
                     @Param("now") LocalDateTime now);

    /**
     * 清空活动起止时间（带业务编码与组件编码限定）
     */
    int clearTime(@Param("businessCode") String businessCode,
                  @Param("gradeCode") String gradeCode,
                  @Param("activityId") Long activityId);

    /**
     * 按业务编码 + 组件编码 + 活动主键删除活动
     */
    int deleteActivity(@Param("businessCode") String businessCode,
                       @Param("gradeCode") String gradeCode,
                       @Param("activityId") Long activityId);
}
