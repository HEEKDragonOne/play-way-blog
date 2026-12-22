package com.tothefor.core;

import com.tothefor.core.util.Condition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Condition 条件检查工具类测试 */
@DisplayName("条件检查工具类测试")
class ConditionTest {

    @Test
    @DisplayName("checkTrue(true) 通过")
    void testCheckTrue_Pass() {
        assertDoesNotThrow(() -> Condition.checkTrue(true, "不应该抛异常"));
        assertDoesNotThrow(() -> Condition.checkTrue(true, BizErrors.E23000001));
    }

    @Test
    @DisplayName("checkTrue(false) 抛 BizRuntimeException")
    void testCheckTrue_Fail() {
        BizRuntimeException ex = assertThrows(BizRuntimeException.class,
                () -> Condition.checkTrue(false, "条件不满足"));
        assertEquals("条件不满足", ex.getMessage());

        BizRuntimeException ex2 = assertThrows(BizRuntimeException.class,
                () -> Condition.checkTrue(false, BizErrors.E23000001));
        assertEquals(BizErrors.E23000001.errorCode(), ex2.getCode());
    }

    @Test
    @DisplayName("checkFalse(false) 通过")
    void testCheckFalse_Pass() {
        assertDoesNotThrow(() -> Condition.checkFalse(false, "不应该抛异常"));
    }

    @Test
    @DisplayName("checkFalse(true) 抛 BizRuntimeException")
    void testCheckFalse_Fail() {
        assertThrows(BizRuntimeException.class,
                () -> Condition.checkFalse(true, "条件为 true 应失败"));
    }

    @Test
    @DisplayName("checkNotNull 非 null 通过")
    void testCheckNotNull_Pass() {
        assertDoesNotThrow(() -> Condition.checkNotNull(new Object(), "msg"));
        assertDoesNotThrow(() -> Condition.checkNotNull("", "msg"));
    }

    @Test
    @DisplayName("checkNotNull null 抛异常")
    void testCheckNotNull_Fail() {
        BizRuntimeException ex = assertThrows(BizRuntimeException.class,
                () -> Condition.checkNotNull(null, "对象不能为空"));
        assertEquals("对象不能为空", ex.getMessage());
    }

    @Test
    @DisplayName("checkNotBlank 空字符串/空格/null 分别处理")
    void testCheckBlank() {
        assertDoesNotThrow(() -> Condition.checkNotBlank("hello", "msg"));

        assertThrows(BizRuntimeException.class,
                () -> Condition.checkNotBlank("", "空字符串应失败"));
        assertThrows(BizRuntimeException.class,
                () -> Condition.checkNotBlank("   ", "纯空格应失败"));
        assertThrows(BizRuntimeException.class,
                () -> Condition.checkNotBlank(null, "null 应失败"));
    }

    @Test
    @DisplayName("checkNotEmpty Collection 空集合/非空集合")
    void testCheckNotEmpty_Collection() {
        assertDoesNotThrow(() -> Condition.checkNotEmpty(
                new ArrayList<>(Collections.singletonList("a")), "msg"));

        assertThrows(BizRuntimeException.class,
                () -> Condition.checkNotEmpty(Collections.emptyList(), "空集合应失败"));
        assertThrows(BizRuntimeException.class,
                () -> Condition.checkNotEmpty((java.util.Collection<?>) null, "null 应失败"));
    }

    @Test
    @DisplayName("checkNotEmpty Map 空/非空")
    void testCheckNotEmpty_Map() {
        Map<String, String> map = new HashMap<>();
        map.put("k", "v");
        assertDoesNotThrow(() -> Condition.checkNotEmpty(map, "msg"));

        assertThrows(BizRuntimeException.class,
                () -> Condition.checkNotEmpty(new HashMap<>(), "空 Map 应失败"));
        assertThrows(BizRuntimeException.class,
                () -> Condition.checkNotEmpty((Map<?, ?>) null, "null Map 应失败"));
    }

    @Test
    @DisplayName("checkNotEmpty String 空/非空")
    void testCheckNotEmpty_String() {
        assertDoesNotThrow(() -> Condition.checkNotEmpty("x", "msg"));

        assertThrows(BizRuntimeException.class,
                () -> Condition.checkNotEmpty("", "空字符串应失败"));
        assertThrows(BizRuntimeException.class,
                () -> Condition.checkNotEmpty((String) null, "null 应失败"));
    }

    @Test
    @DisplayName("checkPositive 正数通过, 0 和负数抛异常")
    void testCheckPositive() {
        assertDoesNotThrow(() -> Condition.checkPositive(1L, "msg"));
        assertDoesNotThrow(() -> Condition.checkPositive(Long.MAX_VALUE, "msg"));

        assertThrows(BizRuntimeException.class,
                () -> Condition.checkPositive(0L, "0 应失败"));
        assertThrows(BizRuntimeException.class,
                () -> Condition.checkPositive(-1L, "负数应失败"));
    }

    @Test
    @DisplayName("checkNull")
    void testCheckNull() {
        assertDoesNotThrow(() -> Condition.checkNull(null, "msg"));
        assertThrows(BizRuntimeException.class,
                () -> Condition.checkNull(new Object(), "非 null 应失败"));
    }

    @Test
    @DisplayName("checkRange")
    void testCheckRange() {
        assertDoesNotThrow(() -> Condition.checkRange(5, 1, 10, "msg"));
        assertDoesNotThrow(() -> Condition.checkRange(1, 1, 10, "msg"));
        assertDoesNotThrow(() -> Condition.checkRange(10, 1, 10, "msg"));
        assertThrows(BizRuntimeException.class,
                () -> Condition.checkRange(0, 1, 10, "越界应失败"));
        assertThrows(BizRuntimeException.class,
                () -> Condition.checkRange(11, 1, 10, "越界应失败"));
    }
}
