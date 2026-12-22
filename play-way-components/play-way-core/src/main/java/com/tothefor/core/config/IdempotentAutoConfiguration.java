package com.tothefor.core.config;

import com.tothefor.core.aspectj.RepeatSubmitAspect;
import com.tothefor.core.service.RedisService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/** 防重复提交自动配置 */
@AutoConfiguration
public class IdempotentAutoConfiguration {

    @Bean
    public RepeatSubmitAspect repeatSubmitAspect(RedisService redisService) {
        return new RepeatSubmitAspect(redisService);
    }
}
