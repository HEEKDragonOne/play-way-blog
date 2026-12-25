package com.tothefor.award.vo;

import com.tothefor.award.entity.AwardRecord;
import com.tothefor.goods.enums.GoodsTypeEnum;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 发奖记录出参对象 */
@Data
@AutoMapper(target = AwardRecord.class)
public class AwardRecordVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 发奖记录 id */
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 来源编码：发起本次发奖的组件/调用方编码 */
    private String sourceCode;

    /** 奖池规则编码 */
    private String ruleCode;

    /** 奖池编码 */
    private String poolCode;

    /** 奖品编码 */
    private String goodsCode;

    /** 用户 ID */
    private String userId;

    /** 奖品名称快照 */
    private String prizeName;

    /** 奖品类型快照 */
    private GoodsTypeEnum prizeType;

    /** 本次发放数量快照 */
    private Long prizeValue;

    /** 发放状态：0-已中奖 */
    private Integer sendStatus;

    /** 发奖时间 */
    private LocalDateTime sendTime;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
