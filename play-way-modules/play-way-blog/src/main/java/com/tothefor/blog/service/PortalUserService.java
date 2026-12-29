package com.tothefor.blog.service;

import com.tothefor.blog.pojo.bo.EmailCodeBO;
import com.tothefor.blog.pojo.bo.PortalLoginBO;
import com.tothefor.blog.pojo.bo.PortalRegisterBO;
import com.tothefor.blog.pojo.bo.SetPasswordBO;
import com.tothefor.blog.pojo.entity.BlogUser;
import com.tothefor.blog.pojo.vo.PortalConfigVO;
import com.tothefor.blog.pojo.vo.PortalLoginVO;
import com.tothefor.blog.pojo.vo.PortalUserProfileVO;
import org.springframework.web.multipart.MultipartFile;

/** 前台读者用户服务（与后台管理员共用 blog_user 表，通过 role 与 userType 区分） */
public interface PortalUserService {

    /** 发送邮箱验证码（邮件服务未启用时抛业务异常） */
    void sendCode(EmailCodeBO bo);

    /** 邮箱登录（验证码方式首次自动注册） */
    PortalLoginVO login(PortalLoginBO bo, String ip);

    /** 邮箱注册（注册开关开启时可用，注册即设置密码） */
    PortalLoginVO register(PortalRegisterBO bo, String ip);

    /** 退出登录 */
    void logout();

    /** 当前登录的前台用户，未登录抛业务异常 */
    PortalLoginVO currentUser();

    /** 当前登录的前台用户实体，未登录返回 null（评论提交按登录态识别用） */
    BlogUser currentUserOrNull();

    /** 当前登录用户的 RSA 公钥（Base64），供前端加密请求签名 */
    String currentPublicKey();

    /** 设置/修改密码 */
    void setPassword(SetPasswordBO bo);

    /** 修改当前前台用户的用户名（昵称），受冷却期频率控制 */
    void updateNickname(String nickname);

    /** 前台公开配置（评论、注册开关） */
    PortalConfigVO config();

    /** 按用户业务ID查询公开资料，用户不存在返回 null */
    PortalUserProfileVO getUserProfile(String userId);

    /**
     * 上传并更新当前前台用户的头像。
     *
     * @param file 头像图片文件
     * @return 可访问的头像 URL（相对路径 /files/xxx 或绝对 URL）
     */
    String updateAvatar(MultipartFile file);
}
