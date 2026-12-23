package com.tothefor.core.util;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** IpUtils 客户端 IP 解析测试 */
@DisplayName("客户端 IP 解析测试")
class IpUtilsTest {

    @Test
    @DisplayName("优先取 X-Forwarded-For 首个有效 IP")
    void testForwardedFor() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn("203.0.113.5, 10.0.0.1");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        assertEquals("203.0.113.5", IpUtils.getClientIp(request));
    }

    @Test
    @DisplayName("跳过 X-Forwarded-For 中的 unknown 取首个有效 IP")
    void testSkipUnknown() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn("unknown, 10.0.0.1");
        assertEquals("10.0.0.1", IpUtils.getClientIp(request));
    }

    @Test
    @DisplayName("X-Forwarded-For 全为 unknown 时回退 X-Real-IP")
    void testRealIpFallback() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn("unknown");
        when(request.getHeader("X-Real-IP")).thenReturn("198.51.100.9");
        assertEquals("198.51.100.9", IpUtils.getClientIp(request));
    }

    @Test
    @DisplayName("无代理头时回退远端地址并保留 IPv6")
    void testRemoteAddr() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRemoteAddr()).thenReturn("0:0:0:0:0:0:0:1");
        assertEquals("0:0:0:0:0:0:0:1", IpUtils.getClientIp(request));
    }

    @Test
    @DisplayName("空请求返回空串")
    void testNullRequest() {
        assertEquals("", IpUtils.getClientIp(null));
    }
}
