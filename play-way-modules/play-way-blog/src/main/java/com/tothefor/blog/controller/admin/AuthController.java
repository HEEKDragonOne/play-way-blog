package com.tothefor.blog.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import cn.hutool.extra.servlet.JakartaServletUtil;
import com.tothefor.blog.pojo.bo.LoginBO;
import com.tothefor.blog.service.BlogUserService;
import com.tothefor.blog.pojo.vo.LoginVO;
import com.tothefor.core.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 后台认证接口：登录、退出、当前用户 */
@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
public class AuthController {

    private final BlogUserService blogUserService;

    /**
     * 后台登录。
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/login")
    public LoginVO login(@RequestBody LoginBO bo, HttpServletRequest request) {
        String ip = JakartaServletUtil.getClientIP(request);
        return blogUserService.login(bo, ip);
    }

    /**
     * 退出登录。
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        blogUserService.logout();
        return Result.success();
    }

    /**
     * 获取当前登录用户信息。
     */
    @GetMapping("/current")
    public LoginVO current() {
        return blogUserService.currentUser();
    }
}
