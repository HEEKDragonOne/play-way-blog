package com.tothefor.award.vo;

import lombok.Data;

import java.io.Serializable;

/** 奖池规则候选项出参对象 */
@Data
public class AwardRuleOptionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 奖池规则编码 */
    private String ruleCode;

    /** 所属奖池编码 */
    private String poolCode;

    /** 所属奖池名称 */
    private String poolName;

    /** 引用的道具编码 */
    private String goodsCode;

    /** 引用的道具名称 */
    private String goodsName;
}
