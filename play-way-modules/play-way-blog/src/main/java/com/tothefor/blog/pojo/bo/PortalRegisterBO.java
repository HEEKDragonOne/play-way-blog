package com.tothefor.blog.pojo.bo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/** 前台邮箱注册入参（注册开关开启时可用） */
@Data
public class PortalRegisterBO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 邮箱 */
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    /** 验证码（scene=register） */
    @NotBlank(message = "验证码不能为空")
    private String code;

    /** 密码 */
    @NotBlank(message = "密码不能为空")
    private String password;

    /** 昵称（可选，默认取邮箱前缀） */
    private String nickname;
}
