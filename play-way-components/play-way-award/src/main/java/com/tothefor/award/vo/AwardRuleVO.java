package com.tothefor.award.vo;

import com.tothefor.award.entity.AwardRule;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 奖池奖品规则出参对象 */
@Data
@AutoMapper(target = AwardRule.class)
public class AwardRuleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 规则 id */
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 所属奖池编码 */
    private String poolCode;

    /** 奖池规则编码 */
    private String ruleCode;

    /** 引用的奖品编码 */
    private String goodsCode;

    /** 引用的道具类型 */
    private String goodsType;

    /** 是否为系统默认「谢谢参与」兜底规则 */
    private Boolean fallback;

    /** 中奖概率百分比 */
    private BigDecimal probability;

    /** 初始总库存 */
    private Integer stock;

    /** 剩余库存 */
    private Integer remainStock;

    /** 每次抽中该规则时发放的份数 */
    private Integer sendQuantity;

    /** 数量限制维度：USER-每用户，RULE-该规则，GOODS-该奖品定义 */
    private String limitScope;

    /** 数量限制周期：TOTAL-累计，DAY-每天，WEEK-每周，MONTH-每月 */
    private String limitPeriod;

    /** 数量限制值 */
    private Integer limitCount;

    /** 保底抽奖次数统计范围：ALL-全部参与用户累计，USER-每个用户累计 */
    private String guaranteeScope;

    /** 保底抽奖次数 */
    private Integer guaranteeCount;

    /** 是否需要中奖用户手动领取：0-中奖即发，1-仅记待发、领取时再发放 */
    private Integer needReceive;

    /** 状态：1-启用，0-禁用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
