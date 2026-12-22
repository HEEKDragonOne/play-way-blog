package com.tothefor.blog.pojo.bo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/** 前台设置/修改密码入参 */
@Data
public class SetPasswordBO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 新密码 */
    @NotBlank(message = "新密码不能为空")
    private String newPassword;

    /** 邮箱验证码（已设置过密码时必填，scene=password） */
    private String code;
}
