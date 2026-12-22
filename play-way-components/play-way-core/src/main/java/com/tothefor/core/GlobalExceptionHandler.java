package com.tothefor.core;

import com.tothefor.core.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

/** 全局异常处理 */
@RestControllerAdvice(basePackages = {"com.tothefor"})
public class GlobalExceptionHandler {

    private static Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(value = BizRuntimeException.class)
    public Result exceptionHandler(BizRuntimeException e) {
        logger.error("BizRuntimeException", e);
        return Result.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result exceptionHandler(MethodArgumentNotValidException e) {
        List<FieldError> fieldErrors = e.getBindingResult().getFieldErrors();
        StringBuilder sb = new StringBuilder();
        for (FieldError it : fieldErrors) {
            sb.append(it.getField()).append(" ");
            sb.append(it.getCode()).append(" ");
            sb.append(it.getDefaultMessage()).append(" ");
        }
        return Result.fail(BizErrors.E23000003.errorCode(), sb.toString());
    }

    @ExceptionHandler(value = Exception.class)
    public Result exceptionHandler(Exception e) {
        logger.error("未知异常：{}", e.getMessage(), e);
        return Result.fail(BizErrors.E23000001);
    }
}
