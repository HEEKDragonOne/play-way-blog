package com.tothefor.captcha.vo;

import lombok.Data;

import java.io.Serializable;

/** 图形验证码响应结果 */
@Data
public class CaptchaVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 是否启用验证码，关闭时前端跳过校验 */
    private Boolean captchaEnabled = true;

    /** 验证码唯一标识（校验时回传） */
    private String uuid;

    /** Base64 验证码图片（data:image/png;base64,...） */
    private String img;
}
