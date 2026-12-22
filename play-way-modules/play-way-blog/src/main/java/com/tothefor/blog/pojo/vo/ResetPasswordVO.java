package com.tothefor.blog.pojo.vo;

import lombok.Data;

/** 重置密码结果：仅此一次返回新生成的明文密码，用户需自行保存 */
@Data
public class ResetPasswordVO {

    /** 登录账号 */
    private String username;

    /** 新生成的明文密码（仅本次返回） */
    private String password;
}
