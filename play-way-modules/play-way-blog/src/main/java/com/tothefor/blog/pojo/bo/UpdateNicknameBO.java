package com.tothefor.blog.pojo.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/** 前台用户修改用户名（昵称）入参 */
@Data
public class UpdateNicknameBO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 新用户名（昵称） */
    @NotBlank(message = "用户名不能为空")
    @Size(max = 20, message = "用户名不能超过20个字符")
    private String nickname;
}
