package com.tothefor.core.filter;

import cn.hutool.core.util.StrUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** 防止 XSS 攻击的过滤器 */
public class XssFilter implements Filter {

    /** 排除链接 */
    private final List<String> excludes = new ArrayList<>();

    /** 排除匹配规则，由自动配置注入 */
    private final List<String> excludePatterns;

    public XssFilter() {
        this(null);
    }

    public XssFilter(List<String> excludePatterns) {
        this.excludePatterns = excludePatterns;
    }

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        String tempExcludes = filterConfig.getInitParameter("excludes");
        if (StrUtil.isNotEmpty(tempExcludes)) {
            for (String url : tempExcludes.split(",")) {
                if (StrUtil.isNotBlank(url)) {
                    excludes.add(url.trim());
                }
            }
        }
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
        throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        if (handleExcludeURL(req, resp)) {
            chain.doFilter(request, response);
            return;
        }
        chain.doFilter(new XssHttpServletRequestWrapper(req), response);
    }

    private boolean handleExcludeURL(HttpServletRequest request, HttpServletResponse response) {
        String url = request.getServletPath();
        String method = request.getMethod();
        // GET / DELETE 不过滤
        if (method == null || HttpMethod.GET.matches(method) || HttpMethod.DELETE.matches(method)) {
            return true;
        }
        List<String> patterns = new ArrayList<>(excludes);
        if (excludePatterns != null) {
            patterns.addAll(excludePatterns);
        }
        for (String pattern : patterns) {
            if (StrUtil.isNotBlank(pattern) && url.contains(pattern)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void destroy() {
        // 无需资源释放
    }
}
