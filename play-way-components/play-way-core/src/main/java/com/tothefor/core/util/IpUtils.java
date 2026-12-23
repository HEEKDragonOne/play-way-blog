package com.tothefor.core.util;

import jakarta.servlet.http.HttpServletRequest;

/** 客户端 IP 解析工具，兼容反向代理与多级转发。 */
public final class IpUtils {

    private static final String[] IP_HEADERS = {
            "X-Forwarded-For",
            "X-Real-IP",
            "X-Client-IP",
            "Proxy-Client-IP",
            "WL-Proxy-Client-IP"
    };

    private IpUtils() {
    }

    /**
     * 解析客户端真实 IP，按代理头优先级取首个有效值，均不可用时回退远端地址。
     *
     * @param request HTTP 请求
     * @return 客户端 IP，无法解析时返回空串
     */
    public static String getClientIp(HttpServletRequest request) {
        if (request == null) {
            return "";
        }
        for (String header : IP_HEADERS) {
            String value = request.getHeader(header);
            if (value == null || value.isBlank()) {
                continue;
            }
            for (String candidate : value.split(",")) {
                String ip = clean(candidate);
                if (!ip.isEmpty()) {
                    return ip;
                }
            }
        }
        return clean(request.getRemoteAddr());
    }

    private static String clean(String value) {
        if (value == null) {
            return "";
        }
        String ip = value.trim();
        return "unknown".equalsIgnoreCase(ip) ? "" : ip;
    }
}
