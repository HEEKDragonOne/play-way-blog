package com.tothefor.demo.config;

import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.result.Result;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Objects;
/** 演示接口统一异常处理：业务异常转换为 Result 返回 */
@RestControllerAdvice
public class DemoExceptionHandler {

    /**
     * 处理业务异常，按异常自带错误码与消息返回失败结果
     *
     * @param ex 业务异常，含错误码与提示消息
     * @return 失败结果
     */
    @ExceptionHandler(BizRuntimeException.class)
    public Result<Void> handleBiz(BizRuntimeException ex) {
        return Result.fail(ex.getCode(), ex.getMessage());
    }

    /**
     * 处理参数校验异常，统一返回 400 失败结果
     *
     * @param ex 参数异常，消息作为提示返回
     * @return 失败结果
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public Result<Void> handleIllegalArgument(IllegalArgumentException ex) {
        return Result.fail(400, ex.getMessage());
    }

    /**
     * 处理其余异常，返回统一结构
     *
     * @param ex 原始异常，消息为空时取类名作为提示
     * @return 失败结果
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception ex) {
        String message = ex.getMessage();
        if (!Objects.nonNull(message) || message.trim().isEmpty()) {
            message = ex.getClass().getSimpleName();
        }
        return Result.fail(500, message);
    }
}
