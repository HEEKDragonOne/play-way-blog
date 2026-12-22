package com.tothefor.admin.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** 全局接口鉴权配置 */
@Data
@ConfigurationProperties(prefix = "playway.auth")
public class AuthProperties {

    /** 放行白名单（Ant 风格）：命中即匿名可访问，未命中一律要求登录。 */
    private List<String> excludePaths = List.of();

    /** 仅允许后台用户（SYS_USER）访问的路径前缀，防止前台 token 越权操作后台。 */
    private List<String> adminPrefixes;

    /** 仅允许前台用户（WEB_USER）访问的路径前缀（登录态接口）。 */
    private List<String> portalPrefixes ;
}
