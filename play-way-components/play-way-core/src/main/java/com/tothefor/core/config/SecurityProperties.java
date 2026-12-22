package com.tothefor.core.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** 应用安全配置 */
@Data
@ConfigurationProperties(prefix = "playway.security")
public class SecurityProperties {

    /**
     * 应用主密钥：用于 AES 加密用户 RSA 私钥后再落库。
     * 该值不入库、不下发前端，生产环境务必通过环境变量覆盖。
     */
    private String privateKeySecret = "playway-change-me-2026";

    /**
     * 连续登录失败达到该次数后锁定账号。
     */
    private int loginFailMax = 5;

    /**
     * 账号锁定时长（分钟）。
     */
    private int lockMinutes = 10;
}
