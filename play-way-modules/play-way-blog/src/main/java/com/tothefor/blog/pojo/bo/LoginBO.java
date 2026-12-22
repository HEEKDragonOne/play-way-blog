package com.tothefor.blog.pojo.bo;

import lombok.Data;

/** 后台登录入参 */
@Data
public class LoginBO {

    /** 登录账号 */
    private String username;

    /** 密码明文 */
    private String password;

    /** 验证码标识 uuid */
    private String uuid;

    /** 用户输入的验证码 */
    private String code;
}
