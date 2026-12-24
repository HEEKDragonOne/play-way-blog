package com.tothefor.goods.config;

import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * 奖品模块自动配置，在存在 MyBatis SqlSessionFactory 时扫描 Mapper 与模块组件。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Configuration
@ConditionalOnClass({SqlSessionFactory.class})
@MapperScan("com.tothefor.goods.mapper")
@ComponentScan(basePackages = {
        "com.tothefor.goods.service",
        "com.tothefor.goods.service.impl",
        "com.tothefor.goods.api",
        // MapStruct Plus 生成的 Mapper 实现类带 @Component，分布在 bo/vo/entity 包
        "com.tothefor.goods.bo",
        "com.tothefor.goods.vo",
        "com.tothefor.goods.entity"
})
public class GoodsAutoConfiguration {
}
