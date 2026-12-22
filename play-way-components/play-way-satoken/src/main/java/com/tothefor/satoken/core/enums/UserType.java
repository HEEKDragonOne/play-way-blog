package com.tothefor.satoken.core.enums;

import cn.hutool.core.util.StrUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 用户类型（设备端类型），针对多套用户体系 */
@Getter
@AllArgsConstructor
public enum UserType {

    /** PC 端（后台管理用户） */
    SYS_USER("sys_user"),

    /** 博客前台读者用户 */
    WEB_USER("web_user"),

    /** APP 端 */
    APP_USER("app_user"),

    /** 微信公众号端 */
    WX_GZH("weixin_gzh");

    private final String userType;

    public static UserType getUserType(String str) {
        for (UserType value : values()) {
            if (StrUtil.contains(str, value.getUserType())) {
                return value;
            }
        }
        throw new IllegalArgumentException("'UserType' not found By " + str);
    }
}
