package com.tothefor.award.enums;

import java.util.Objects;

/** 发奖限制维度枚举 */
public enum LimitScopeEnum {

    /** 每用户：统计该用户在本规则上的领取数量 */
    USER("USER", "每用户"),

    /** 该规则：统计规则整体发放数量 */
    RULE("RULE", "该奖池规则"),

    /** 该奖品定义：统计奖品定义在业务内的发放数量 */
    GOODS("GOODS", "该奖品定义");

    /** 限制维度编码 */
    private final String code;
    /** 限制维度描述 */
    private final String desc;

    LimitScopeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /** 获取限制维度编码 */
    public String getCode() {
        return code;
    }

    /** 获取限制维度描述 */
    public String getDesc() {
        return desc;
    }

    /**
     * 按编码解析限制维度
     *
     * @param code 维度编码
     */
    public static LimitScopeEnum of(String code) {
        if (!Objects.nonNull(code)) {
            return null;
        }
        for (LimitScopeEnum e : values()) {
            if (e.code.equalsIgnoreCase(code.trim())) {
                return e;
            }
        }
        return null;
    }

    /**
     * 判断编码是否为合法的限制维度
     *
     * @param code 维度编码
     */
    public static boolean isValid(String code) {
        return Objects.nonNull(of(code));
    }
}
