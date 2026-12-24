package com.tothefor.award.bo;

import com.tothefor.core.entity.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 发奖记录分页查询入参
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AwardRecordQueryBO extends PageParam {

    /** 业务编码（必填，由调用方固定） */
    private String businessCode;

    /** 奖池名称或奖池编码关键字 */
    private String poolKeyword;

    /** 来源编码 */
    private String sourceCode;

    /** 用户 ID */
    private String userId;

    /** 奖品编码 */
    private String goodsCode;

    /** 发放状态：0-已中奖（待发放），1-已发放，2-发放失败，3-已补发 */
    private Integer sendStatus;

    /** 发奖时间起始（含） */
    private LocalDateTime startTime;

    /** 发奖时间截止（不含） */
    private LocalDateTime endTime;
}
