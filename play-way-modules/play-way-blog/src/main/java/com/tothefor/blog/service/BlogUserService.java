package com.tothefor.blog.service;

import com.tothefor.blog.pojo.bo.LoginBO;
import com.tothefor.blog.pojo.bo.UserSaveBO;
import com.tothefor.blog.pojo.vo.LoginVO;
import com.tothefor.blog.pojo.vo.ResetPasswordVO;
import com.tothefor.blog.pojo.vo.UserVO;

import java.util.List;

/** 博客后台用户服务：登录认证、用户管理、密钥对生成与密码重置 */
public interface BlogUserService {

    /**
     * 后台登录：校验验证码与账号密码，成功后建立 Sa-Token 会话并返回令牌。
     *
     * @param bo 登录入参
     * @param ip 登录 IP
     * @return 令牌与用户信息
     */
    LoginVO login(LoginBO bo, String ip);

    /** 退出登录，注销当前会话 */
    void logout();

    /** 获取当前登录用户信息 */
    LoginVO currentUser();

    /** 获取当前登录用户的资料（个人信息页用，不含密码摘要、私钥与公钥） */
    UserVO getProfile();

    /** 修改当前登录用户自己的基本信息（昵称/头像/邮箱/手机），不可改账号/角色/状态/ID */
    void updateProfile(UserSaveBO bo);

    /** 修改当前登录用户自己的密码（校验旧密码） */
    void changePassword(String oldPassword, String newPassword);

    /**
     * 查询用户列表，并为每行标记是否允许管理操作。
     * admin 账号受保护：任何非本人经个人信息页的途径都不可改/删/禁用/重置。
     */
    List<UserVO> listUsers();

    /**
     * 新建用户：仅接收基本信息，后端生成 RSA 密钥对（私钥加密落库）与初始占位密码。
     *
     * @param bo 用户基本信息
     * @return 新用户 ltUuid
     */
    Long createUser(UserSaveBO bo);

    /** 编辑用户基本信息 */
    void updateUser(Long ltUuid, UserSaveBO bo);

    /** 删除用户 */
    void deleteUser(Long ltUuid);

    /** 启用/禁用用户 */
    void updateStatus(Long ltUuid, Integer status);

    /**
     * 重置密码：生成随机明文密码（BCrypt 摘要落库），明文仅此一次返回。
     *
     * @param ltUuid 用户业务ID
     * @return 新明文密码
     */
    ResetPasswordVO resetPassword(Long ltUuid);

    /**
     * 重置登录安全状态：清除 Redis 中的失败次数与账号锁定，用户可立即重新登录。
     *
     * @param ltUuid 用户业务ID
     */
    void resetLoginSecurity(Long ltUuid);
}
