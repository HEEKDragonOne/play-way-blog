package com.tothefor.blog.constant;

/** 前台用户体系常量 */
public final class PortalConstants {

    private PortalConstants() {
    }

    /** 是否开启匿名评论的配置键（默认关闭：未登录必须登录后才能评论） */
    public static final String KEY_COMMENT_ANONYMOUS = "comment_anonymous";

    /** 是否开启注册的配置键（默认开启） */
    public static final String KEY_REGISTER_ENABLED = "register_enabled";

    /** 是否开启 JEV 评论自动审核的配置键（默认关闭：提交后一律待人工审核） */
    public static final String KEY_COMMENT_AUTO_MODERATE = "comment_auto_moderate";

    /** 是否开启文件柜分享的配置键（默认开启：关闭后禁止寄件，取件不受影响） */
    public static final String KEY_CABINET_ENABLED = "cabinet_enabled";

    /** 是否允许匿名使用文件柜分享的配置键（默认关闭：未登录必须先登录） */
    public static final String KEY_CABINET_ANONYMOUS = "cabinet_anonymous";

    /** 评论被 JEV 判定违规时的拒绝备注前缀（写入 content 之外的日志留痕，不改原文） */
    public static final String COMMENT_REJECT_REASON_PREFIX = "[JEV-auto-reject] ";

    /** 前台用户角色标识（与后台 admin 区分，共用 blog_user 表） */
    public static final String ROLE_USER = "user";

    /** 后台管理员角色标识 */
    public static final String ROLE_ADMIN = "admin";

    /** 邮箱验证码 Redis key 前缀，完整键为 prefix + scene + ":" + email */
    public static final String EMAIL_CODE_KEY = "portal:email:code:";

    /** 邮箱验证码错误尝试计数 key 前缀，完整键为 prefix + scene + ":" + email */
    public static final String EMAIL_CODE_ATTEMPT_KEY = "portal:email:attempt:";

    /** 用户名修改冷却 key 前缀，完整键为 prefix + ltUuid */
    public static final String NICKNAME_COOLDOWN_KEY = "portal:nickname:cooldown:";

    /** 场景：登录（首次登录自动注册） */
    public static final String SCENE_LOGIN = "login";

    /** 场景：注册 */
    public static final String SCENE_REGISTER = "register";

    /** 场景：设置/重置密码 */
    public static final String SCENE_PASSWORD = "password";
}
