package com.tothefor.satoken.config;

import cn.dev33.satoken.dao.SaTokenDao;
import cn.dev33.satoken.jwt.StpLogicJwtForSimple;
import cn.dev33.satoken.stp.StpInterface;
import cn.dev33.satoken.stp.StpLogic;
import com.tothefor.core.service.RedisService;
import com.tothefor.satoken.core.dao.PlusSaTokenDao;
import com.tothefor.satoken.core.service.SaPermissionImpl;
import com.tothefor.satoken.handler.SaTokenExceptionHandler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

/** Sa-Token 配置 */
@AutoConfiguration
public class SaTokenConfig {

    /** Sa-Token 整合 JWT（Simple 简单模式：仅替换 token 风格，登录态仍存 Redis） */
    @Bean
    public StpLogic getStpLogicJwt() {
        return new StpLogicJwtForSimple();
    }

    /** 权限接口实现（使用 Bean 注入，方便业务方替换） */
    @Bean
    public StpInterface stpInterface() {
        return new SaPermissionImpl();
    }

    /** 自定义 DAO 层存储 */
    @Bean
    public SaTokenDao saTokenDao(RedisService redisService) {
        return new PlusSaTokenDao(redisService);
    }

    /** 异常处理器 */
    @Bean
    public SaTokenExceptionHandler saTokenExceptionHandler() {
        return new SaTokenExceptionHandler();
    }
}
