package com.tothefor.goods.vo;

import com.tothefor.goods.enums.GoodsTypeEnum;
import com.tothefor.goods.entity.Goods;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 奖品定义查询出参对象，对外只返回 VO，隔离数据库实体的字段变更。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@AutoMapper(target = Goods.class)
public class GoodsVO implements Serializable {

    /**
     * 序列化版本号
     */
    private static final long serialVersionUID = 1L;

    /**
     * 自增主键
     */
    private Long id;

    /**
     * 业务编码（奖品归属的业务/项目）
     */
    private String businessCode;

    /**
     * 奖品编码，同一业务内全局唯一
     */
    private String goodsCode;

    /**
     * 奖品名称
     */
    private String goodsName;

    /**
     * 奖品类型，序列化为枚举名：POINTS/COUPON/PHYSICAL/VIRTUAL/THANKS
     */
    private GoodsTypeEnum goodsType;

    /**
     * 每次中奖发放数量（正整数，默认 1）
     */
    private Long goodsValue;

    /**
     * 奖品图标 URL
     */
    private String icon;

    /**
     * 未领取图标 URL
     */
    private String iconUnclaimed;

    /**
     * 已领取图标 URL
     */
    private String iconClaimed;

    /**
     * 待领取图标 URL
     */
    private String iconPending;

    /**
     * 奖品描述
     */
    private String description;

    /**
     * 状态：1-启用，0-禁用
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
