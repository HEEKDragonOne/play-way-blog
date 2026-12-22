package com.tothefor.core;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** BizRuntimeException 自定义运行时异常测试 */
@DisplayName("BizRuntimeException 测试")
class BizRuntimeExceptionTest {

    @Test
    @DisplayName("无参构造")
    void testConstructor_Default() {
        BizRuntimeException ex = new BizRuntimeException();
        assertNotNull(ex);
        assertEquals(0, ex.getCode());
        assertNull(ex.getMessage());
    }

    @Test
    @DisplayName("构造函数传 message - code 默认 500")
    void testConstructor_WithMessage() {
        BizRuntimeException ex = new BizRuntimeException("出错啦");
        assertEquals(500, ex.getCode());
        assertEquals("出错啦", ex.getMessage());
    }

    @Test
    @DisplayName("构造函数传 code + message")
    void testConstructor_WithCodeAndMessage() {
        BizRuntimeException ex = new BizRuntimeException(403, "无权访问");
        assertEquals(403, ex.getCode());
        assertEquals("无权访问", ex.getMessage());
    }

    @Test
    @DisplayName("构造函数传 BizError")
    void testConstructor_WithError() {
        BizRuntimeException ex = new BizRuntimeException(BizErrors.E23000005);
        assertEquals(BizErrors.E23000005.errorCode(), ex.getCode());
        assertEquals(BizErrors.E23000005.errorMessage(), ex.getMessage());
    }

    @Test
    @DisplayName("自定义 BizError 实例")
    void testCustomBizError() {
        BizError custom = new BizError() {
            @Override public int errorCode() { return 9999; }
            @Override public String errorMessage() { return "自定义错误"; }
        };
        BizRuntimeException ex = new BizRuntimeException(custom);
        assertEquals(9999, ex.getCode());
        assertEquals("自定义错误", ex.getMessage());
    }

    @Test
    @DisplayName("继承 RuntimeException")
    void testIsRuntimeException() {
        BizRuntimeException ex = new BizRuntimeException("x");
        assertInstanceOf(RuntimeException.class, ex);
    }
}
