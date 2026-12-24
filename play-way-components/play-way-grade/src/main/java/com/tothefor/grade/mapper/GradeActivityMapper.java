package com.tothefor.grade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.grade.entity.GradeActivity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 等级活动配置 Mapper
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface GradeActivityMapper extends BaseMapper<GradeActivity> {

    /**
     * 按业务编码查询启用中的等级活动
     */
    GradeActivity selectActiveByBusinessCode(@Param("businessCode") String businessCode);

    /**
     * 按业务编码查询全部等级活动（含禁用），供后台管理使用
     */
    List<GradeActivity> selectByBusinessCode(@Param("businessCode") String businessCode);

    /**
     * 按业务编码与等级组件编码查询活动
     */
    GradeActivity selectByBusinessCodeAndGradeCode(@Param("businessCode") String businessCode,
                                                   @Param("gradeCode") String gradeCode);

    /**
     * 清空活动起止时间（MyBatis-Plus updateById 会忽略 null）
     */
    int clearTime(@Param("activityId") Long activityId);
}
