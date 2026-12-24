package com.tothefor.goods.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 道具发放与消耗统计出参对象，按奖品编码汇总单张记录表中的获取/消耗数量。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
public class GoodsIssueStatsVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 奖品编码 */
    private String goodsCode;

    /** 奖品名称 */
    private String goodsName;

    /** 发放笔数（ACQUIRE 记录行数） */
    private Long acquireCount = 0L;

    /** 已发放/获取总量（ACQUIRE 数量之和） */
    private Long acquireQuantity = 0L;

    /** 已消耗总量（CONSUME 数量之和） */
    private Long consumeQuantity = 0L;

    /** 净数量（获取 - 消耗） */
    private Long netQuantity = 0L;
}
