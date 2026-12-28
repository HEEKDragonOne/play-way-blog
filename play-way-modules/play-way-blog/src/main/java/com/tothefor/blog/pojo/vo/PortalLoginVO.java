package com.tothefor.blog.pojo.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

/** 前台用户登录出参 */
@Data
public class PortalLoginVO {

    /** Sa-Token 令牌 */
    private String token;

    /** 用户业务ID（雪花ID），序列化为字符串避免精度丢失 */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    /** 邮箱（即登录账号） */
    private String email;

    /** 昵称 */
    private String nickname;

    /** 头像 */
    private String avatar;

    /** 是否需要设置密码（验证码首次登录/自动注册的用户） */
    private Boolean needSetPassword;

    /** 是否已设置过密码 */
    private Boolean passwordSet;

    /** 用户名距离下次可修改的剩余冷却秒数（0 表示可立即修改） */
    private Long nicknameCooldownRemaining;

    /** 用户等级与经验进度，等级组件不可用时为 null */
    private UserGradeVO grade;
}
