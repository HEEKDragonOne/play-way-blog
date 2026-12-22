package com.tothefor.blog.controller.admin;

import cn.hutool.captcha.AbstractCaptcha;
import cn.hutool.captcha.generator.CodeGenerator;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.tothefor.blog.service.CaptchaVerifyService;
import com.tothefor.captcha.config.CaptchaProperties;
import com.tothefor.captcha.enums.CaptchaCategory;
import com.tothefor.captcha.enums.CaptchaType;
import com.tothefor.captcha.vo.CaptchaVO;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.result.Result;
import com.tothefor.core.service.RedisService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Constructor;
import java.time.Duration;
import java.util.Map;

/** 后台登录验证码接口 */
@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
public class CaptchaController {

    /** 验证码 Redis key 前缀，完整键为 prefix + uuid */
    private static final String CAPTCHA_CODE_KEY = CaptchaVerifyService.CAPTCHA_CODE_KEY;

    /** 验证码有效期（分钟） */
    private static final int CAPTCHA_EXPIRATION = 2;

    private static final ExpressionParser EXPRESSION_PARSER = new SpelExpressionParser();

    private final CaptchaProperties captchaProperties;
    private final RedisService redisService;
    private final ApplicationContext applicationContext;
    private final CaptchaVerifyService captchaVerifyService;

    /**
     * 生成验证码。未启用时仅返回 captchaEnabled=false，前端可跳过校验。
     */
    @GetMapping("/code")
    public CaptchaVO getCode() {
        CaptchaVO vo = new CaptchaVO();
        if (!Boolean.TRUE.equals(captchaProperties.getEnable())) {
            vo.setCaptchaEnabled(false);
            return vo;
        }

        String uuid = IdUtil.simpleUUID();
        String verifyKey = CAPTCHA_CODE_KEY + uuid;

        CaptchaType captchaType = captchaProperties.getType();
        boolean isMath = captchaType == CaptchaType.MATH;
        int length = isMath ? captchaProperties.getNumberLength() : captchaProperties.getCharLength();

        // 按类型创建码生成器（math 用无符号算式生成器，char 用 hutool 随机字符）
        CodeGenerator generator = newCodeGenerator(captchaType, length);

        // 按配置的干扰样式取对应的验证码 Bean
        AbstractCaptcha captcha = resolveCaptcha(captchaProperties.getCategory());
        captcha.setGenerator(generator);
        captcha.createCode();

        String code = captcha.getCode();
        if (isMath) {
            // 算式结果用 SpEL 求值（去掉末尾的 '='）
            Expression exp = EXPRESSION_PARSER.parseExpression(StrUtil.removeSuffix(code, "="));
            code = String.valueOf(exp.getValue());
        }

        redisService.set(verifyKey, code, Duration.ofMinutes(CAPTCHA_EXPIRATION));
        vo.setUuid(uuid);
        // hutool 返回纯 base64，补 data URI 前缀供前端 <img src> 直接渲染
        vo.setImg("data:image/png;base64," + captcha.getImageBase64());
        return vo;
    }

    /**
     * 校验验证码（一次性，校验后即删除）。
     *
     * @param uuid 验证码唯一标识
     * @param code 用户输入的验证码
     */
    @PostMapping("/code/verify")
    public Result<Void> verifyCode(@RequestParam String uuid, @RequestParam String code) {
        captchaVerifyService.verify(uuid, code);
        return Result.success();
    }

    /** 创建码生成器，兼容有参/无参构造 */
    private CodeGenerator newCodeGenerator(CaptchaType type, int length) {
        try {
            Constructor<? extends CodeGenerator> constructor = type.getClazz().getConstructor(int.class);
            return constructor.newInstance(length);
        } catch (NoSuchMethodException e) {
            try {
                return type.getClazz().getConstructor().newInstance();
            } catch (Exception ex) {
                throw new BizRuntimeException("验证码生成器初始化失败");
            }
        } catch (Exception e) {
            throw new BizRuntimeException("验证码生成器初始化失败");
        }
    }

    /** 按干扰样式取对应的验证码 Bean */
    private AbstractCaptcha resolveCaptcha(CaptchaCategory category) {
        Map<String, AbstractCaptcha> captchas = applicationContext.getBeansOfType(AbstractCaptcha.class);
        Class<? extends AbstractCaptcha> target = category.getClazz();
        return captchas.values().stream()
            .filter(target::isInstance)
            .findFirst()
            .orElseThrow(() -> new BizRuntimeException("验证码组件未初始化"));
    }
}
