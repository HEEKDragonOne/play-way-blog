package com.tothefor.grade.bo;

import com.tothefor.grade.entity.GradeActivity;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 等级组件活动创建与更新入参对象
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@AutoMapper(target = GradeActivity.class)
public class GradeActivityBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 更新时必填；创建时忽略 */
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 等级组件编码，创建时为空则由后端生成（L 前缀十六进制） */
    private String gradeCode;

    /** 活动名称 */
    private String activityName;

    /** 活动开始时间 */
    private LocalDateTime startTime;

    /** 活动截止时间 */
    private LocalDateTime endTime;

    /** 状态：1-启用，0-禁用 */
    private Integer status;
}
