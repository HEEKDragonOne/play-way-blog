package com.tothefor.core.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** XSS 过滤配置属性 */
@Data
@ConfigurationProperties(prefix = "xss")
public class XssProperties {

    /** 过滤开关，值为 true 时注册 XSS 过滤器 */
    private String enabled;

    /** 排除链接（多个用逗号分隔） */
    private String excludes;

    /** 匹配链接 */
    private String urlPatterns;

}
