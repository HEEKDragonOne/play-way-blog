package com.tothefor.blog.service;

/** 前台邮箱验证码服务：负责生成、缓存、发送与一次性校验 */
public interface EmailCodeService {

    /**
     * 生成并发送验证码。
     *
     * @param email 邮箱
     * @param scene 场景（login/register/password）
     * @return 验证码（SMTP 模式下也返回，供开发调试/日志兜底展示）
     */
    String sendCode(String email, String scene);

    /**
     * 校验验证码。
     *
     * @param email 邮箱
     * @param scene 场景
     * @param code 用户输入的验证码
     */
    void verify(String email, String scene, String code);
}
