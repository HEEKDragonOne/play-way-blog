package com.tothefor.grade.vo;

import com.tothefor.grade.entity.GradeActivity;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 等级活动出参对象，只对外暴露活动配置字段，隔离数据库实体。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@AutoMapper(target = GradeActivity.class)
public class GradeActivityVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 业务编码，唯一 */
    private String businessCode;

    /** 等级组件编码 */
    private String gradeCode;

    /** 活动名称 */
    private String activityName;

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
