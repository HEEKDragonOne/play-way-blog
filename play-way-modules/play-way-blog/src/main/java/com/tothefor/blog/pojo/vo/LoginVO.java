package com.tothefor.blog.pojo.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

/** 登录成功出参：令牌 + 当前用户展示信息 */
@Data
public class LoginVO {

    /** Sa-Token 令牌，前端后续请求通过 Authorization 头携带 */
    private String token;

    /** 用户ID（雪花ID）：序列化为字符串，避免前端 JS Number 精度丢失 */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    /** 登录账号 */
    private String username;

    /** 显示昵称 */
    private String nickname;

    /** 头像 */
    private String avatar;

    /** 角色标识 */
    private String role;

    /** 用户等级与经验进度，等级组件不可用时为 null */
    private UserGradeVO grade;
}
