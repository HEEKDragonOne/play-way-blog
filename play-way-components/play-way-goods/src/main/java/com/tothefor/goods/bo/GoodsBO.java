package com.tothefor.goods.bo;

import com.tothefor.goods.enums.GoodsTypeEnum;
import com.tothefor.goods.entity.Goods;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;

/**
 * 奖品定义创建/更新入参对象，对外以 BO 承载入参，不直接暴露数据库实体。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@AutoMapper(target = Goods.class)
public class GoodsBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 奖品定义主键，更新时必填，创建时忽略 */
    private Long id;

    /** 业务编码（奖品归属的业务/项目），必填，不能为空 */
    private String businessCode;

    /** 奖品编码，由后端生成（G 前缀 + 8 位十六进制），入参中的值不生效 */
    private String goodsCode;

    /** 奖品名称，不能为空 */
    private String goodsName;

    /** 奖品类型，创建时必填，持久化值为枚举名：POINTS/COUPON/PHYSICAL/VIRTUAL/THANKS */
    private GoodsTypeEnum goodsType;

    /** 每次中奖发放数量（正整数，默认 1） */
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

    /** 状态：1-启用，0-禁用；创建时为空默认为启用 */
    private Integer status;
}
