package com.tothefor.blog.pojo.vo;

import lombok.Data;

/** 用户等级与经验进度信息 */
@Data
public class UserGradeVO {

    /** 当前等级 ID */
    private Integer levelId;

    /** 当前等级编码 */
    private String levelCode;

    /** 当前等级名称 */
    private String levelName;

    /** 累计经验值 */
    private Long totalScore;

    /** 当前等级经验门槛 */
    private Long currentLevelScore;

    /** 下一等级经验门槛 */
    private Long nextLevelScore;

    /** 距下一等级还差的经验值 */
    private Long nextNeedScore;

    /** 最高等级 ID */
    private Integer maxLevelId;

    /** 最高等级名称 */
    private String maxLevelName;

    /** 是否已达到最高等级 */
    private boolean atMaxGrade;

    /** 当前等级内的经验进度百分比（0~100） */
    private Integer progressPercent;
}
