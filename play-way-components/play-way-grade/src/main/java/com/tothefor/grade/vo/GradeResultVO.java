package com.tothefor.grade.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户等级查询结果出参对象，聚合活动有效期、当前/下一/最高等级等上下文。
 * 该对象为查询结果聚合，无对应数据库实体。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
public class GradeResultVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 等级组件编码 */
    private String gradeCode;

    /** 等级活动开始时间 */
    private LocalDateTime startTime;

    /** 等级活动截止时间 */
    private LocalDateTime endTime;

    /** 本次提交经验值后是否触发了升级 */
    private boolean upgraded;

    /** 当前等级累计经验值 */
    private Long totalScore;

    /** 当前等级 ID */
    private Integer currentGradeId;

    /** 当前等级编码 */
    private String currentGradeCode;

    /** 当前等级名称 */
    private String currentGradeName;

    /** 当前等级对应的累计经验值门槛 */
    private Long currentGradeScore;

    /** 当前等级详细配置 */
    private GradeLevelVO currentGrade;

    /** 下一等级 ID，已到最高等级时为 null */
    private Integer nextGradeId;

    /** 下一等级编码 */
    private String nextGradeCode;

    /** 下一等级名称 */
    private String nextGradeName;

    /** 距下一等级还差的经验值 */
    private Long nextNeedScore;

    /** 下一等级累计经验值门槛 */
    private Long nextGradeScore;

    /** 下一等级详细配置 */
    private GradeLevelVO nextGrade;

    /** 最高等级 ID */
    private Integer maxGradeId;

    /** 最高等级编码 */
    private String maxGradeCode;

    /** 最高等级名称 */
    private String maxGradeName;

    /** 是否已达到最高等级 */
    private boolean atMaxGrade;
}
