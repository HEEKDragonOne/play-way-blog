package com.tothefor.grade.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * Play-Way 等级模块自动配置，扫描等级模块的 Mapper 与组件。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Configuration
@ComponentScan(basePackages = {
        "com.tothefor.grade.api",
        "com.tothefor.grade.service",
        "com.tothefor.grade.service.impl",
        "com.tothefor.grade.config",
        // MapStruct Plus 生成的 Mapper 实现类带 @Component，分布在 bo/vo/entity 包
        "com.tothefor.grade.bo",
        "com.tothefor.grade.vo",
        "com.tothefor.grade.entity"
})
@ConditionalOnProperty(prefix = "playway.datasource", name = "url", matchIfMissing = true)
@MapperScan("com.tothefor.grade.mapper")
public class GradeAutoConfiguration {
}
