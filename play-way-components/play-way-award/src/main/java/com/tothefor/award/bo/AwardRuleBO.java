package com.tothefor.award.bo;

import com.tothefor.award.entity.AwardRule;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 奖池奖品规则入参对象，描述中奖概率、库存、数量限制与保底抽奖次数，奖品内容由 goodsCode 引用
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@AutoMapper(target = AwardRule.class)
public class AwardRuleBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 更新时必填；创建时忽略 */
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 所属奖池编码，引用 pw_award_pool.pool_code，必填 */
    private String poolCode;

    /** 奖池规则编码，创建时为空则由后端生成（R 前缀十六进制） */
    private String ruleCode;

    /** 奖品编码，引用 play-way-goods 的 pw_goods.goods_code */
    private String goodsCode;

    /** 中奖概率百分比（0 < probability <= 100），同一奖池内用户规则概率之和不得超过 100 */
    private BigDecimal probability;

    /** 初始总库存，-1 表示不限；创建时写入 */
    private Integer stock;

    /** 数量限制维度：USER-每用户，RULE-该规则，GOODS-该奖品定义；不限制时留空 */
    private String limitScope;

    /** 数量限制周期：TOTAL-累计，DAY-每天，WEEK-每周，MONTH-每月；不限制时留空 */
    private String limitPeriod;

    /** 数量限制值，必须大于 0；不限制时留空 */
    private Integer limitCount;

    /** 更新时传 true 清空已有数量限制；创建时忽略 */
    private Boolean clearLimit;

    /** 保底抽奖次数统计范围：ALL-全部参与用户累计，USER-每个用户累计；无保底时留空 */
    private String guaranteeScope;

    /** 保底抽奖次数，必须大于 0；达到后本规则才按概率参与抽取；无保底时留空 */
    private Integer guaranteeCount;

    /** 更新时传 true 清空已有保底抽奖次数；创建时忽略 */
    private Boolean clearGuarantee;

    /** 是否需要中奖用户手动领取：0-中奖即发，1-仅记待发、领取时再发放；不传默认 0，系统兜底规则不可修改 */
    private Integer needReceive;

    /** 状态：1-启用，0-禁用 */
    private Integer status;
}
