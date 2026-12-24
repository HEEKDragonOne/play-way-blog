package com.tothefor.goods.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.goods.enums.GoodsTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 奖品定义实体，对应数据库表 pw_goods，只描述奖品是什么，不含库存与发奖规则。
 * 概率、库存与数量限制由发奖组件的 AwardRule 负责。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@TableName("pw_goods")
public class Goods implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务编码（奖品归属的业务/项目），必填，不能为空 */
    private String businessCode;

    /** 奖品编码，同一业务内唯一 */
    private String goodsCode;

    /** 奖品名称 */
    private String goodsName;

    /** 奖品类型，持久化值为枚举名：POINTS/COUPON/PHYSICAL/VIRTUAL/THANKS */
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

    /** 状态：1-启用，0-禁用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
