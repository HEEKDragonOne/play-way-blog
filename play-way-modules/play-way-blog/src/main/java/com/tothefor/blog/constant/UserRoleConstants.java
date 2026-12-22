package com.tothefor.blog.constant;

import java.util.Set;

/** 用户角色常量 */
public final class UserRoleConstants {

    private UserRoleConstants() {
    }

    /** 系统内置超级管理员（受保护） */
    public static final String ADMIN = "admin";

    /** 管理者：可登录后台 */
    public static final String MANAGER = "manager";

    /** 普通用户：仅前台 */
    public static final String USER = "user";

    /** 允许登录后台的角色集合 */
    private static final Set<String> ADMIN_LOGIN_ROLES = Set.of(ADMIN, MANAGER);

    /** 后台用户管理中可直接新建/编辑的角色（admin 为内置，不在可选范围） */
    private static final Set<String> MANAGEABLE_ROLES = Set.of(MANAGER, USER);

    /** 是否允许登录后台：仅 admin 与 manager */
    public static boolean canLoginAdmin(String role) {
        return ADMIN_LOGIN_ROLES.contains(role);
    }

    /** 是否为可在用户管理中选择/新建的角色 */
    public static boolean isManageableRole(String role) {
        return MANAGEABLE_ROLES.contains(role);
    }
}
