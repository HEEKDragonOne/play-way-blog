package com.tothefor.core.config;

import cn.hutool.core.util.StrUtil;
import com.tothefor.core.filter.XssFilter;
import jakarta.servlet.Filter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** XSS 过滤自动配置 */
@AutoConfiguration
@EnableConfigurationProperties(XssProperties.class)
public class XssAutoConfiguration {

    @Bean
    @ConditionalOnProperty(prefix = "xss", name = "enabled", havingValue = "true")
    public FilterRegistrationBean<Filter> xssFilterRegistration(XssProperties properties) {
        List<String> excludePatterns = StrUtil.isBlank(properties.getExcludes())
            ? null
            : Arrays.stream(properties.getExcludes().split(","))
                .map(String::trim)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toList());

        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new XssFilter(excludePatterns));
        registration.setName("xssFilter");
        registration.setOrder(FilterRegistrationBean.HIGHEST_PRECEDENCE);
        if (StrUtil.isNotBlank(properties.getUrlPatterns())) {
            registration.setUrlPatterns(Arrays.stream(properties.getUrlPatterns().split(","))
                .map(String::trim)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toList()));
        } else {
            registration.addUrlPatterns("/*");
        }
        return registration;
    }
}
