package com.tothefor.core.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.tothefor.core.GlobalExceptionHandler;
import com.tothefor.core.ResponseBody;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** Play-Way 核心模块自动配置，扫描 com.tothefor.core.service 下的服务实现 */
@Configuration
@EnableConfigurationProperties(SecurityProperties.class)
@AutoConfigureAfter(name = {
        "org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration",
        "org.redisson.spring.starter.RedissonAutoConfiguration"
})
@ComponentScan(basePackages = "com.tothefor.core.service")
@Import({ResponseBody.class, GlobalExceptionHandler.class})
public class CoreAutoConfiguration {

    /**
     * 注册审计字段自动填充器，替代数据库触发器维护 create_time / update_time。
     */
    @Bean
    public MetaObjectHandler metaObjectHandler() {
        return new MybatisMetaObjectHandler();
    }
}
