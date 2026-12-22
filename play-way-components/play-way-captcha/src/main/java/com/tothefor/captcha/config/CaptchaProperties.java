package com.tothefor.captcha.config;

import com.tothefor.captcha.enums.CaptchaCategory;
import com.tothefor.captcha.enums.CaptchaType;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** 验证码配置属性（前缀 captcha） */
@Data
@ConfigurationProperties(prefix = "captcha")
public class CaptchaProperties {

    /** 是否启用验证码 */
    private Boolean enable = true;

    /** 验证码内容类型：math 算式 / char 字符 */
    private CaptchaType type = CaptchaType.MATH;

    /** 干扰样式：line 线段 / circle 圆圈 / shear 扭曲 */
    private CaptchaCategory category = CaptchaCategory.CIRCLE;

    /** 算式验证码的数字位数 */
    private Integer numberLength = 1;

    /** 字符验证码长度 */
    private Integer charLength = 4;
}
