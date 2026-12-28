package com.tothefor.core.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** 为带请求体的请求缓存原始字节，供签名切面校验 */
public class ApiSignatureFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String method = request.getMethod();
        String contentType = request.getContentType();
        if (("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method))
                || (contentType != null && contentType.toLowerCase().startsWith("multipart/"))) {
            chain.doFilter(request, response);
            return;
        }
        chain.doFilter(new ApiSignatureRequestWrapper(request), response);
    }
}
