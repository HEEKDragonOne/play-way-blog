package com.tothefor.mail.service;

import java.util.Map;

/** 邮件模板渲染服务接口 */
public interface MailTemplateService {

    /**
     * 渲染指定模板。
     *
     * @param templateName 模板名（不含前缀与后缀，如 default / verify-code）
     * @param variables    业务变量，优先级高于通用变量
     * @return 渲染后的 HTML
     */
    String render(String templateName, Map<String, Object> variables);

    /**
     * 使用默认模板渲染：把业务正文放入 ${content}，标题可选覆盖。
     *
     * @param title   邮件标题，为空则用配置默认标题
     * @param content 正文 HTML（默认模板以 th:utext 输出）
     * @return 渲染后的 HTML
     */
    String renderDefault(String title, String content);

    /** 获取配置中的默认模板名 */
    String defaultTemplateName();
}
