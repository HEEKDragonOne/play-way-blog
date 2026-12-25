package com.tothefor.goods.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.goods.enums.GoodsTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 奖品定义实体 */
@Data
@TableName("pw_goods")
public class Goods implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    @TableId(type = IdType.AUTO)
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

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
