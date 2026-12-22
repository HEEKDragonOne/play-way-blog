package com.tothefor.satoken.core.service;

import cn.dev33.satoken.stp.StpInterface;
import com.tothefor.satoken.core.domain.LoginUser;
import com.tothefor.satoken.core.enums.UserType;
import com.tothefor.satoken.utils.LoginHelper;

import java.util.ArrayList;
import java.util.List;

/** Sa-Token 权限管理实现 */
public class SaPermissionImpl implements StpInterface {

    /** 获取菜单权限列表 */
    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return new ArrayList<>();
        }
        UserType userType;
        try {
            userType = UserType.getUserType(loginUser.getUserType());
        } catch (Exception e) {
            return new ArrayList<>();
        }
        if (userType == UserType.SYS_USER && loginUser.getMenuPermission() != null) {
            return new ArrayList<>(loginUser.getMenuPermission());
        }
        // 其他端自行根据业务编写
        return new ArrayList<>();
    }

    /** 获取角色权限列表 */
    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return new ArrayList<>();
        }
        UserType userType;
        try {
            userType = UserType.getUserType(loginUser.getUserType());
        } catch (Exception e) {
            return new ArrayList<>();
        }
        if (userType == UserType.SYS_USER && loginUser.getRolePermission() != null) {
            return new ArrayList<>(loginUser.getRolePermission());
        }
        // 其他端自行根据业务编写
        return new ArrayList<>();
    }
}
