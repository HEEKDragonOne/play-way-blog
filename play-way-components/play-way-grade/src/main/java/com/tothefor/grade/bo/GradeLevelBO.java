package com.tothefor.grade.bo;

import com.tothefor.grade.entity.GradeLevel;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;

/** 等级项创建与更新入参对象 */
@Data
@AutoMapper(target = GradeLevel.class)
public class GradeLevelBO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 更新时必填 */
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 等级组件编码 */
    private String gradeCode;

    /** 等级 ID */
    private Integer levelId;

    /** 等级编码 */
    private String levelCode;

    /** 等级名称 */
    private String levelName;

    /** 升至该等级所需累计经验值 */
    private Long requiredScore;

    /** 升级发奖奖池编码 */
    private String awardPoolCode;
}
