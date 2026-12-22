package com.tothefor.core.result;

import com.tothefor.core.BizErrors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Result 统一 API 返回结果测试 */
@DisplayName("Result 统一返回结果测试")
class ResultTest {

    @Test
    @DisplayName("Result.success(data) 带非 String 数据 - code=200 data=xxx")
    void testSuccess() {
        // 使用非 String 类型, 避免和 success(String message) 重载冲突
        Result<Integer> r = Result.success(42);
        assertEquals(ResultCode.SUCCESS, r.getCode());
        assertEquals("操作成功", r.getMessage());
        assertEquals(Integer.valueOf(42), r.getData());
        assertTrue(r.isSuccess());
        assertFalse(r.isFail());
    }

    @Test
    @DisplayName("Result.success() 无数据")
    void testSuccess_NoData() {
        Result<Object> r = Result.success();
        assertEquals(ResultCode.SUCCESS, r.getCode());
        assertNull(r.getData());
        assertTrue(r.isSuccess());
    }

    @Test
    @DisplayName("Result.success(message, data) 自定义消息")
    void testSuccess_CustomMessage() {
        Result<Integer> r = Result.success("创建成功", 1);
        assertEquals(ResultCode.SUCCESS, r.getCode());
        assertEquals("创建成功", r.getMessage());
        assertEquals(Integer.valueOf(1), r.getData());
    }

    @Test
    @DisplayName("Result.success(String) 匹配 success(String message) 重载")
    void testSuccess_StringMessageOverload() {
        // success("hello") 命中 success(String) 重载而非 success(T)
        Result<String> r = Result.success("hello");
        assertEquals(ResultCode.SUCCESS, r.getCode());
        assertEquals("hello", r.getMessage());
        assertNull(r.getData());
    }

    @Test
    @DisplayName("Result.fail(message)")
    void testFail_Message() {
        Result<Object> r = Result.fail("错误发生");
        assertEquals(ResultCode.INTERNAL_ERROR, r.getCode());
        assertEquals("错误发生", r.getMessage());
        assertNull(r.getData());
        assertFalse(r.isSuccess());
        assertTrue(r.isFail());
    }

    @Test
    @DisplayName("Result.fail(BizError)")
    void testFail_BizError() {
        Result<Object> r = Result.fail(BizErrors.E23000005);
        assertEquals(BizErrors.E23000005.errorCode(), r.getCode());
        assertEquals(BizErrors.E23000005.errorMessage(), r.getMessage());
    }

    @Test
    @DisplayName("Result.fail(code, message)")
    void testFail_CodeAndMessage() {
        Result<Object> r = Result.fail(400, "参数错误");
        assertEquals(400, r.getCode());
        assertEquals("参数错误", r.getMessage());
    }

    @Test
    @DisplayName("Result.fail() 默认失败")
    void testFail_Default() {
        Result<Object> r = Result.fail();
        assertEquals(ResultCode.INTERNAL_ERROR, r.getCode());
        assertEquals("操作失败", r.getMessage());
    }

    @Test
    @DisplayName("isSuccess / isFail 判断")
    void testIsSuccess() {
        assertTrue(Result.success().isSuccess());
        assertFalse(Result.success().isFail());

        assertFalse(Result.fail("x").isSuccess());
        assertTrue(Result.fail("x").isFail());
    }

    @Test
    @DisplayName("getDataOrNull")
    void testGetDataOrNull() {
        // 用非 String 类型避免重载歧义
        assertEquals(Integer.valueOf(1), Result.success(1).getDataOrNull());
        assertNull(Result.fail("x").getDataOrNull());
    }

    @Test
    @DisplayName("getDataOrThrow 成功返回数据, 失败抛异常")
    void testGetDataOrThrow() {
        assertEquals(Integer.valueOf(1), Result.success(1).getDataOrThrow());

        assertThrows(com.tothefor.core.BizRuntimeException.class,
                () -> Result.fail("出错").getDataOrThrow());
    }
}
