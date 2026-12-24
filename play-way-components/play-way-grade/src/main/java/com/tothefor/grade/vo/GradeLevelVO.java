package com.tothefor.grade.vo;

import com.tothefor.grade.entity.GradeLevel;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 等级项出参对象，只对外暴露等级配置字段，隔离数据库实体。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@AutoMapper(target = GradeLevel.class)
public class GradeLevelVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 等级组件编码 */
    private String gradeCode;

    /** 等级 ID，活动内唯一 */
    private Integer levelId;

    /** 等级编码 */
    private String levelCode;

    /** 等级名称 */
    private String levelName;

    /** 达到该等级所需的累计经验值 */
    private Long requiredScore;

    /** 奖池规则编码（有值表示升级发奖，为空表示不发奖） */
    private String awardRuleCode;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
