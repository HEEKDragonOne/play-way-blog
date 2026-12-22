package com.tothefor.core.result;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.tothefor.core.BizError;
import com.tothefor.core.BizRuntimeException;
import lombok.Data;

import java.io.Serializable;

/** 统一 API 返回结果封装，包含状态码、提示消息与业务数据 */
@Data
public class Result<T> implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /**
     * 响应状态码，成功为 200，其余为各类错误码。
     */
    private int code;

    /**
     * 面向调用方的提示消息。
     */
    private String message;

    /**
     * 业务数据，失败时通常为 null。
     */
    private T data;

    /**
     * 创建一个空结果对象。
     */
    public Result() {
    }

    /**
     * 使用指定状态码、消息和数据创建结果对象。
     *
     * @param code    响应状态码
     * @param message 提示消息
     * @param data    业务数据
     */
    public Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    /**
     * 构建成功结果，无业务数据。
     *
     * @param <T> 业务数据类型
     * @return 状态码 200、消息为“操作成功”的结果
     */
    public static <T> Result<T> success() {
        return new Result<>(ResultCode.SUCCESS, "操作成功", null);
    }

    /**
     * 构建成功结果并携带业务数据。
     *
     * @param data 业务数据
     * @param <T>  业务数据类型
     * @return 成功结果
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(ResultCode.SUCCESS, "操作成功", data);
    }

    /**
     * 构建成功结果并指定提示消息与业务数据。
     *
     * @param message 提示消息
     * @param data    业务数据
     * @param <T>     业务数据类型
     * @return 成功结果
     */
    public static <T> Result<T> success(String message, T data) {
        return new Result<>(ResultCode.SUCCESS, message, data);
    }

    /**
     * 构建成功结果并指定提示消息，无业务数据。
     *
     * @param message 提示消息
     * @param <T>     业务数据类型
     * @return 成功结果
     */
    public static <T> Result<T> success(String message) {
        return new Result<>(ResultCode.SUCCESS, message, null);
    }

    /**
     * 构建失败结果，状态码默认为 500。
     *
     * @param <T> 业务数据类型
     * @return 失败结果
     */
    public static <T> Result<T> fail() {
        return new Result<>(ResultCode.INTERNAL_ERROR, "操作失败", null);
    }

    /**
     * 构建失败结果并指定提示消息，状态码默认为 500。
     *
     * @param message 错误提示消息
     * @param <T>     业务数据类型
     * @return 失败结果
     */
    public static <T> Result<T> fail(String message) {
        return new Result<>(ResultCode.INTERNAL_ERROR, message, null);
    }

    /**
     * 构建失败结果并指定错误码与提示消息。
     *
     * @param code    错误码
     * @param message 错误提示消息
     * @param <T>     业务数据类型
     * @return 失败结果
     */
    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }

    /**
     * 基于错误信息对象构建失败结果，错误码与消息取自该对象。
     *
     * @param bizError 业务错误信息
     * @param <T>      业务数据类型
     * @return 失败结果
     */
    public static <T> Result<T> fail(BizError bizError) {
        return new Result<>(bizError.errorCode(), bizError.errorMessage(), null);
    }

    /**
     * 基于业务异常构建失败结果，错误码与消息取自该异常。
     *
     * @param ex 业务运行时异常
     * @param <T> 业务数据类型
     * @return 失败结果
     */
    public static <T> Result<T> fail(BizRuntimeException ex) {
        return new Result<>(ex.getCode(), ex.getMessage(), null);
    }

    /**
     * 判断当前结果是否成功（状态码为 200）。
     *
     * @return 成功返回 true，否则返回 false
     */
    @JsonIgnore
    public boolean isSuccess() {
        return this.code == ResultCode.SUCCESS;
    }

    /**
     * 判断当前结果是否失败。
     *
     * @return 失败返回 true，成功返回 false
     */
    @JsonIgnore
    public boolean isFail() {
        return !isSuccess();
    }

    /**
     * 成功时返回业务数据，失败时返回 null。
     *
     * @return 业务数据，结果失败时为 null
     */
    @JsonIgnore
    public T getDataOrNull() {
        return isSuccess() ? data : null;
    }

    /**
     * 成功时返回业务数据，失败时抛出携带当前错误码与消息的异常。
     *
     * @return 业务数据
     * @throws BizRuntimeException 结果失败时抛出
     */
    @JsonIgnore
    public T getDataOrThrow() {
        if (isSuccess()) {
            return data;
        }
        throw new BizRuntimeException(this.code, this.message);
    }

    /**
     * 成功时返回业务数据，失败时抛出指定错误信息对应的异常。
     *
     * @param bizError 失败时使用的业务错误信息
     * @return 业务数据
     * @throws BizRuntimeException 结果失败时抛出
     */
    public T getDataOrThrow(BizError bizError) {
        if (isSuccess()) {
            return data;
        }
        throw new BizRuntimeException(bizError);
    }
}
