package com.tothefor.grade.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户等级记录（一个用户在一个活动下只有一条）
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@TableName("pw_grade_user")
public class GradeUser implements Serializable {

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
     * 用户 ID
     */
    @TableField("user_id")
    private String userId;

    /**
     * 当前等级 ID（最低为 1）
     */
    @TableField("current_level_id")
    private Integer currentLevelId;

    /**
     * 累计经验值
     */
    @TableField("total_score")
    private Long totalScore;

    /**
     * 最近一次提交经验值时间
     */
    @TableField("last_score_time")
    private LocalDateTime lastScoreTime;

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
