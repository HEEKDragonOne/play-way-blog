package com.tothefor.mail.service.impl;

import com.tothefor.mail.config.MailProperties;
import com.tothefor.mail.service.MailTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.HashMap;
import java.util.Map;

/** 邮件模板渲染服务实现 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailTemplateServiceImpl implements MailTemplateService {

    private final MailProperties properties;
    private final TemplateEngine mailTemplateEngine;

    @Override
    public String render(String templateName, Map<String, Object> variables) {
        Context context = new Context();
        MailProperties.Template t = properties.getTemplate();
        // 通用变量：站点名称、标题等，实现动态填充
        context.setVariable("siteName", t.getSiteName());
        context.setVariable("title", t.getTitle());
        if (t.getVariables() != null) {
            t.getVariables().forEach(context::setVariable);
        }
        // 业务变量覆盖通用变量
        if (variables != null) {
            variables.forEach(context::setVariable);
        }
        return mailTemplateEngine.process(templateName, context);
    }

    @Override
    public String renderDefault(String title, String content) {
        Map<String, Object> variables = new HashMap<>();
        if (StringUtils.hasText(title)) {
            variables.put("title", title);
        }
        variables.put("content", content);
        return render(properties.getTemplate().getDefaultName(), variables);
    }

    @Override
    public String defaultTemplateName() {
        return properties.getTemplate().getDefaultName();
    }
}
