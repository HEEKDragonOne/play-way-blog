package com.tothefor.sensitive.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/** 敏感词组件自动配置 */
@Configuration
@ComponentScan(basePackages = "com.tothefor.sensitive.core")
public class SensitiveAutoConfiguration {
}
