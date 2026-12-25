package com.tothefor.award.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 奖池实体 */
@Data
@TableName("pw_award_pool")
public class AwardPool implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 奖池编码 */
    private String poolCode;

    /** 奖池名称 */
    private String poolName;

    /** 奖池开始时间 */
    private LocalDateTime startTime;

    /** 奖池结束时间 */
    private LocalDateTime endTime;

    /** 状态：1-启用，0-禁用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
