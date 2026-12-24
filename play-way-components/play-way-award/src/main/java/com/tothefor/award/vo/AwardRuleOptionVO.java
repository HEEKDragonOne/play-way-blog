package com.tothefor.award.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 奖池规则候选项出参对象，用于等级奖励规则等下拉远程搜索
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
public class AwardRuleOptionVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 奖池规则编码 */
    private String ruleCode;

    /** 所属奖池编码 */
    private String poolCode;

    /** 所属奖池名称 */
    private String poolName;

    /** 引用的道具编码 */
    private String goodsCode;

    /** 引用的道具名称，道具不存在时回退为道具编码 */
    private String goodsName;
}
