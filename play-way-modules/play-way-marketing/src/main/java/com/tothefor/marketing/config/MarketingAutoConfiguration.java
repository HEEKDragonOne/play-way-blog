package com.tothefor.marketing.config;

import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/** 营销模块自动配置，统一扫描控制器、服务与 Mapper */
@Configuration
@ConditionalOnClass({SqlSessionFactory.class})
@MapperScan("com.tothefor.marketing.mapper")
@ComponentScan(basePackages = "com.tothefor.marketing")
public class MarketingAutoConfiguration {
}
