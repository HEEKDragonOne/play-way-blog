package com.tothefor.award.vo;

import com.tothefor.award.entity.AwardPool;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 奖池出参对象
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@AutoMapper(target = AwardPool.class)
public class AwardPoolVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 奖池 id */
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
