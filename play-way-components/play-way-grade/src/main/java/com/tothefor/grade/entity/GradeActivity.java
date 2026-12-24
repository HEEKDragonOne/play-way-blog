package com.tothefor.grade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 等级组件活动配置
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@TableName("pw_grade_activity")
public class GradeActivity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键自增 ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 业务编码，唯一
     */
    @TableField("business_code")
    private String businessCode;

    /**
     * 等级组件编码（与业务编码共同定位等级组件）
     */
    @TableField("grade_code")
    private String gradeCode;

    /**
     * 活动名称
     */
    @TableField("activity_name")
    private String activityName;

    /**
     * 活动开始时间（组件类活动，直接指定截止时间）
     */
    @TableField("start_time")
    private LocalDateTime startTime;

    /**
     * 活动截止时间
     */
    @TableField("end_time")
    private LocalDateTime endTime;

    /**
     * 状态（0-禁用，1-启用）
     */
    @TableField("status")
    private Integer status;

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
