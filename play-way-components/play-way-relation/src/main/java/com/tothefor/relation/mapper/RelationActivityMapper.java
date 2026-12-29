package com.tothefor.relation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.relation.entity.RelationActivity;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 关联组件配置 Mapper */
public interface RelationActivityMapper extends BaseMapper<RelationActivity> {

    /** 查询启用中且在有效期内的关联组件 */
    RelationActivity selectActiveByBusinessCodeAndRelationCode(@Param("businessCode") String businessCode,
                                                              @Param("relationCode") String relationCode);

    /** 按业务编码与组件编码查询关联组件 */
    RelationActivity selectByBusinessCodeAndRelationCode(@Param("businessCode") String businessCode,
                                                        @Param("relationCode") String relationCode);

    /** 按业务编码、关键字与状态筛选关联组件 */
    List<RelationActivity> selectActivitiesByCondition(@Param("businessCode") String businessCode,
                                                       @Param("keyword") String keyword,
                                                       @Param("status") Integer status);

    /** 更新关联组件，显式置空介绍与时间窗 */
    int updateActivity(@Param("businessCode") String businessCode,
                       @Param("relationCode") String relationCode,
                       @Param("activityId") Long activityId,
                       @Param("activityName") String activityName,
                       @Param("description") String description,
                       @Param("startTime") LocalDateTime startTime,
                       @Param("endTime") LocalDateTime endTime,
                       @Param("status") Integer status,
                       @Param("now") LocalDateTime now);

    /** 按业务编码、组件编码与主键删除关联组件 */
    int deleteActivity(@Param("businessCode") String businessCode,
                       @Param("relationCode") String relationCode,
                       @Param("activityId") Long activityId);
}
