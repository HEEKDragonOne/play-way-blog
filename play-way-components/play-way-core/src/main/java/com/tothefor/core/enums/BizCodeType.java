package com.tothefor.core.enums;

import lombok.Getter;

/** 业务编码场景，定义各场景编码的前缀与说明 */
@Getter
public enum BizCodeType {

    /** 业务编码：归属项目的全局标识 */
    PROJECT("P", "业务编码"),

    /** 道具编码 */
    GOODS("G", "道具编码"),

    /** 发奖方案编码 */
    AWARD_PLAN("A", "发奖方案编码"),

    /** 发奖配置项编码 */
    PRIZE("R", "发奖配置项编码"),

    /** 发奖记录编码 */
    PRIZE_RECORD("T", "发奖记录编码");

    /** 编码前缀，用于区分场景 */
    private final String prefix;

    /** 场景说明 */
    private final String description;

    BizCodeType(String prefix, String description) {
        this.prefix = prefix;
        this.description = description;
    }
}
