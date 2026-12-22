package com.tothefor.blog.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** 前台用户体系配置（邮箱验证码登录/注册） */
@Data
@ConfigurationProperties(prefix = "playway.portal")
public class PortalProperties {

    /** 邮箱验证码有效期（分钟） */
    private Integer codeTtlMinutes = 5;

    /** 验证码位数 */
    private Integer codeLength = 6;

    /** 验证码最大错误尝试次数（超过后作废，防止暴力破解） */
    private Integer codeMaxAttempts = 5;

    /** 用户名修改冷却天数（两次修改之间的最小间隔，默认 1 天） */
    private Integer nicknameCooldownDays = 1;
}
