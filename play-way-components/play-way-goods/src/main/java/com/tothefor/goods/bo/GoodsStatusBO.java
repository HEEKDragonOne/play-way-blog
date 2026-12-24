package com.tothefor.goods.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 奖品定义状态切换入参对象，承载奖品主键与目标状态。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
public class GoodsStatusBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 业务编码，传入时仅允许切换该业务下的奖品状态 */
    private String businessCode;

    /** 奖品定义主键，指定要切换状态的奖品 */
    private Long id;

    /** 目标状态：1-启用，0-禁用 */
    private Integer status;
}
