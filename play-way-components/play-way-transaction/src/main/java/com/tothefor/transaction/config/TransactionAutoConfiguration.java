package com.tothefor.transaction.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 编程式事务模块自动配置，在存在事务管理器时扫描事务 API 实现。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@AutoConfiguration(after = DataSourceTransactionManagerAutoConfiguration.class)
@ConditionalOnBean(PlatformTransactionManager.class)
@ComponentScan(basePackages = "com.tothefor.transaction.api")
public class TransactionAutoConfiguration {
}
