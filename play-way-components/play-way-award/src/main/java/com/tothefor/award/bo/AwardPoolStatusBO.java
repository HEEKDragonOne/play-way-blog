package com.tothefor.award.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 奖池启用与禁用切换入参对象
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
public class AwardPoolStatusBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 奖池 id */
    private Long poolId;

    /** 目标状态：1-启用，0-禁用 */
    private Integer status;
}
