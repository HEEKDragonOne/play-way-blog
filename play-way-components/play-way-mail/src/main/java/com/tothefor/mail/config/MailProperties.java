package com.tothefor.mail.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

/** 邮件发送通用配置 */
@Data
@ConfigurationProperties(prefix = "playway.mail")
public class MailProperties {

    /** 是否发送真实邮件，false 时仅日志兜底 */
    private boolean enabled = false;

    /** SMTP 服务器地址 */
    private String host = "";

    /** SMTP 端口 */
    private Integer port = 465;

    /** SMTP 账号 */
    private String username = "";

    /** SMTP 密码/授权码 */
    private String password = "";

    /**
     * 发件人显示名称（昵称），收件人看到的"发件人"，支持中文，如"墨水记忆"。
     * 注意：这不是邮箱地址，真正的发件地址始终是 username（登录账号），
     * 因为 QQ 等邮箱要求 SMTP 信封发件人必须与登录账号一致，填其它邮箱或文本会导致 502。
     */
    private String from = "";

    /** 是否使用 SSL（465 端口通常为 true，587 为 false） */
    private boolean ssl = true;

    /** 模板渲染配置 */
    private Template template = new Template();

    /** 邮件模板配置：定义模板位置与通用变量 */
    @Data
    public static class Template {

        /** 模板前缀（相对 classpath 根；模板实际位于 classpath:templates/mail/ 下） */
        private String prefix = "templates/mail/";

        /** 模板后缀 */
        private String suffix = ".html";

        /** 默认模板名（不含前缀与后缀），对应 templates/mail/default.html */
        private String defaultName = "default";

        /** 是否开启模板缓存 */
        private boolean cache = true;

        /** 站点/应用名称，注入模板变量 ${siteName} */
        private String siteName = "墨水记忆";

        /** 邮件默认标题，注入模板变量 ${title} */
        private String title = "墨水记忆";

        /** 额外全局变量，注入模板上下文（可被单次发送的变量覆盖） */
        private Map<String, Object> variables = new HashMap<>();
    }
}
