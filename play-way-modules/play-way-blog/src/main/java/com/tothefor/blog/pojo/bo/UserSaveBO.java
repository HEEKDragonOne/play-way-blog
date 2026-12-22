package com.tothefor.blog.pojo.bo;

import lombok.Data;

/** 用户基本信息入参：新建用户时只填写这些基本信息， 密码在列表中「重置密码」时生成，RSA 密钥对由后端自动生成 */
@Data
public class UserSaveBO {

    /** 登录账号（新建必填，编辑时为空则保留原值） */
    private String username;

    /** 显示昵称 */
    private String nickname;

    /** 头像 objectKey */
    private String avatar;

    /** 邮箱 */
    private String email;

    /** 手机号 */
    private String phone;

    /** 角色标识，默认 admin */
    private String role;

    /** 状态：1-启用，0-禁用 */
    private Integer status;
}
