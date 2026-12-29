package com.tothefor.core.constant;

import org.springframework.util.StringUtils;

/** 项目级公共常量 */
public final class CoreConstants {

    /** 默认业务/项目编码：仅创建时前端未传 businessCode 才回填此值 */
    public static final String DEFAULT_BUSINESS_CODE = "tothefor";

    /** 用户等级组件编码：与库内启用活动对应，重命名活动不影响定位 */
    public static final String USER_GRADE_CODE = "LAC25B671";

    /** 前台每日登录奖励奖池编码 */
    public static final String DAILY_LOGIN_POOL_CODE = "ACFAC4746";

    /** 前台每日登录奖励发奖来源编码 */
    public static final String DAILY_LOGIN_SOURCE_CODE = "BLOG_LOGIN";

    /** 等级经验值道具编码：抽中该道具时同步累加到用户等级经验 */
    public static final String GRADE_EXPERIENCE_GOODS_CODE = "G11C716F8";

    /** 前台用户关注组件编码：与库内启用关联组件对应，重命名活动不影响定位 */
    public static final String FOLLOW_RELATION_CODE = "CFEABFBDF";

    /**
     * 创建组件时空值兜底：前端已传业务编码则原样使用，否则回填默认编码
     *
     * @param businessCode 前端传入的业务编码
     */
    public static String defaultBusinessCodeIfBlank(String businessCode) {
        return StringUtils.hasText(businessCode) ? businessCode : DEFAULT_BUSINESS_CODE;
    }

    private CoreConstants() {
    }
}
