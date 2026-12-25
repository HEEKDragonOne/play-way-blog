package com.tothefor.award.bo;

import com.tothefor.core.entity.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/** 发奖记录分页查询入参 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AwardRecordQueryBO extends PageParam {

    /** 业务编码 */
    private String businessCode;

    /** 奖池名称或奖池编码关键字 */
    private String poolKeyword;

    /** 来源编码 */
    private String sourceCode;

    /** 奖池规则编码 */
    private String ruleCode;

    /** 用户 ID */
    private String userId;

    /** 奖品编码 */
    private String goodsCode;

    /** 发放状态：0-已中奖 */
    private Integer sendStatus;

    /** 发奖时间起始 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startTime;

    /** 发奖时间截止 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endTime;
}
