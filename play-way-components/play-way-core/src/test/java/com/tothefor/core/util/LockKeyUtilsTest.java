package com.tothefor.core.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** LockKeyUtils 锁 Key 构建工具类测试 */
@DisplayName("锁 Key 构建工具类测试")
class LockKeyUtilsTest {

    @Test
    @DisplayName("按统一格式拼接锁 Key")
    void testBuild() {
        assertEquals("pw:lock:invite:gen:biz-1:user-1",
                LockKeyUtils.build("invite", "gen", "biz-1", "user-1"));
    }

    @Test
    @DisplayName("无维度片段时仅保留模块")
    void testBuild_NoParts() {
        assertEquals("pw:lock:checkin", LockKeyUtils.build("checkin"));
    }

    @Test
    @DisplayName("数字类型片段自动转字符串")
    void testBuild_NumberPart() {
        assertEquals("pw:lock:assist:biz-1:item:100",
                LockKeyUtils.build("assist", "biz-1", "item", 100L));
    }

    @Test
    @DisplayName("模块名为空时抛出异常")
    void testBuild_BlankModule() {
        assertThrows(IllegalArgumentException.class, () -> LockKeyUtils.build(null));
        assertThrows(IllegalArgumentException.class, () -> LockKeyUtils.build(" "));
    }

    @Test
    @DisplayName("维度片段为空时抛出异常")
    void testBuild_NullPart() {
        assertThrows(IllegalArgumentException.class, () -> LockKeyUtils.build("invite", "gen", null));
        assertThrows(IllegalArgumentException.class, () -> LockKeyUtils.build("invite", "gen", ""));
        assertThrows(IllegalArgumentException.class, () -> LockKeyUtils.build("invite", "gen", " "));
    }
}
