package com.tothefor.goods.enums;

import com.baomidou.mybatisplus.annotation.IEnum;
import lombok.Getter;

import java.util.Objects;

/**
 * 道具流水变动类型枚举，数据库持久化值为枚举名（ACQUIRE / CONSUME）。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Getter
public enum GoodsChangeTypeEnum implements IEnum<String> {

    /** 获取道具 */
    ACQUIRE("获取"),

    /** 消耗道具 */
    CONSUME("消耗");

    /** 展示描述 */
    private final String desc;

    GoodsChangeTypeEnum(String desc) {
        this.desc = desc;
    }

    @Override
    public String getValue() {
        return name();
    }

    /**
     * 根据数据库持久化值查找枚举，不抛异常。
     *
     * @param name 枚举名，如 ACQUIRE、CONSUME
     * @return 匹配的枚举项，或 null
     */
    public static GoodsChangeTypeEnum ofName(String name) {
        if (Objects.isNull(name)) {
            return null;
        }
        for (GoodsChangeTypeEnum value : values()) {
            if (value.name().equals(name)) {
                return value;
            }
        }
        return null;
    }
}
