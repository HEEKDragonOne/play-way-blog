package com.tothefor.blog.controller.blog;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.core.util.IpUtils;
import com.tothefor.blog.pojo.bo.EmailCodeBO;
import com.tothefor.blog.pojo.bo.PortalLoginBO;
import com.tothefor.blog.pojo.bo.PortalRegisterBO;
import com.tothefor.blog.pojo.bo.SetPasswordBO;
import com.tothefor.blog.pojo.bo.UpdateNicknameBO;
import com.tothefor.blog.service.PortalUserService;
import com.tothefor.blog.pojo.vo.PortalConfigVO;
import com.tothefor.blog.pojo.vo.PortalLoginVO;
import com.tothefor.core.annotation.RateLimiter;
import com.tothefor.core.enums.LimitType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 博客前台读者认证接口（公开，前缀 /api/blog/auth） */
@RestController
@RequestMapping("/api/blog/auth")
@RequiredArgsConstructor
@Validated
public class PortalAuthController {

    private final PortalUserService portalUserService;

    /** 发送邮箱验证码（邮件服务未启用时抛业务异常） */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/code")
    @RateLimiter(key = "'email-code:' + #bo.email", time = 60, count = 3, limitType = LimitType.IP,
            message = "验证码发送太频繁，请稍后再试")
    public void sendCode(@Valid @RequestBody EmailCodeBO bo) {
        portalUserService.sendCode(bo);
    }

    /** 邮箱登录：验证码方式首次自动注册，或邮箱+密码方式 */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/login")
    public PortalLoginVO login(@Valid @RequestBody PortalLoginBO bo, HttpServletRequest request) {
        return portalUserService.login(bo, IpUtils.getClientIp(request));
    }

    /** 邮箱注册（注册开关开启时可用） */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/register")
    @RateLimiter(key = "'register:' + #bo.email", time = 60, count = 5, limitType = LimitType.IP,
            message = "操作太频繁，请稍后再试")
    public PortalLoginVO register(@Valid @RequestBody PortalRegisterBO bo, HttpServletRequest request) {
        return portalUserService.register(bo, IpUtils.getClientIp(request));
    }

    /** 退出登录 */
    @SaCheckLogin
    @PostMapping("/logout")
    public void logout() {
        portalUserService.logout();
    }

    /** 当前登录用户 */
    @SaCheckLogin
    @GetMapping("/current")
    public PortalLoginVO current() {
        return portalUserService.currentUser();
    }

    /** 当前登录用户的 RSA 公钥（Base64），供前端加密请求签名 */
    @SaCheckLogin
    @GetMapping("/public-key")
    public String publicKey() {
        return portalUserService.currentPublicKey();
    }

    /** 设置/修改密码 */
    @SaCheckLogin
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/password")
    public void setPassword(@Valid @RequestBody SetPasswordBO bo) {
        portalUserService.setPassword(bo);
    }

    /** 修改用户名（昵称），受冷却期限制（默认 1 天一次） */
    @SaCheckLogin
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/nickname")
    public void updateNickname(@Valid @RequestBody UpdateNicknameBO bo) {
        portalUserService.updateNickname(bo.getNickname());
    }

    /** 前台公开配置（匿名评论开关、注册开关） */
    @GetMapping("/config")
    public PortalConfigVO config() {
        return portalUserService.config();
    }

    /**
     * 上传并更新当前登录用户的头像。
     *
     * @param file 表单字段名 file，JPG/PNG/WebP，≤2MB
     * @return 可访问的头像 URL（字符串，由全局 Result 包装）
     */
    @SaCheckLogin
    @PostMapping("/avatar")
    @RateLimiter(key = "'portal-avatar'", time = 60, count = 10,
            limitType = LimitType.IP, message = "上传过于频繁，请稍后再试")
    public String updateAvatar(@RequestParam("file") MultipartFile file) {
        return portalUserService.updateAvatar(file);
    }
}
