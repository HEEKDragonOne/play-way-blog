package com.tothefor.grade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.grade.entity.GradeUser;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * 用户等级 Mapper，所有更新均以 business_code + grade_code + user_id 定位组件与用户
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface GradeUserMapper extends BaseMapper<GradeUser> {

    /**
     * 按业务编码+等级组件编码+用户查询
     */
    GradeUser selectByBusinessAndUser(@Param("businessCode") String businessCode,
                                      @Param("gradeCode") String gradeCode,
                                      @Param("userId") String userId);

    /**
     * 原子累加经验值（带正数保护与组件编码限定）
     * @return 1-成功，0-记录不存在
     */
    int increaseScore(@Param("businessCode") String businessCode,
                      @Param("gradeCode") String gradeCode,
                      @Param("userId") String userId,
                      @Param("id") Long id,
                      @Param("delta") long delta,
                      @Param("now") LocalDateTime now);

    /**
     * 原子升级（仅当当前等级 < 目标等级，带组件编码限定）
     * @return 1-成功，0-目标等级 <= 当前等级（并发冲突）
     */
    int upgradeLevel(@Param("businessCode") String businessCode,
                     @Param("gradeCode") String gradeCode,
                     @Param("userId") String userId,
                     @Param("id") Long id,
                     @Param("targetLevelId") int targetLevelId,
                     @Param("now") LocalDateTime now);

    /**
     * 原子重置等级到 1 级、经验清零（带组件编码限定）
     * @return 1-成功，0-记录不存在
     */
    int resetLevel(@Param("businessCode") String businessCode,
                   @Param("gradeCode") String gradeCode,
                   @Param("userId") String userId,
                   @Param("id") Long id,
                   @Param("now") LocalDateTime now);

    /**
     * 删除等级组件下的全部用户等级记录
     */
    int deleteByGradeCode(@Param("businessCode") String businessCode,
                          @Param("gradeCode") String gradeCode);
}
