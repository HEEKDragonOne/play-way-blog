package com.tothefor.transaction.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 编程式事务模块自动配置，扫描事务 API 实现。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Configuration
@ConditionalOnClass(PlatformTransactionManager.class)
@ComponentScan(basePackages = "com.tothefor.transaction.api")
public class TransactionAutoConfiguration {
}
