package com.tothefor.marketing.vo;

import lombok.Data;

import java.io.Serializable;

/** 前台用户关注统计出参 */
@Data
public class MarketingFollowVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 粉丝数（关注该用户的人数） */
    private long followerCount;

    /** 关注数（该用户关注的人数） */
    private long followingCount;

    /** 当前登录用户是否已关注该用户 */
    private boolean followed;
}
