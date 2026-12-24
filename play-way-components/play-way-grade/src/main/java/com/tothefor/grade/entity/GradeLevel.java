package com.tothefor.grade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 等级项配置（每个活动下的等级阶梯）
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@TableName("pw_grade_level")
public class GradeLevel implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键自增 ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 业务编码
     */
    @TableField("business_code")
    private String businessCode;

    /**
     * 等级组件编码（与业务编码共同定位等级组件）
     */
    @TableField("grade_code")
    private String gradeCode;

    /**
     * 等级序号，从 1 开始，业务内按该值比较等级高低
     */
    @TableField("level_id")
    private Integer levelId;

    /**
     * 等级编码
     */
    @TableField("level_code")
    private String levelCode;

    /**
     * 等级名称
     */
    @TableField("level_name")
    private String levelName;

    /**
     * 达到该等级所需的累计经验值
     */
    @TableField("required_score")
    private Long requiredScore;

    /**
     * 奖池规则编码（对应 pw_award_rule.rule_code；有值表示升级发奖，为空表示不发奖）
     */
    @TableField("award_rule_code")
    private String awardRuleCode;

    /**
     * 创建时间
     */
    @TableField("create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField("update_time")
    private LocalDateTime updateTime;
}
