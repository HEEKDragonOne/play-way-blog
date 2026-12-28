package com.tothefor.blog.pojo.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.tothefor.blog.pojo.entity.BlogUser;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.time.LocalDateTime;

/** 用户列表出参。密码摘要、私钥（含加密后的密文）与公钥均由后端生成并保管， 任何接口都不下发，用户不可查看或修改 */
@Data
@AutoMapper(target = BlogUser.class)
public class UserVO {

    /** 对外业务ID（雪花ID）：序列化为字符串，避免前端 JS Number 精度丢失 */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long ltUuid;

    /** 登录账号 */
    private String username;

    /** 显示昵称 */
    private String nickname;

    /** 头像 objectKey */
    private String avatar;

    /** 邮箱 */
    private String email;

    /** 手机号 */
    private String phone;

    /** 角色标识 */
    private String role;

    /** 状态：1-启用，0-禁用 */
    private Integer status;

    /** 是否允许在用户管理列表中进行编辑/删除/禁用/重置（admin 账号为 false） */
    private Boolean manageable;

    /** 最后登录 IP */
    private String lastLoginIp;

    /** 最后登录时间 */
    private LocalDateTime lastLoginTime;

    /**
     * 登录失败次数（来自 Redis，未失败为 0）。密码摘要、私钥（含加密后的密文）与公钥均不下发。
     */
    private Integer loginFailCount;

    /** 是否处于锁定状态（来自 Redis） */
    private Boolean locked;

    /** 锁定剩余秒数（来自 Redis，未锁定为 0） */
    private Long lockRemainingSeconds;

    /** 用户等级与经验进度，等级组件不可用时为 null */
    private UserGradeVO grade;

    /** 创建时间 */
    private LocalDateTime createTime;
}
