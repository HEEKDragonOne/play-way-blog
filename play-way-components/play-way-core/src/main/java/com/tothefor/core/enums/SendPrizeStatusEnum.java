package com.tothefor.core.enums;

import lombok.Getter;

import java.util.Objects;
/** 发奖状态枚举，标识一次发奖流程所处的阶段 */
@Getter
public enum SendPrizeStatusEnum {

    /**
     * 待发放，已进入发奖队列但尚未执行。
     */
    PENDING(0, "待发放"),

    /**
     * 发放中，正在调用下游发奖接口。
     */
    PROCESSING(1, "发放中"),

    /**
     * 发放成功，权益已到账。
     */
    SUCCESS(2, "发放成功"),

    /**
     * 发放失败，需根据失败原因补偿或重试。
     */
    FAILED(3, "发放失败");

    /**
     * 状态编码，持久化到数据库的值。
     */
    private final Integer code;
    /**
     * 状态描述，用于展示。
     */
    private final String desc;

    SendPrizeStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据状态编码查找枚举。
     *
     * @param code 状态编码，为 null 时不匹配
     * @return 匹配的枚举项；编码为 null 或无匹配项时返回 null
     */
    public static SendPrizeStatusEnum of(Integer code) {
        if (!Objects.nonNull(code)) {
            return null;
        }
        for (SendPrizeStatusEnum value : values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        return null;
    }
}
