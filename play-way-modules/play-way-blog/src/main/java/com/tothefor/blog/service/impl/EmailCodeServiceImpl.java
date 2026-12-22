package com.tothefor.blog.service.impl;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.tothefor.blog.config.PortalProperties;
import com.tothefor.blog.constant.PortalConstants;
import com.tothefor.blog.service.EmailCodeService;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.service.RedisService;
import com.tothefor.mail.service.MailService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;

/** 前台邮箱验证码服务实现 */
@Service
@RequiredArgsConstructor
public class EmailCodeServiceImpl implements EmailCodeService {

    private final RedisService redisService;
    private final PortalProperties portalProperties;
    private final MailService mailService;

    @Override
    public String sendCode(String email, String scene) {
        String code = RandomUtil.randomNumbers(portalProperties.getCodeLength());
        String key = buildKey(email, scene);
        redisService.set(key, code, Duration.ofMinutes(portalProperties.getCodeTtlMinutes()));
        // 重新发送即重置错误尝试计数，避免上一次的错误次数累加到新验证码上
        redisService.delete(buildAttemptKey(email, scene));
        sendVerifyCodeMail(email, code);
        return code;
    }

    @Override
    public void verify(String email, String scene, String code) {
        String key = buildKey(email, scene);
        String cached = redisService.get(key, String.class);
        if (!StrUtil.isNotBlank(cached)) {
            throw new BizRuntimeException("验证码已过期，请重新获取");
        }
        // 校验成功：立即删除，防止同一验证码被重复使用
        if (cached.equalsIgnoreCase(StrUtil.trim(code))) {
            redisService.delete(key);
            redisService.delete(buildAttemptKey(email, scene));
            return;
        }
        // 校验失败：保留验证码允许纠错，但累计错误次数，超限后作废
        String attemptKey = buildAttemptKey(email, scene);
        Duration ttl = Duration.ofMinutes(portalProperties.getCodeTtlMinutes());
        redisService.setIfAbsent(attemptKey, 0, ttl);
        Long attempts = redisService.increment(attemptKey);
        if (attempts == null) {
            attempts = 1L;
        }
        int maxAttempts = portalProperties.getCodeMaxAttempts();
        if (attempts >= maxAttempts) {
            redisService.delete(key);
            redisService.delete(attemptKey);
            throw new BizRuntimeException("验证码错误次数过多，请重新获取");
        }
        throw new BizRuntimeException("验证码错误，还可尝试 " + (maxAttempts - attempts) + " 次");
    }

    /** 校验邮箱格式（简单规则，配合前端校验） */
    public static boolean isEmail(String email) {
        return StrUtil.isNotBlank(email) && email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    }

    /** 使用通用模块的默认邮件模板发送验证码，背景站点名称/标题由模板动态填充 */
    private void sendVerifyCodeMail(String email, String code) {
        String title = "邮箱验证码";
        String content = "<p>本次操作的验证码为：</p>"
                + "<p style='font-size:28px;font-weight:bold;color:#30a9de;letter-spacing:2px;'>" + code + "</p>"
                + "<p>验证码 " + portalProperties.getCodeTtlMinutes() + " 分钟内有效，请勿转发给他人。</p>";
        mailService.sendTemplate(email, title, content);
    }

    private String buildKey(String email, String scene) {
        return PortalConstants.EMAIL_CODE_KEY + StrUtil.nullToEmpty(scene) + ":" + StrUtil.nullToEmpty(email).toLowerCase();
    }

    private String buildAttemptKey(String email, String scene) {
        return PortalConstants.EMAIL_CODE_ATTEMPT_KEY + StrUtil.nullToEmpty(scene) + ":" + StrUtil.nullToEmpty(email).toLowerCase();
    }
}
