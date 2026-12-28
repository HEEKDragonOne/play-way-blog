package com.tothefor.satoken.core.domain;

import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Set;

/** 登录用户信息，存储于 Sa-Token 会话中 */
@Data
public class LoginUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 租户编号 */
    private String tenantId;

    /** 用户 ID */
    private Long userId;

    /** 部门 ID */
    private Long deptId;

    /** 部门类别编码 */
    private String deptCategory;

    /** 部门名称 */
    private String deptName;

    /** 令牌 */
    private String token;

    /** 用户类型（对应 {@link com.tothefor.satoken.core.enums.UserType}） */
    private String userType;

    /** 登录时间 */
    private Long loginTime;

    /** 过期时间 */
    private Long expireTime;

    /** 登录 IP */
    private String ipaddr;

    /** 登录地点 */
    private String loginLocation;

    /** 浏览器 */
    private String browser;

    /** 操作系统 */
    private String os;

    /** 菜单权限集合 */
    private Set<String> menuPermission;

    /** 角色权限集合 */
    private Set<String> rolePermission;

    /** 用户账号 */
    private String username;

    /** 用户昵称 */
    private String nickname;

    /** 用户头像 */
    private String avatar;

    /** 角色列表（简化为字符串，业务方按需替换） */
    private List<String> roles;

    /** 角色 ID */
    private Long roleId;

    /** 客户端 key */
    private String clientKey;

    /** 设备类型 */
    private String deviceType;

    /**
     * 获取 Sa-Token 登录标识：用户类型_用户ID。
     */
    public String getLoginId() {
        return userType + "_" + userId;
    }
}
