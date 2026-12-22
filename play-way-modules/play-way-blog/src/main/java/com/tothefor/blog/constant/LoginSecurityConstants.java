package com.tothefor.blog.constant;

/** 登录安全状态常量：登录失败次数与账号锁定状态统一存放 Redis */
public final class LoginSecurityConstants {

    private LoginSecurityConstants() {
    }

    /** 登录失败次数 key 前缀，完整键为 prefix + ltUuid */
    public static final String LOGIN_FAIL_KEY = "blog:security:login:fail:";

    /** 账号锁定 key 前缀，完整键为 prefix + ltUuid，值为解锁时间戳（毫秒） */
    public static final String LOGIN_LOCK_KEY = "blog:security:login:lock:";
}
