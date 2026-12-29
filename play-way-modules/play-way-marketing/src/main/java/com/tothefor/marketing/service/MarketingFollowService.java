package com.tothefor.marketing.service;

import com.tothefor.marketing.vo.MarketingFollowVO;

/** 前台用户关注业务 */
public interface MarketingFollowService {

    /** 查询目标用户的粉丝数、关注数与当前用户是否已关注 */
    MarketingFollowVO profile(String currentUserId, String targetUserId);

    /** 关注目标用户（已关注时幂等返回） */
    void follow(String currentUserId, String targetUserId);

    /** 取消关注目标用户 */
    void unfollow(String currentUserId, String targetUserId);
}
