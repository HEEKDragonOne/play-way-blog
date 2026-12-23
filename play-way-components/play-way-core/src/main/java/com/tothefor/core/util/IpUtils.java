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

    /** 与 upload_ip varchar(64) 对齐，超长值直接丢弃 */
    private static final int MAX_IP_LENGTH = 64;

    private IpUtils() {
    }

    /**
     * 解析客户端真实 IP，按代理头优先级取首个合法 IP，均不可用时回退远端地址。
     * 仅接受 IPv4 / IPv6 字面量，避免伪造超长头写入数据库或绕过 IP 限流。
     *
     * @param request HTTP 请求
     * @return 合法客户端 IP，无法解析时返回空串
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

    /** 清洗并校验 IP 字面量，非法值返回空串 */
    private static String clean(String value) {
        if (value == null) {
            return "";
        }
        String ip = value.trim();
        if ("unknown".equalsIgnoreCase(ip) || !isValidIp(ip)) {
            return "";
        }
        // IPv6 链路本地地址可能带 zone id，入库与限流统一使用纯 IP
        int zone = ip.indexOf('%');
        return zone > 0 ? ip.substring(0, zone) : ip;
    }

    private static boolean isValidIp(String ip) {
        if (ip.isEmpty() || ip.length() > MAX_IP_LENGTH) {
            return false;
        }
        return ip.indexOf(':') >= 0 ? isValidIpv6(ip) : isValidIpv4(ip);
    }

    private static boolean isValidIpv4(String ip) {
        String[] parts = ip.split("\\.", -1);
        if (parts.length != 4) {
            return false;
        }
        for (String part : parts) {
            if (part.isEmpty() || part.length() > 3) {
                return false;
            }
            if (part.length() > 1 && part.charAt(0) == '0') {
                return false;
            }
            int value = 0;
            for (int i = 0; i < part.length(); i++) {
                char c = part.charAt(i);
                if (c < '0' || c > '9') {
                    return false;
                }
                value = value * 10 + (c - '0');
            }
            if (value > 255) {
                return false;
            }
        }
        return true;
    }

    private static boolean isValidIpv6(String ip) {
        int zone = ip.indexOf('%');
        String addr = zone >= 0 ? ip.substring(0, zone) : ip;
        if (zone >= 0 && (zone == ip.length() - 1 || ip.substring(zone + 1).length() > 16)) {
            return false;
        }
        int firstCompressed = addr.indexOf("::");
        if (firstCompressed >= 0 && firstCompressed != addr.lastIndexOf("::")) {
            return false;
        }
        boolean compressed = firstCompressed >= 0;
        // 兼容 IPv4 映射形式 ::ffff:192.0.2.1，末尾 IPv4 折算为两个 16 位组
        int lastColon = addr.lastIndexOf(':');
        if (lastColon >= 0 && addr.substring(lastColon + 1).indexOf('.') >= 0) {
            String ipv4Tail = addr.substring(lastColon + 1);
            if (!isValidIpv4(ipv4Tail)) {
                return false;
            }
            addr = addr.substring(0, lastColon + 1) + "0:0";
        }
        String[] halves = addr.split("::", -1);
        if (halves.length > 2) {
            return false;
        }
        int groups = 0;
        for (String half : halves) {
            if (half.isEmpty()) {
                continue;
            }
            for (String group : half.split(":", -1)) {
                if (group.isEmpty() || group.length() > 4) {
                    return false;
                }
                for (int i = 0; i < group.length(); i++) {
                    if (Character.digit(group.charAt(i), 16) < 0) {
                        return false;
                    }
                }
                groups++;
            }
        }
        return compressed ? groups < 8 : groups == 8;
    }
}
