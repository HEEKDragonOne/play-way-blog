package com.tothefor.mail.service.impl;

import com.tothefor.mail.config.MailProperties;
import java.io.UnsupportedEncodingException;
import com.tothefor.mail.service.MailService;
import com.tothefor.mail.service.MailTemplateService;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.Properties;

/** 邮件发送通用服务实现 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailServiceImpl implements MailService {

    private final MailProperties properties;
    private final MailTemplateService mailTemplateService;

    @Override
    public boolean sendTemplate(String to, String subject, String title, String content) {
        String html = mailTemplateService.renderDefault(title, content);
        return sendHtml(to, subject, html);
    }

    @Override
    public boolean sendTemplate(String to, String title, String content) {
        String subject = properties.getTemplate().getSiteName() + " - " + title;
        return sendTemplate(to, subject, title, content);
    }

    @Override
    public boolean sendTemplate(String to, String subject, String templateName, Map<String, Object> variables) {
        String html = mailTemplateService.render(templateName, variables);
        return sendHtml(to, subject, html);
    }

    @Override
    public boolean sendHtml(String to, String subject, String content) {
        return send(to, subject, content, "text/html;charset=UTF-8");
    }

    @Override
    public boolean sendText(String to, String subject, String content) {
        return send(to, subject, content, "text/plain;charset=UTF-8");
    }

    private boolean send(String to, String subject, String content, String contentType) {
        if (!properties.isEnabled() || !StringUtils.hasText(properties.getHost())
                || !StringUtils.hasText(properties.getUsername())) {
            logFallback(to, subject, content);
            return false;
        }
        try {
            // 关键：SMTP 信封发件人(MAIL FROM)必须使用登录账号，QQ 等邮箱严格校验，
            // 若与登录账号不一致会在 MAIL FROM 阶段返回 502 Invalid input。
            String account = properties.getUsername();
            Properties props = new Properties();
            props.put("mail.smtp.host", properties.getHost());
            props.put("mail.smtp.port", String.valueOf(properties.getPort()));
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.ssl.enable", String.valueOf(properties.isSsl()));
            props.put("mail.smtp.starttls.enable", String.valueOf(!properties.isSsl()));
            props.put("mail.smtp.connectiontimeout", "10000");
            props.put("mail.smtp.timeout", "10000");
            props.put("mail.smtp.from", account);
            props.put("mail.smtp.localhost", properties.getHost());
            props.put("mail.smtp.ehlo", "true");

            Session session = Session.getInstance(props, new jakarta.mail.Authenticator() {
                @Override
                protected jakarta.mail.PasswordAuthentication getPasswordAuthentication() {
                    return new jakarta.mail.PasswordAuthentication(properties.getUsername(), properties.getPassword());
                }
            });
            MimeMessage message = new MimeMessage(session);
            // From 头：地址固定为登录账号；from 配置仅作显示昵称（支持中文，需 UTF-8 编码）。
            InternetAddress fromAddress;
            if (StringUtils.hasText(properties.getFrom())) {
                try {
                    fromAddress = new InternetAddress(account, properties.getFrom(), "UTF-8");
                } catch (UnsupportedEncodingException e) {
                    fromAddress = new InternetAddress(account);
                }
            } else {
                fromAddress = new InternetAddress(account);
            }
            message.setFrom(fromAddress);
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
            message.setSubject(subject, "UTF-8");
            message.setContent(content, contentType);
            message.setSentDate(new java.util.Date());
            Transport.send(message);
            log.info("邮件已发送至 {}", to);
            return true;
        } catch (MessagingException e) {
            log.error("邮件发送失败，降级为日志兜底。to={}, subject={}", to, subject, e);
            logFallback(to, subject, content);
            return false;
        }
    }

    private void logFallback(String to, String subject, String content) {
        log.info("\n========== [邮件发送-日志兜底] ==========\n收件人: {}\n主  题: {}\n内  容: {}\n=======================================", to, subject, content);
    }
}
