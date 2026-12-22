package com.tothefor.blog.pojo.bo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/** 前台邮箱登录入参 */
@Data
public class PortalLoginBO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 登录方式：code=验证码，password=密码 */
    @NotBlank(message = "登录方式不能为空")
    private String codeType;

    /** 邮箱 */
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    /** 验证码（code 方式必填） */
    private String code;

    /** 密码（password 方式必填） */
    private String password;
}
