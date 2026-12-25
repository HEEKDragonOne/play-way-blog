package com.tothefor.award.bo;

import com.tothefor.award.entity.AwardPool;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 奖池创建与更新入参对象 */
@Data
@AutoMapper(target = AwardPool.class)
public class AwardPoolBO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 更新时必填 */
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
}
