package com.tothefor.core.result;

/** 通用返回码常量 */
public final class ResultCode {

    private ResultCode() {
    }

    /**
     * 操作成功
     */
    public static final int SUCCESS = 200;

    /**
     * 请求已接受
     */
    public static final int ACCEPTED = 202;

    /**
     * 重定向
     */
    public static final int REDIRECT = 302;

    /**
     * 参数错误
     */
    public static final int BAD_REQUEST = 400;

    /**
     * 未授权（未登录）
     */
    public static final int UNAUTHORIZED = 401;

    /**
     * 禁止访问（无权限）
     */
    public static final int FORBIDDEN = 403;

    /**
     * 资源不存在
     */
    public static final int NOT_FOUND = 404;

    /**
     * 方法不允许
     */
    public static final int METHOD_NOT_ALLOWED = 405;

    /**
     * 请求频繁
     */
    public static final int TOO_MANY_REQUESTS = 429;

    /**
     * 服务器内部错误
     */
    public static final int INTERNAL_ERROR = 500;

    /**
     * 服务不可用
     */
    public static final int SERVICE_UNAVAILABLE = 503;
}
