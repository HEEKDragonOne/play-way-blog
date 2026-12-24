package com.tothefor.grade.bo;

import com.tothefor.grade.entity.GradeLevel;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;

/**
 * 等级项创建与更新入参对象
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@AutoMapper(target = GradeLevel.class)
public class GradeLevelBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 更新时必填；创建时忽略 */
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 等级组件编码 */
    private String gradeCode;

    /** 等级 ID，从 1 开始递增，1 为最低级；创建后不可修改 */
    private Integer levelId;

    /** 等级编码（如 L1、Bronze） */
    private String levelCode;

    /** 等级名称 */
    private String levelName;

    /** 升至该等级所需累计经验值 */
    private Long requiredScore;

    /** 奖池规则编码（对应 pw_award_rule.rule_code；有值表示升级发奖，为空表示不发奖） */
    private String awardRuleCode;
}
