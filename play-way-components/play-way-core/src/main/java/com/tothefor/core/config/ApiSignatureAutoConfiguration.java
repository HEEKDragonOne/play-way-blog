package com.tothefor.core.config;

import com.tothefor.core.aspectj.ApiSignatureAspect;
import com.tothefor.core.filter.ApiSignatureFilter;
import com.tothefor.core.service.RedisService;
import com.tothefor.core.service.SignatureKeyProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/** 接口签名自动配置 */
@AutoConfiguration
public class ApiSignatureAutoConfiguration {

    @Bean
    public ApiSignatureFilter apiSignatureFilter() {
        return new ApiSignatureFilter();
    }

    @Bean
    public ApiSignatureAspect apiSignatureAspect(RedisService redisService,
                                                 ObjectProvider<SignatureKeyProvider> keyProviderProvider) {
        return new ApiSignatureAspect(redisService, keyProviderProvider);
    }
}
