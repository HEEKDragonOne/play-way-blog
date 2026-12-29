package com.tothefor.grade.vo;

import com.tothefor.grade.entity.GradeActivity;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 等级活动出参对象 */
@Data
@AutoMapper(target = GradeActivity.class)
public class GradeActivityVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 等级组件编码 */
    private String gradeCode;

    /** 活动名称 */
    private String activityName;

    /** 活动介绍（Markdown 源码） */
    private String description;

    /** 活动开始时间 */
    private LocalDateTime startTime;

    /** 活动截止时间 */
    private LocalDateTime endTime;

    /** 状态：0-禁用，1-启用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
