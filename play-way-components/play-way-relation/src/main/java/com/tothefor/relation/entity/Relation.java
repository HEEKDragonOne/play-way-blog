package com.tothefor.relation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 用户关联关系 */
@Data
@TableName("pw_relation")
public class Relation implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("business_code")
    private String businessCode;

    @TableField("relation_code")
    private String relationCode;

    @TableField("user_id")
    private String userId;

    @TableField("target_user_id")
    private String targetUserId;

    /** 1-有效，0-已解除 */
    @TableField("status")
    private Integer status;

    @TableField("remark")
    private String remark;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
