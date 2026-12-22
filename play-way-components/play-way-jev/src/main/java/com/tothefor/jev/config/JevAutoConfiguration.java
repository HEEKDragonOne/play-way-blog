package com.tothefor.jev.config;

import com.tothefor.jev.service.ContentModerationService;
import com.tothefor.jev.service.impl.ContentModerationServiceImpl;
import io.agentscope.extensions.judge.jev.JevClient;
import io.agentscope.extensions.judge.jev.JevRetryPolicy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/** JEV 内容决策模块自动装配 */
@Slf4j
@AutoConfiguration
@EnableConfigurationProperties(JevProperties.class)
public class JevAutoConfiguration {

    /** 创建 JEV 客户端。未启用时不创建；api-key 留空时由 JevClient 自动读取环境变量 TYPESAFE_API_KEY / JEV_API_KEY。若最终无可用 key，仍创建 client（调用会失败并 fail-safe） */
    @Bean
    @ConditionalOnProperty(prefix = "playway.jev", name = "enabled", havingValue = "true")
    @ConditionalOnMissingBean(JevClient.class)
    public JevClient jevClient(JevProperties properties) {
        JevRetryPolicy retryPolicy = new JevRetryPolicy(
                properties.getMaxRetries(), properties.getRetryBackoff());
        JevClient client = JevClient.builder()
                .apiKey(properties.getApiKey())
                .baseUrl(properties.getBaseUrl())
                .model(properties.getModel())
                .timeout(properties.getTimeout())
                .retryPolicy(retryPolicy)
                .build();
        if (!hasText(properties.getApiKey())) {
            log.info("[JEV] 未配置 playway.jev.api-key，将尝试读取环境变量 TYPESAFE_API_KEY / JEV_API_KEY");
        }
        log.info("[JEV] 客户端已创建：baseUrl={}, model={}", properties.getBaseUrl(), properties.getModel());
        return client;
    }

    /**
     * 内容审核服务：JEV 客户端可能不存在（未启用），此时以 null 注入，审核全部降级为人工。
     * 使用 {@code @Autowired(required=false)} 语义的可选注入通过 ObjectProvider 实现。
     */
    @Bean
    @ConditionalOnMissingBean(ContentModerationService.class)
    public ContentModerationService contentModerationService(
            org.springframework.beans.factory.ObjectProvider<JevClient> jevClientProvider,
            JevProperties properties) {
        return new ContentModerationServiceImpl(jevClientProvider.getIfAvailable(), properties);
    }

    /** 避免引入 Hutool 依赖，简单判定字符串非空 */
    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
