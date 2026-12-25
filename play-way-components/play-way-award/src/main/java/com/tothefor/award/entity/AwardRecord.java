package com.tothefor.award.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.goods.enums.GoodsTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 发奖记录实体 */
@Data
@TableName("pw_award_record")
public class AwardRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务编码 */
    @TableField("business_code")
    private String businessCode;

    /** 来源编码：发起本次发奖的组件/调用方编码 */
    @TableField("source_code")
    private String sourceCode;

    /** 奖池规则编码 */
    @TableField("rule_code")
    private String ruleCode;

    /** 奖池编码 */
    @TableField("pool_code")
    private String poolCode;

    /** 奖品编码 */
    @TableField("goods_code")
    private String goodsCode;

    /** 用户 ID */
    @TableField("user_id")
    private String userId;

    /** 奖品名称快照 */
    @TableField("prize_name")
    private String prizeName;

    /** 奖品类型快照 */
    @TableField("prize_type")
    private GoodsTypeEnum prizeType;

    /** 本次发放数量快照 */
    @TableField("prize_value")
    private Long prizeValue;

    /** 发放状态：0-已中奖 */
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
