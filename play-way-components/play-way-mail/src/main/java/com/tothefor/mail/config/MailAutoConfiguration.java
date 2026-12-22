package com.tothefor.mail.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/** 邮件模块自动配置：注册通用邮件服务、模板渲染服务并绑定 playway.mail 配置 */
@AutoConfiguration
@EnableConfigurationProperties(MailProperties.class)
@ComponentScan(basePackages = {"com.tothefor.mail.service", "com.tothefor.mail.service.impl"})
public class MailAutoConfiguration {

    /**
     * 邮件模板解析器：按配置从 classpath:templates 下加载模板。
     * 独立的 Bean 名称，避免与项目其它 Thymeleaf TemplateEngine 冲突。
     */
    @Bean(name = "mailTemplateResolver")
    public ClassLoaderTemplateResolver mailTemplateResolver(MailProperties properties) {
        MailProperties.Template t = properties.getTemplate();
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix(t.getPrefix());
        resolver.setSuffix(t.getSuffix());
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        resolver.setCacheable(t.isCache());
        return resolver;
    }

    /** 邮件专用模板引擎，仅装配上面的模板解析器 */
    @Bean(name = "mailTemplateEngine")
    public TemplateEngine mailTemplateEngine(ClassLoaderTemplateResolver mailTemplateResolver) {
        TemplateEngine engine = new TemplateEngine();
        engine.setTemplateResolver(mailTemplateResolver);
        return engine;
    }
}
