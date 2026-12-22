package com.tothefor.satoken.utils;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.SaLoginModel;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.ObjectUtil;
import com.tothefor.satoken.constant.TenantConstants;
import com.tothefor.satoken.constant.UserConstants;
import com.tothefor.satoken.core.domain.LoginUser;
import com.tothefor.satoken.core.enums.UserType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Set;

/** 登录鉴权助手 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class LoginHelper {

    public static final String LOGIN_USER_KEY = "loginUser";
    public static final String TENANT_KEY = "tenantId";
    public static final String USER_KEY = "userId";
    public static final String USER_NAME_KEY = "userName";
    public static final String DEPT_KEY = "deptId";
    public static final String DEPT_NAME_KEY = "deptName";
    public static final String DEPT_CATEGORY_KEY = "deptCategory";
    public static final String CLIENT_KEY = "clientid";
    public static final String DEFAULT_USER_ID = "0";

    public static final String DEFAULT_CLIENT_ID = "428a8310cd442757ae699df5d894f051";
    public static final String DEFAULT_CLIENT_KEY = "app";
    public static final String DEFAULT_DEVICETYPE = "app123";
    public static final Long DEFAULT_ACTIVE_TIMEOUT = 60 * 60 * 24 * 7L;
    public static final Long DEFAULT_TIMEOUT = 60 * 60 * 24 * 7L;

    /**
     * 登录系统，基于设备类型。
     *
     * @param loginUser 登录用户信息
     * @param model     配置参数
     */
    public static void login(LoginUser loginUser, SaLoginModel model) {
        model = ObjectUtil.defaultIfNull(model, new SaLoginModel());
        StpUtil.login(loginUser.getLoginId(),
            model.setExtra(TENANT_KEY, loginUser.getTenantId())
                .setExtra(USER_KEY, loginUser.getUserId())
                .setExtra(USER_NAME_KEY, loginUser.getUsername())
                .setExtra(DEPT_KEY, loginUser.getDeptId())
                .setExtra(DEPT_NAME_KEY, loginUser.getDeptName())
                .setExtra(DEPT_CATEGORY_KEY, loginUser.getDeptCategory())
        );
        StpUtil.getTokenSession().set(LOGIN_USER_KEY, loginUser);
    }

    /** 获取用户（多级缓存） */
    public static LoginUser getLoginUser() {
        SaSession session = StpUtil.getTokenSession();
        if (ObjectUtil.isNull(session)) {
            return null;
        }
        return (LoginUser) session.get(LOGIN_USER_KEY);
    }

    /** 获取用户（基于 token） */
    public static LoginUser getLoginUser(String token) {
        SaSession session = StpUtil.getTokenSessionByToken(token);
        if (ObjectUtil.isNull(session)) {
            return null;
        }
        return (LoginUser) session.get(LOGIN_USER_KEY);
    }

    /** 获取用户 ID */
    public static Long getUserId() {
        return Convert.toLong(getExtra(USER_KEY));
    }

    /** 获取用户 ID，空值给 0 */
    public static String getUserIdNotNull() {
        Long userId = getUserId();
        return userId == null ? DEFAULT_USER_ID : String.valueOf(userId);
    }

    /** 获取用户账户 */
    public static String getUsername() {
        return Convert.toStr(getExtra(USER_NAME_KEY));
    }

    /** 获取租户 ID */
    public static String getTenantId() {
        return Convert.toStr(getExtra(TENANT_KEY));
    }

    /** 获取部门 ID */
    public static Long getDeptId() {
        return Convert.toLong(getExtra(DEPT_KEY));
    }

    /** 获取部门名 */
    public static String getDeptName() {
        return Convert.toStr(getExtra(DEPT_NAME_KEY));
    }

    /** 获取部门类别编码 */
    public static String getDeptCategory() {
        return Convert.toStr(getExtra(DEPT_CATEGORY_KEY));
    }

    /** 获取当前 Token 的扩展信息 */
    private static Object getExtra(String key) {
        try {
            return StpUtil.getExtra(key);
        } catch (Exception e) {
            return null;
        }
    }

    /** 获取用户类型 */
    public static UserType getUserType() {
        String loginType = StpUtil.getLoginIdAsString();
        return UserType.getUserType(loginType);
    }

    /** 是否为超级管理员 */
    public static boolean isSuperAdmin(Long userId) {
        return UserConstants.SUPER_ADMIN_ID.equals(userId);
    }

    /** 是否为超级管理员 */
    public static boolean isSuperAdmin() {
        return isSuperAdmin(getUserId());
    }

    /** 是否为租户管理员 */
    public static boolean isTenantAdmin(Set<String> rolePermission) {
        if (CollUtil.isEmpty(rolePermission)) {
            return false;
        }
        return rolePermission.contains(TenantConstants.TENANT_ADMIN_ROLE_KEY);
    }

    /** 是否为租户管理员 */
    public static boolean isTenantAdmin() {
        LoginUser loginUser = getLoginUser();
        return loginUser != null && Convert.toBool(isTenantAdmin(loginUser.getRolePermission()));
    }

    /** 检查当前用户是否已登录 */
    public static boolean isLogin() {
        try {
            return getLoginUser() != null;
        } catch (Exception e) {
            return false;
        }
    }
}
