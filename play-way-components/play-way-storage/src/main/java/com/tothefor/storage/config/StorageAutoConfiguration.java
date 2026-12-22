package com.tothefor.storage.config;

import com.tothefor.storage.service.StorageService;
import com.tothefor.storage.service.impl.S3StorageService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

/** 对象存储自动配置（S3 协议统一实现） */
@AutoConfiguration
@EnableConfigurationProperties(StorageProperties.class)
public class StorageAutoConfiguration {

    /**
     * S3 主客户端：endpointOverride 指向任意 S3 兼容存储，静态密钥认证。
     */
    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(prefix = "playway.storage", name = "endpoint")
    @ConditionalOnMissingBean(S3Client.class)
    public S3Client s3Client(StorageProperties properties) {
        return S3Client.builder()
                .endpointOverride(URI.create(properties.getEndpoint()))
                .region(Region.of(properties.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(
                                properties.getAccessKey(),
                                properties.getSecretKey())))
                .forcePathStyle(properties.isPathStyle())
                .build();
    }

    /**
     * 预签名器：只做签名不发请求，pathStyle / region 必须与 S3Client 一致。
     */
    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(prefix = "playway.storage", name = "endpoint")
    @ConditionalOnMissingBean(S3Presigner.class)
    public S3Presigner s3Presigner(StorageProperties properties) {
        S3Presigner.Builder builder = S3Presigner.builder()
                .endpointOverride(URI.create(properties.getEndpoint()))
                .region(Region.of(properties.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(
                                properties.getAccessKey(),
                                properties.getSecretKey())));
        if (properties.isPathStyle()) {
            builder.serviceConfiguration(S3Configuration.builder()
                    .pathStyleAccessEnabled(true)
                    .build());
        }
        return builder.build();
    }

    /**
     * 统一存储服务：一套实现通吃所有 S3 兼容存储。
     */
    @Bean
    @ConditionalOnProperty(prefix = "playway.storage", name = "endpoint")
    @ConditionalOnMissingBean(StorageService.class)
    public StorageService storageService(S3Client s3Client, S3Presigner s3Presigner,
                                         StorageProperties properties) {
        return new S3StorageService(s3Client, s3Presigner, properties);
    }
}
