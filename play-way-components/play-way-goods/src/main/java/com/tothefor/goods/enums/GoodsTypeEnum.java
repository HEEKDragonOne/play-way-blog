package com.tothefor.goods.enums;

import lombok.Getter;

import java.util.Objects;

/** 道具类型枚举 */
@Getter
public enum GoodsTypeEnum {

    /** 积分类型奖品 */
    POINTS(1, "积分"),

    /** 优惠券类型奖品 */
    COUPON(2, "优惠券"),

    /** 实物类型奖品 */
    PHYSICAL(3, "实物奖品"),

    /** 虚拟类型奖品，如会员、虚拟道具等 */
    VIRTUAL(4, "虚拟奖品"),

    /** 谢谢参与，不发放实际权益 */
    THANKS(5, "谢谢参与");

    /** 类型编码，供业务侧数字编码使用 */
    private final Integer code;
    /** 类型描述 */
    private final String desc;

    GoodsTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据类型编码查找枚举
     *
     * @param code 类型编码，为 null 时不匹配
     */
    public static GoodsTypeEnum of(Integer code) {
        if (!Objects.nonNull(code)) {
            return null;
        }
        for (GoodsTypeEnum value : values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        return null;
    }

    /**
     * 根据数据库持久化值查找枚举
     *
     * @param name 枚举名，如 POINTS，为 null 或不匹配时返回 null
     */
    public static GoodsTypeEnum ofName(String name) {
        if (Objects.isNull(name)) {
            return null;
        }
        for (GoodsTypeEnum value : values()) {
            if (value.name().equals(name)) {
                return value;
            }
        }
        return null;
    }
}
