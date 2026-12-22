package com.tothefor.blog.service.impl;

import cn.hutool.core.util.StrUtil;
import com.tothefor.blog.service.CaptchaVerifyService;
import com.tothefor.captcha.config.CaptchaProperties;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.service.RedisService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 验证码一次性校验服务实现 */
@Service
@RequiredArgsConstructor
public class CaptchaVerifyServiceImpl implements CaptchaVerifyService {

    private final CaptchaProperties captchaProperties;
    private final RedisService redisService;

    @Override
    public void verify(String uuid, String code) {
        if (!Boolean.TRUE.equals(captchaProperties.getEnable())) {
            return;
        }
        String verifyKey = CAPTCHA_CODE_KEY + StrUtil.nullToEmpty(uuid);
        String captcha = redisService.get(verifyKey, String.class);
        // 无论校验成败都删除，防止暴力重试
        redisService.delete(verifyKey);
        if (captcha == null) {
            throw new BizRuntimeException("验证码已过期，请点击图片刷新");
        }
        if (!captcha.equalsIgnoreCase(StrUtil.trim(code))) {
            throw new BizRuntimeException("验证码错误");
        }
    }
}
