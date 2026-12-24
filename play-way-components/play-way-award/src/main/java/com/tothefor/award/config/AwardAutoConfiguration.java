package com.tothefor.award.config;

import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * 奖池发奖模块自动配置，在存在 MyBatis SqlSessionFactory 时扫描 Mapper 与模块组件。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Configuration
@ConditionalOnClass({SqlSessionFactory.class})
@MapperScan("com.tothefor.award.mapper")
@ComponentScan(basePackages = {
        "com.tothefor.award.service",
        "com.tothefor.award.service.impl",
        "com.tothefor.award.service.strategy",
        "com.tothefor.award.api",
        // MapStruct Plus 生成的 Mapper 实现类带 @Component，分布在 bo/vo/entity 包
        "com.tothefor.award.bo",
        "com.tothefor.award.vo",
        "com.tothefor.award.entity"
})
public class AwardAutoConfiguration {
}
