package com.tothefor.jev.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** JEV 内容决策通用配置 */
@Data
@ConfigurationProperties(prefix = "playway.jev")
public class JevProperties {

    /** 是否启用 JEV 客户端；false 时不创建客户端、所有审核直接降级 */
    private boolean enabled = false;

    /** API Key；留空时读取环境变量 TYPESAFE_API_KEY / JEV_API_KEY */
    private String apiKey = "";

    /** 服务地址 */
    private String baseUrl = "https://api.typesafe.ai";

    /** 决策模型 */
    private String model = "jev-latest";

    /** 单次请求超时 */
    private Duration timeout = Duration.ofSeconds(5);

    /** 失败重试次数 */
    private int maxRetries = 2;

    /** 重试初始退避 */
    private Duration retryBackoff = Duration.ofMillis(500);

    /** 内容合规判定阈值：兼容旧配置；新版三态审核改用下方 noul 双阈值 */
    private double safeThreshold = 0.80;

    // ===== 纯模型三态审核阈值 =====
    // 审核完全由模型决定（不接任何写死规则）。risk = max(general, ad, fraud)：
    //   risk >= noul-reject-threshold -> REJECT（明确违规）
    //   risk <= noul-pass-threshold   -> PASS（拿稳合规）
    //   其余                          -> MANUAL（拿不稳，转人工）
    // 阈值在 play-way-v4 的 272 条独立标注集上校准，并在 play-way-v9 的 274 条独立集复核：
    //   v9 违规 144/144 拒绝（漏拒 0）、正常 129/130 通过（误杀 1）、AUC 0.9999，
    //   正常样本平均 risk 0.0077、违规平均 0.9992，沿用该双阈值无需调整。

    /** 拒绝阈值：综合违规概率达到该值判 REJECT */
    private double noulRejectThreshold = 0.60;

    /** 放行阈值：综合违规概率低于等于该值判 PASS；两者之间转人工 */
    private double noulPassThreshold = 0.10;
}
