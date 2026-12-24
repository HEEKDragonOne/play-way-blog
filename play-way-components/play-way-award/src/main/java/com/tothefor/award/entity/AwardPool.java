package com.tothefor.award.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 奖池实体，定义奖池的时间窗与启停状态；所有发奖均按奖池概率进行
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@TableName("pw_award_pool")
public class AwardPool implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 奖池编码，业务内唯一 */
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
