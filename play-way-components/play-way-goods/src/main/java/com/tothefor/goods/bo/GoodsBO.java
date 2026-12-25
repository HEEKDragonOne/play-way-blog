package com.tothefor.goods.bo;

import com.tothefor.goods.enums.GoodsTypeEnum;
import com.tothefor.goods.entity.Goods;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;

/** 奖品定义创建/更新入参对象 */
@Data
@AutoMapper(target = Goods.class)
public class GoodsBO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 奖品定义主键 */
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 奖品编码 */
    private String goodsCode;

    /** 奖品名称 */
    private String goodsName;

    /** 奖品类型 */
    private GoodsTypeEnum goodsType;

    /** 每次中奖发放数量 */
    private Long goodsValue;

    /** 奖品图标 URL */
    private String icon;

    /** 未领取图标 URL */
    private String iconUnclaimed;

    /** 已领取图标 URL */
    private String iconClaimed;

    /** 待领取图标 URL */
    private String iconPending;

    /** 奖品描述 */
    private String description;

    /** 状态：1-启用，0-禁用 */
    private Integer status;
}
