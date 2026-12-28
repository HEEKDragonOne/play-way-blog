package com.tothefor.grade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.grade.entity.GradeUser;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 用户等级 Mapper */
public interface GradeUserMapper extends BaseMapper<GradeUser> {

    /** 按业务编码+等级组件编码+用户查询 */
    GradeUser selectByBusinessAndUser(@Param("businessCode") String businessCode,
                                      @Param("gradeCode") String gradeCode,
                                      @Param("userId") String userId);

    /** 批量查询指定用户在组件下的等级记录 */
    List<GradeUser> selectByBusinessAndUserIds(@Param("businessCode") String businessCode,
                                               @Param("gradeCode") String gradeCode,
                                               @Param("userIds") List<String> userIds);

    /** 原子累加经验值 */
    int increaseScore(@Param("businessCode") String businessCode,
                      @Param("gradeCode") String gradeCode,
                      @Param("userId") String userId,
                      @Param("id") Long id,
                      @Param("delta") long delta,
                      @Param("now") LocalDateTime now);

    /** 原子升级 */
    int upgradeLevel(@Param("businessCode") String businessCode,
                     @Param("gradeCode") String gradeCode,
                     @Param("userId") String userId,
                     @Param("id") Long id,
                     @Param("targetLevelId") int targetLevelId,
                     @Param("now") LocalDateTime now);

    /** 原子重置等级到 1 级、经验清零 */
    int resetLevel(@Param("businessCode") String businessCode,
                   @Param("gradeCode") String gradeCode,
                   @Param("userId") String userId,
                   @Param("id") Long id,
                   @Param("now") LocalDateTime now);

    /** 删除等级组件下的全部用户等级记录 */
    int deleteByGradeCode(@Param("businessCode") String businessCode,
                          @Param("gradeCode") String gradeCode);
}
