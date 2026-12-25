package com.tothefor.goods.vo;

import lombok.Data;

import java.io.Serializable;

/** 道具发放与消耗统计出参对象 */
@Data
public class GoodsIssueStatsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 奖品编码 */
    private String goodsCode;

    /** 奖品名称 */
    private String goodsName;

    /** 发放笔数 */
    private Long acquireCount = 0L;

    /** 已发放/获取总量 */
    private Long acquireQuantity = 0L;

    /** 已消耗总量 */
    private Long consumeQuantity = 0L;

    /** 净数量 */
    private Long netQuantity = 0L;
}
