package com.tothefor.award.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 奖池奖品规则实体，配置奖池内单个奖品的概率、库存、数量限制与保底抽奖次数；奖品内容通过 goodsCode 引用 goods 组件
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@TableName("pw_award_rule")
public class AwardRule implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 所属奖池编码，引用 pw_award_pool.pool_code */
    private String poolCode;

    /** 奖池规则编码，业务内唯一，由 BizCodeUtils.ruleCode 生成 */
    private String ruleCode;

    /** 奖品编码，引用 play-way-goods 的 pw_goods.goods_code */
    private String goodsCode;

    /** 中奖概率百分比（0~100），谢谢参与规则存 0 并由剩余概率动态计算 */
    private BigDecimal probability;

    /** 初始总库存，创建时写入后续不变，-1 表示不限 */
    private Integer stock;

    /** 剩余库存，扣减与补回的唯一目标，-1 表示不限 */
    private Integer remainStock;

    /** 数量限制维度：USER-每用户，RULE-该规则，GOODS-该奖品定义；null 表示不限制 */
    private String limitScope;

    /** 数量限制周期：TOTAL-累计，DAY-每天，WEEK-每周，MONTH-每月；null 表示不限制 */
    private String limitPeriod;

    /** 数量限制值，必须大于 0；null 表示不限制 */
    private Integer limitCount;

    /** 保底抽奖次数统计范围：ALL-全部参与用户累计，USER-每个用户累计；null 表示无保底 */
    private String guaranteeScope;

    /** 保底抽奖次数，必须大于 0；达到后本规则才按概率参与抽取；null 表示无保底 */
    private Integer guaranteeCount;

    /** 是否需要中奖用户手动领取：0-中奖即发，1-仅记待发、领取时再发放；系统兜底固定为 0 */
    private Integer needReceive;

    /** 状态：1-启用，0-禁用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
