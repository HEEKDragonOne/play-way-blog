package com.tothefor.grade.vo;

import com.tothefor.award.vo.AwardRecordVO;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 用户等级查询结果出参对象 */
@Data
public class GradeResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 等级组件编码 */
    private String gradeCode;

    /** 等级活动开始时间 */
    private LocalDateTime startTime;

    /** 等级活动截止时间 */
    private LocalDateTime endTime;

    /** 本次提交经验值后是否触发了升级 */
    private boolean upgraded;

    /** 升级成功后按目标等级奖池发放的奖励记录，未升级或未配置发奖时为 null */
    private AwardRecordVO upgradeAward;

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

    /** 下一等级 ID */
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
