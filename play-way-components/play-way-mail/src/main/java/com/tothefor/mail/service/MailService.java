package com.tothefor.mail.service;

import java.util.Map;

/** 邮件发送通用服务接口 */
public interface MailService {

    /**
     * 使用默认邮件模板发送 HTML 邮件：通用标题、站点名称由模板动态填充。
     *
     * @param to      收件邮箱
     * @param subject 邮件主题
     * @param title   正文标题（为空则用配置默认标题）
     * @param content 正文 HTML
     * @return true=已真实发送，false=日志兜底
     */
    boolean sendTemplate(String to, String subject, String title, String content);

    /**
     * 使用默认邮件模板发送 HTML 邮件：邮件主题按“站点名称 - 标题”自动生成（动态填充）。
     *
     * @param to      收件邮箱
     * @param title   正文标题（为空则用配置默认标题）
     * @param content 正文 HTML
     * @return true=已真实发送，false=日志兜底
     */
    boolean sendTemplate(String to, String title, String content);

    /**
     * 使用自定义邮件模板发送 HTML 邮件。
     *
     * @param to           收件邮箱
     * @param subject      邮件主题
     * @param templateName 模板名（不含前缀与后缀，如 verify-code）
     * @param variables    模板变量（可覆盖 siteName/title 等通用变量）
     * @return true=已真实发送，false=日志兜底
     */
    boolean sendTemplate(String to, String subject, String templateName, Map<String, Object> variables);

    /**
     * 发送 HTML 邮件。
     *
     * @param to      收件邮箱
     * @param subject 邮件主题
     * @param content HTML 内容
     * @return true=已真实发送，false=未配置 SMTP 或发送失败（已降级为日志兜底）
     */
    boolean sendHtml(String to, String subject, String content);

    /**
     * 发送纯文本邮件。
     *
     * @param to      收件邮箱
     * @param subject 邮件主题
     * @param content 文本内容
     * @return true=已真实发送，false=未配置 SMTP 或发送失败（已降级为日志兜底）
     */
    boolean sendText(String to, String subject, String content);
}
