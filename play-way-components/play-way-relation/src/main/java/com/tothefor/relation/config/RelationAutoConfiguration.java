package com.tothefor.relation.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/** 关联组件自动配置 */
@Configuration
@ComponentScan(basePackages = {
        "com.tothefor.relation.api",
        "com.tothefor.relation.service",
        "com.tothefor.relation.service.impl",
        "com.tothefor.relation.config",
        "com.tothefor.relation.bo",
        "com.tothefor.relation.vo",
        "com.tothefor.relation.entity"
})
@ConditionalOnProperty(prefix = "playway.datasource", name = "url", matchIfMissing = true)
@MapperScan("com.tothefor.relation.mapper")
public class RelationAutoConfiguration {
}
