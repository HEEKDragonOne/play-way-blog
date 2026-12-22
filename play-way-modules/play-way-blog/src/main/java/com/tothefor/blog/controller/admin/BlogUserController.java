package com.tothefor.blog.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.blog.pojo.bo.ChangePasswordBO;
import com.tothefor.blog.pojo.bo.UserSaveBO;
import com.tothefor.blog.service.BlogUserService;
import jakarta.validation.Valid;
import com.tothefor.blog.pojo.vo.ResetPasswordVO;
import com.tothefor.blog.pojo.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 后台用户管理接口。所有接口需登录后访问（由 Sa-Token 拦截器保护） */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class BlogUserController {

    private final BlogUserService blogUserService;

    /** 查询用户列表（不含密码摘要、私钥与公钥） */
    @GetMapping("/list")
    public List<UserVO> list() {
        return blogUserService.listUsers();
    }

    /** 当前登录用户的个人信息（不含密码摘要、私钥与公钥） */
    @GetMapping("/profile")
    public UserVO profile() {
        return blogUserService.getProfile();
    }

    /** 修改当前登录用户自己的基本信息（昵称/头像/邮箱/手机） */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/profile")
    public void updateProfile(@RequestBody UserSaveBO bo) {
        blogUserService.updateProfile(bo);
    }

    /** 修改当前登录用户自己的密码（校验旧密码） */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/profile/password")
    public void changePassword(@Valid @RequestBody ChangePasswordBO bo) {
        blogUserService.changePassword(bo.getOldPassword(), bo.getNewPassword());
    }

    /** 新建用户：仅基本信息，密钥对由后端自动生成 */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping
    public Long create(@RequestBody UserSaveBO bo) {
        return blogUserService.createUser(bo);
    }

    /** 编辑用户基本信息 */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{ltUuid}")
    public void update(@PathVariable Long ltUuid, @RequestBody UserSaveBO bo) {
        blogUserService.updateUser(ltUuid, bo);
    }

    /** 删除用户 */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{ltUuid}")
    public void delete(@PathVariable Long ltUuid) {
        blogUserService.deleteUser(ltUuid);
    }

    /** 启用/禁用用户 */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{ltUuid}/status/{status}")
    public void updateStatus(@PathVariable Long ltUuid, @PathVariable Integer status) {
        blogUserService.updateStatus(ltUuid, status);
    }

    /** 重置密码：返回新生成的明文密码（仅此一次） */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/{ltUuid}/reset-password")
    public ResetPasswordVO resetPassword(@PathVariable Long ltUuid) {
        return blogUserService.resetPassword(ltUuid);
    }

    /** 重置登录安全状态：清空登录失败次数与账号锁定 */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/{ltUuid}/reset-login-security")
    public void resetLoginSecurity(@PathVariable Long ltUuid) {
        blogUserService.resetLoginSecurity(ltUuid);
    }
}
