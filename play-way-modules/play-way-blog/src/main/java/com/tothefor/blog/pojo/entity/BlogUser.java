package com.tothefor.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.blog.pojo.vo.UserVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 博客后台用户实体，对应博客后台用户表 blog_user */
@Data
@TableName("blog_user")
@AutoMapper(target = UserVO.class)
public class BlogUser implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID，自增 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 对外业务ID（雪花ID） */
    @TableField("lt_uuid")
    private Long ltUuid;

    /** 登录账号（唯一） */
    @TableField("username")
    private String username;

    /** 密码 BCrypt 摘要 */
    @TableField("password_hash")
    private String passwordHash;

    /** RSA 私钥（应用主密钥加密后的 Base64） */
    @TableField("private_key")
    private String privateKey;

    /** RSA 公钥（Base64，后端与私钥配对生成并保管，不下发） */
    @TableField("public_key")
    private String publicKey;

    /** 显示昵称 */
    @TableField("nickname")
    private String nickname;

    /** 头像 objectKey */
    @TableField("avatar")
    private String avatar;

    /** 邮箱 */
    @TableField("email")
    private String email;

    /** 手机号 */
    @TableField("phone")
    private String phone;

    /** 角色标识 */
    @TableField("role")
    private String role;

    /** 状态：1-启用，0-禁用 */
    @TableField("status")
    private Integer status;

    /** 最后登录 IP */
    @TableField("last_login_ip")
    private String lastLoginIp;

    /** 最后登录时间 */
    @TableField("last_login_time")
    private LocalDateTime lastLoginTime;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
