package com.tothefor.blog.service;

/** 验证码一次性校验服务，供验证码接口与登录接口共用 */
public interface CaptchaVerifyService {

    /** 验证码 Redis key 前缀，完整键为 prefix + uuid */
    String CAPTCHA_CODE_KEY = "captcha:codes:";

    /**
     * 校验验证码（一次性）。未启用时直接放行。
     *
     * @param uuid 验证码标识
     * @param code 用户输入
     */
    void verify(String uuid, String code);
}
