package com.tothefor.award.bo;

import com.tothefor.award.entity.AwardRule;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/** 奖池奖品规则入参对象 */
@Data
@AutoMapper(target = AwardRule.class)
public class AwardRuleBO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 更新时必填 */
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 所属奖池编码 */
    private String poolCode;

    /** 奖品编码 */
    private String goodsCode;

    /** 中奖概率百分比 */
    private BigDecimal probability;

    /** 初始总库存 */
    private Integer stock;

    /** 每次抽中该规则时发放的份数，默认 1 */
    private Integer sendQuantity;

    /** 数量限制维度：USER-每用户，RULE-该规则，GOODS-该奖品定义 */
    private String limitScope;

    /** 数量限制周期：TOTAL-累计，DAY-每天，WEEK-每周，MONTH-每月 */
    private String limitPeriod;

    /** 数量限制值 */
    private Integer limitCount;

    /** 更新时传 true 清空已有数量限制 */
    private Boolean clearLimit;

    /** 保底抽奖次数统计范围：ALL-全部参与用户累计，USER-每个用户累计 */
    private String guaranteeScope;

    /** 保底抽奖次数 */
    private Integer guaranteeCount;

    /** 更新时传 true 清空已有保底抽奖次数 */
    private Boolean clearGuarantee;

    /** 是否需要中奖用户手动领取：0-中奖即发，1-仅记待发、领取时再发放 */
    private Integer needReceive;

    /** 状态：1-启用，0-禁用 */
    private Integer status;
}
