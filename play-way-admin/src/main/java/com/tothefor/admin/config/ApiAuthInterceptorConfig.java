package com.tothefor.admin.config;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import com.tothefor.satoken.core.enums.UserType;
import com.tothefor.satoken.utils.LoginHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** 全局接口鉴权配置 */
@Configuration
@EnableConfigurationProperties(AuthProperties.class)
@RequiredArgsConstructor
public class ApiAuthInterceptorConfig implements WebMvcConfigurer {

    private final AuthProperties properties;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        String[] excludePaths = properties.getExcludePaths().toArray(new String[0]);
        registry.addInterceptor(new SaInterceptor(handle -> {
                    // 走到这里的都是白名单之外、默认需要登录的路径
                    StpUtil.checkLogin();

                    // 用户类型隔离：防止前后台 token 交叉越权
                    String path = SaHolder.getRequest().getRequestPath();
                    UserType userType = LoginHelper.getUserType();
                    if (matchesAny(path, properties.getAdminPrefixes()) && userType != UserType.SYS_USER) {
                        throw new NotLoginException("需要后台管理员登录", "-1", null);
                    }
                    if (matchesAny(path, properties.getPortalPrefixes()) && userType != UserType.WEB_USER) {
                        throw new NotLoginException("需要前台用户登录", "-1", null);
                    }
                }).isAnnotation(true))
                // 只拦截 API：静态资源由 nginx/静态资源处理器提供，/error 为 Spring 错误转发路径，
                // 二者都必须放行，否则会被判未登录并转发 /error，形成 status:999 的 500。
                .addPathPatterns("/**")
                .excludePathPatterns(excludePaths);
    }

    /** 路径是否命中任一前缀 */
    private boolean matchesAny(String path, java.util.List<String> prefixes) {
        if (path == null || prefixes == null) {
            return false;
        }
        for (String prefix : prefixes) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
