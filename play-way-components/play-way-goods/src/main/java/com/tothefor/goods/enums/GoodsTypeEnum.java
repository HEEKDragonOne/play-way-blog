package com.tothefor.goods.enums;

import lombok.Getter;

import java.util.Objects;

/** 道具类型枚举，对应 pw_goods.goods_type；数据库持久化值为枚举名（如 POINTS） */
@Getter
public enum GoodsTypeEnum {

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
     * 谢谢参与，不发放实际权益（奖池系统内置兜底，无需配置道具）。
     */
    THANKS(5, "谢谢参与");

    /**
     * 类型编码，供业务侧数字编码使用（非数据库持久化值）。
     */
    private final Integer code;
    /**
     * 类型描述，用于展示。
     */
    private final String desc;

    GoodsTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据类型编码查找枚举。
     *
     * @param code 类型编码，为 null 时不匹配
     * @return 匹配的枚举项；编码为 null 或无匹配项时返回 null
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
     * 根据数据库持久化值（枚举名）查找枚举，不抛异常。
     *
     * @param name 枚举名，如 POINTS，为 null 或不匹配时返回 null
     * @return 匹配的枚举项，或 null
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
