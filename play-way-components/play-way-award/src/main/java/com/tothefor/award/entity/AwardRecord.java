package com.tothefor.award.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.goods.enums.GoodsTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 发奖记录实体，记录一次发奖的奖品快照、规则编码、奖池编码、用户与发送状态，用于追溯与回滚
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@TableName("pw_award_record")
public class AwardRecord implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务编码 */
    @TableField("business_code")
    private String businessCode;

    /** 来源编码：发起本次发奖的组件/调用方编码（如等级组件编码；直接奖池发奖为 AWARD） */
    @TableField("source_code")
    private String sourceCode;

    /** 奖池规则编码（pw_award_rule.rule_code） */
    @TableField("rule_code")
    private String ruleCode;

    /** 奖池编码（pw_award_pool.pool_code） */
    @TableField("pool_code")
    private String poolCode;

    /** 奖品编码（pw_goods.goods_code） */
    @TableField("goods_code")
    private String goodsCode;

    /** 用户 ID */
    @TableField("user_id")
    private String userId;

    /** 奖品名称快照，防止奖品后续修改影响记录 */
    @TableField("prize_name")
    private String prizeName;

    /** 奖品类型快照 */
    @TableField("prize_type")
    private GoodsTypeEnum prizeType;

    /** 本次发放数量快照（来自 pw_goods.goods_value，默认 1） */
    @TableField("prize_value")
    private Long prizeValue;

    /** 发放状态：0-已中奖（待发放），1-已发放，2-发放失败，3-已补发 */
    @TableField("send_status")
    private Integer sendStatus;

    /** 发奖时间 */
    @TableField("send_time")
    private LocalDateTime sendTime;

    /** 创建时间 */
    @TableField("create_time")
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField("update_time")
    private LocalDateTime updateTime;
}
