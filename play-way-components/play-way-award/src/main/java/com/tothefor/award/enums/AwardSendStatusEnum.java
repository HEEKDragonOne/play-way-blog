package com.tothefor.award.enums;

import java.util.Objects;

/** 发奖记录发放状态枚举 */
public enum AwardSendStatusEnum {

    /** 已中奖 */
    PENDING(0, "已中奖（待发放）"),

    /** 已发放：中奖即发 */
    SENT(1, "已发放"),

    /** 发放失败：发放异常 */
    FAILED(2, "发放失败"),

    /** 已补发：发放失败后重新发放成功 */
    RESENT(3, "已补发");

    /** 状态值 */
    private final int value;
    /** 状态描述 */
    private final String desc;

    AwardSendStatusEnum(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public int getValue() {
        return value;
    }

    public String getDesc() {
        return desc;
    }

    /**
     * 按状态值解析枚举
     *
     * @param value 状态值
     */
    public static AwardSendStatusEnum of(Integer value) {
        if (!Objects.nonNull(value)) {
            return null;
        }
        for (AwardSendStatusEnum e : values()) {
            if (e.value == value) {
                return e;
            }
        }
        return null;
    }

    /**
     * 判断状态值是否属于有效中奖记录
     *
     * @param value 状态值
     */
    public static boolean isEffectiveWin(Integer value) {
        AwardSendStatusEnum status = of(value);
        return status == PENDING || status == SENT || status == RESENT;
    }
}
