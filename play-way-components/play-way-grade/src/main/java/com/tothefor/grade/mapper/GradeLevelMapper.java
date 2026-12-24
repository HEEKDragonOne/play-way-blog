package com.tothefor.grade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.grade.entity.GradeLevel;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 等级项 Mapper，所有读写均以 business_code + grade_code 定位组件
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface GradeLevelMapper extends BaseMapper<GradeLevel> {

    /**
     * 按业务编码查询所有等级项（按 level_id 升序）
     */
    List<GradeLevel> selectByBusinessCode(@Param("businessCode") String businessCode);

    /**
     * 按业务编码与等级组件编码查询等级项（按 level_id 升序）
     */
    List<GradeLevel> selectByBusinessCodeAndGradeCode(@Param("businessCode") String businessCode,
                                                      @Param("gradeCode") String gradeCode);

    /**
     * 按等级组件查最高等级
     */
    GradeLevel selectMaxLevelByGradeCode(@Param("businessCode") String businessCode,
                                         @Param("gradeCode") String gradeCode);

    /**
     * 查询组件下指定等级 ID 是否已存在
     */
    GradeLevel selectByLevelId(@Param("businessCode") String businessCode,
                               @Param("gradeCode") String gradeCode,
                               @Param("levelId") Integer levelId);

    /**
     * 统计组件下等级项数量
     */
    long countByGradeCode(@Param("businessCode") String businessCode,
                          @Param("gradeCode") String gradeCode);

    /**
     * 按业务编码 + 组件编码 + 等级 ID + 主键更新等级项
     */
    int updateLevel(@Param("businessCode") String businessCode,
                    @Param("gradeCode") String gradeCode,
                    @Param("levelId") Integer levelId,
                    @Param("levelIdPk") Long levelIdPk,
                    @Param("levelCode") String levelCode,
                    @Param("levelName") String levelName,
                    @Param("requiredScore") Long requiredScore,
                    @Param("awardRuleCode") String awardRuleCode,
                    @Param("now") LocalDateTime now);

    /**
     * 按业务编码 + 组件编码 + 等级 ID + 主键删除等级项
     */
    int deleteLevel(@Param("businessCode") String businessCode,
                    @Param("gradeCode") String gradeCode,
                    @Param("levelId") Integer levelId,
                    @Param("levelIdPk") Long levelIdPk);

    /**
     * 删除组件下的全部等级项
     */
    int deleteByGradeCode(@Param("businessCode") String businessCode,
                          @Param("gradeCode") String gradeCode);
}
