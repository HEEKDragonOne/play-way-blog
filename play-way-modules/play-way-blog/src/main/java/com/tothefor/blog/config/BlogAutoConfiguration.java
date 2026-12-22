package com.tothefor.blog.config;

import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/** 博客后台模块自动配置，统一扫描控制器、服务与 Mapper */
@Configuration
@ConditionalOnClass({SqlSessionFactory.class})
@MapperScan("com.tothefor.blog.mapper")
@ComponentScan(basePackages = "com.tothefor.blog")
@EnableConfigurationProperties({PortalProperties.class})
public class BlogAutoConfiguration {
}
