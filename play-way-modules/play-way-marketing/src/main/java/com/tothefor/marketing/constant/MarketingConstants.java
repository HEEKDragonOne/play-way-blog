package com.tothefor.marketing.constant;

import org.springframework.util.StringUtils;

/**
 * 营销模块公共常量。
 *
 * @author DragonOne
 * @since 1.0.0
 */
public final class MarketingConstants {

    /**
     * 当前项目默认业务/项目编码：仅创建时前端未传 businessCode 才回填此值。
     */
    public static final String DEFAULT_BUSINESS_CODE = "tothefor";

    /**
     * 创建组件时空值兜底：前端已传业务编码则原样使用，否则回填默认编码。
     *
     * @param businessCode 前端传入的业务编码
     * @return 实际生效的业务编码
     */
    public static String defaultBusinessCodeIfBlank(String businessCode) {
        return StringUtils.hasText(businessCode) ? businessCode : DEFAULT_BUSINESS_CODE;
    }

    private MarketingConstants() {
    }
}
