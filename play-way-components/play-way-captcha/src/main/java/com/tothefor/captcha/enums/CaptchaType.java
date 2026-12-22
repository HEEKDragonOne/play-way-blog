package com.tothefor.captcha.enums;

import cn.hutool.captcha.generator.CodeGenerator;
import cn.hutool.captcha.generator.RandomGenerator;
import com.tothefor.captcha.util.UnsignedMathGenerator;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 验证码内容类型 */
@Getter
@AllArgsConstructor
public enum CaptchaType {

    /** 算术验证码 */
    MATH(UnsignedMathGenerator.class),

    /** 字符验证码 */
    CHAR(RandomGenerator.class);

    private final Class<? extends CodeGenerator> clazz;
}
