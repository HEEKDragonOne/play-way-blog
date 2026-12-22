package com.tothefor.admin.config;

import com.p6spy.engine.spy.P6DataSource;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/** P6Spy SQL 性能分析配置 */
@Configuration
public class P6SpyConfig {

    /**
     * 注册数据源包装器：将原始 DataSource 包装为 P6DataSource，拦截并记录 SQL 与执行耗时。
     * 声明为 static 方法，保证 BeanPostProcessor 在其它 bean 初始化之前就绪。
     *
     * @return 数据源包装器
     */
    @Bean
    @ConditionalOnProperty(name = "p6spy", havingValue = "true")
    public static BeanPostProcessor p6SpyDataSourcePostProcessor() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                if (bean instanceof DataSource && !(bean instanceof P6DataSource)) {
                    return new P6DataSource((DataSource) bean);
                }
                return bean;
            }
        };
    }
}
