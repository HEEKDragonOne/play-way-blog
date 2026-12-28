package com.tothefor.marketing.service;

import com.tothefor.marketing.vo.DailyLoginPrizeVO;

/** 前台每日登录奖励业务 */
public interface MarketingDailyLoginService {

    /**
     * 发放当前用户的每日登录奖励，当天已中奖则返回 null
     *
     * @param userId 用户业务 ID
     */
    DailyLoginPrizeVO claim(String userId);
}
