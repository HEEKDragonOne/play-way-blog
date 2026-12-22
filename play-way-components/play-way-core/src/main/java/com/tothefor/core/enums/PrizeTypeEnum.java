package com.tothefor.core.enums;

import lombok.Getter;

import java.util.Objects;
/** 奖品类型枚举，标识奖品的具体形态 */
@Getter
public enum PrizeTypeEnum {

    /**
     * 积分类型奖品。
     */
    POINTS(1, "积分"),

    /**
     * 优惠券类型奖品。
     */
    COUPON(2, "优惠券"),

    /**
     * 实物类型奖品。
     */
    PHYSICAL(3, "实物奖品"),

    /**
     * 虚拟类型奖品，如会员、虚拟道具等。
     */
    VIRTUAL(4, "虚拟奖品"),

    /**
     * 感谢奖（谢谢参与），不发放实际权益。
     */
    THANKS(5, "感谢奖");

    /**
     * 类型编码，持久化到数据库的值。
     */
    private final Integer code;
    /**
     * 类型描述，用于展示。
     */
    private final String desc;

    PrizeTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据类型编码查找枚举。
     *
     * @param code 类型编码，为 null 时不匹配
     * @return 匹配的枚举项；编码为 null 或无匹配项时返回 null
     */
    public static PrizeTypeEnum of(Integer code) {
        if (!Objects.nonNull(code)) {
            return null;
        }
        for (PrizeTypeEnum value : values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        return null;
    }
}
