package com.tothefor.marketing.controller.blog;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.marketing.service.MarketingFollowService;
import com.tothefor.marketing.vo.MarketingFollowVO;
import com.tothefor.satoken.core.domain.LoginUser;
import com.tothefor.satoken.utils.LoginHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 博客前台用户关注接口 */
@RestController
@RequestMapping("/api/blog/marketing/follow")
@RequiredArgsConstructor
public class MarketingFollowController {

    private final MarketingFollowService marketingFollowService;

    /** 查询目标用户的粉丝数、关注数与当前用户是否已关注 */
    @GetMapping("/profile")
    public MarketingFollowVO profile(@RequestParam String userId) {
        return marketingFollowService.profile(currentUserIdOrNull(), userId);
    }

    /** 关注指定用户 */
    @SaCheckLogin
    @PostMapping("/{targetUserId}")
    public void follow(@PathVariable String targetUserId) {
        marketingFollowService.follow(requireUserId(), targetUserId);
    }

    /** 取消关注指定用户 */
    @SaCheckLogin
    @DeleteMapping("/{targetUserId}")
    public void unfollow(@PathVariable String targetUserId) {
        marketingFollowService.unfollow(requireUserId(), targetUserId);
    }

    private String currentUserIdOrNull() {
        LoginUser loginUser = LoginHelper.getLoginUser();
        return loginUser == null || loginUser.getUserId() == null
                ? null : String.valueOf(loginUser.getUserId());
    }

    private String requireUserId() {
        String userId = currentUserIdOrNull();
        if (userId == null) {
            throw new BizRuntimeException(BizErrors.E23000009);
        }
        return userId;
    }
}
