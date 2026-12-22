package com.tothefor.core;

import lombok.Getter;

/** 业务运行时异常，承载错误码与错误消息，供全局异常处理器转换为统一返回结果 */
@Getter
public class BizRuntimeException extends RuntimeException {

    /**
     * 业务错误码，默认 500。
     */
    private int code;
    /**
     * 面向用户的错误提示消息。
     */
    private String message;

    /**
     * 创建一个无错误码、无消息的空异常。
     */
    public BizRuntimeException() {
    }

    /**
     * 使用指定错误码和消息创建异常。
     *
     * @param code    业务错误码
     * @param message 错误提示消息
     */
    public BizRuntimeException(int code, String message) {
        this.code = code;
        this.message = message;
    }

    /**
     * 使用消息创建异常，错误码固定为 500。
     *
     * @param message 错误提示消息
     */
    public BizRuntimeException(String message) {
        this.code = 500;
        this.message = message;
    }

    /**
     * 基于错误信息对象创建异常，错误码与消息均取自该对象。
     *
     * @param bizError 业务错误信息，不能为 null
     */
    public BizRuntimeException(BizError bizError) {
        this.code = bizError.errorCode();
        this.message = bizError.errorMessage();
    }
}
