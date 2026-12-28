package com.tothefor.marketing.controller.blog;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.tothefor.marketing.service.MarketingDailyLoginService;
import com.tothefor.marketing.vo.DailyLoginPrizeVO;
import com.tothefor.satoken.core.domain.LoginUser;
import com.tothefor.satoken.utils.LoginHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 博客前台每日登录奖励接口 */
@RestController
@RequestMapping("/api/blog/marketing/daily-login")
@RequiredArgsConstructor
public class MarketingDailyLoginController {

    private final MarketingDailyLoginService marketingDailyLoginService;

    /** 领取当日登录奖励，当天已中奖则返回 null */
    @SaCheckLogin
    @PostMapping("/claim")
    public DailyLoginPrizeVO claim() {
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null || loginUser.getUserId() == null) return null;
        return marketingDailyLoginService.claim(String.valueOf(loginUser.getUserId()));
    }
}
