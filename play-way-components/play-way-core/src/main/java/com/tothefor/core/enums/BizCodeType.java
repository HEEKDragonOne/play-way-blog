package com.tothefor.core.enums;

import lombok.Getter;

/** 业务编码场景，定义各场景编码的前缀与说明 */
@Getter
public enum BizCodeType {

    /** 业务编码：归属项目的全局标识 */
    PROJECT("P", "业务编码"),

    /** 道具编码 */
    GOODS("G", "道具编码"),

    /** 等级组件编码 */
    GRADE("L", "等级组件编码"),

    /** 奖池编码 */
    AWARD_POOL("A", "奖池编码"),

    /** 奖池规则编码 */
    AWARD_RULE("R", "奖池规则编码"),

    /** 发奖记录编码 */
    AWARD_RECORD("T", "发奖记录编码"),

    /** 关联组件编码 */
    RELATION("C", "关联组件编码");

    /** 编码前缀，用于区分场景 */
    private final String prefix;

    /** 场景说明 */
    private final String description;

    BizCodeType(String prefix, String description) {
        this.prefix = prefix;
        this.description = description;
    }
}
