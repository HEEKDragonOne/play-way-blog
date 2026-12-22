package com.tothefor.core.config;

import com.tothefor.core.aspectj.RateLimiterAspect;
import org.redisson.api.RedissonClient;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/** 限流自动配置 */
@AutoConfiguration
public class RateLimiterAutoConfiguration {

    @Bean
    public RateLimiterAspect rateLimiterAspect(RedissonClient redissonClient) {
        return new RateLimiterAspect(redissonClient);
    }
}
