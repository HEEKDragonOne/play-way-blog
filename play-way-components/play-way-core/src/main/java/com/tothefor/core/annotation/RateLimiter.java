package com.tothefor.core.annotation;

import com.tothefor.core.enums.LimitType;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 限流注解 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimiter {

    /**
     * 限流 key，支持使用 Spring EL 表达式动态获取方法参数值，如 {@code #code.id}、{@code #{#code}}。
     */
    String key() default "";

    /**
     * 限流时间窗口，单位秒。
     */
    int time() default 60;

    /**
     * 限流次数。
     */
    int count() default 100;

    /**
     * 限流类型。
     */
    LimitType limitType() default LimitType.DEFAULT;

    /**
     * 提示消息，支持国际化格式 {@code {code}}。
     */
    String message() default "{rate.limiter.message}";
}
