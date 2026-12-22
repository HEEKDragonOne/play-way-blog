package com.tothefor.core.enums;

import lombok.Getter;

import java.util.Objects;
/** 通用是/否枚举，用于布尔语义字段的编码与展示 */
@Getter
public enum YesNoEnum {

    /**
     * 否，编码 0。
     */
    NO(0, "否"),

    /**
     * 是，编码 1。
     */
    YES(1, "是");

    /**
     * 布尔编码：0-否，1-是。
     */
    private final Integer code;
    /**
     * 编码描述，用于展示。
     */
    private final String desc;

    YesNoEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据编码查找枚举。
     *
     * @param code 编码：0-否，1-是；为 null 时不匹配
     * @return 匹配的枚举项；编码为 null 或无匹配项时返回 null
     */
    public static YesNoEnum of(Integer code) {
        if (!Objects.nonNull(code)) {
            return null;
        }
        for (YesNoEnum value : values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        return null;
    }
}
