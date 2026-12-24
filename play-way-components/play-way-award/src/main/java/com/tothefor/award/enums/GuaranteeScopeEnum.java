package com.tothefor.award.enums;

import java.util.Objects;

/**
 * 保底抽奖次数统计范围枚举，决定按全部参与用户累计还是按每个用户累计统计抽奖次数
 *
 * @author DragonOne
 * @since 1.0.0
 */
public enum GuaranteeScopeEnum {

    /** 全部参与用户累计：奖池内所有用户成功抽奖次数之和达到设定值后，规则才按概率参与抽取 */
    ALL("ALL", "全部参与用户累计"),

    /** 每个用户累计：单个用户在本奖池成功抽奖次数达到设定值后，规则才对该用户按概率参与抽取 */
    USER("USER", "每个用户累计");

    /** 统计范围编码 */
    private final String code;
    /** 统计范围描述 */
    private final String desc;

    GuaranteeScopeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 获取统计范围编码
     *
     * @return 统计范围编码，ALL/USER 之一
     */
    public String getCode() {
        return code;
    }

    /**
     * 获取统计范围描述
     *
     * @return 统计范围描述
     */
    public String getDesc() {
        return desc;
    }

    /**
     * 按编码解析统计范围，忽略大小写与首尾空格
     *
     * @param code 统计范围编码
     * @return 匹配的枚举，编码非法或为 null 时返回 null
     */
    public static GuaranteeScopeEnum of(String code) {
        if (!Objects.nonNull(code)) {
            return null;
        }
        for (GuaranteeScopeEnum e : values()) {
            if (e.code.equalsIgnoreCase(code.trim())) {
                return e;
            }
        }
        return null;
    }

    /**
     * 判断编码是否为合法的统计范围
     *
     * @param code 统计范围编码
     * @return 合法返回 true，否则返回 false
     */
    public static boolean isValid(String code) {
        return Objects.nonNull(of(code));
    }
}
