package com.tothefor.core.aspectj;

import cn.hutool.core.util.StrUtil;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.annotation.RateLimiter;
import com.tothefor.core.enums.LimitType;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateIntervalUnit;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.context.expression.BeanFactoryResolver;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.ParserContext;
import org.springframework.expression.common.TemplateParserContext;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.net.InetAddress;

import static cn.hutool.extra.servlet.JakartaServletUtil.getClientIP;

/** 限流切面 */
@Slf4j
@Aspect
public class RateLimiterAspect implements BeanFactoryAware {

    /** 限流缓存 key 前缀 */
    private static final String RATE_LIMIT_KEY = "rate_limit:";

    /** SpEL 解析器 */
    private static final ExpressionParser PARSER = new SpelExpressionParser();

    /** SpEL 模板上下文 */
    private static final ParserContext PARSER_CONTEXT = new TemplateParserContext();

    /** 方法参数解析器 */
    private static final ParameterNameDiscoverer PND = new DefaultParameterNameDiscoverer();

    /** 本机实例标识，用于 CLUSTER 类型限流 */
    private static final String INSTANCE_ID = resolveInstanceId();

    private final RedissonClient redissonClient;

    private BeanFactory beanFactory;

    public RateLimiterAspect(RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
    }

    @Override
    public void setBeanFactory(BeanFactory beanFactory) throws BeansException {
        this.beanFactory = beanFactory;
    }

    @Before("@annotation(rateLimiter)")
    public void doBefore(JoinPoint point, RateLimiter rateLimiter) {
        int time = rateLimiter.time();
        int count = rateLimiter.count();
        try {
            String combineKey = getCombineKey(rateLimiter, point);
            // CLUSTER 用 PER_CLIENT（按实例），其余用 OVERALL（全局共享同一令牌桶）
            RateType rateType = rateLimiter.limitType() == LimitType.CLUSTER
                    ? RateType.PER_CLIENT : RateType.OVERALL;
            RRateLimiter limiter = redissonClient.getRateLimiter(combineKey);
            // 仅首次生效：设定速率 count 个令牌 / time 秒
            limiter.trySetRate(rateType, count, time, RateIntervalUnit.SECONDS);
            boolean acquired = limiter.tryAcquire();
            if (!acquired) {
                throw new BizRuntimeException(resolveMessage(rateLimiter.message()));
            }
            log.debug("限流令牌桶 => {}, 窗口(秒) => {}, 缓存key => '{}', 剩余令牌 => {}",
                    count, time, combineKey, limiter.availablePermits());
        } catch (BizRuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new BizRuntimeException("服务器限流异常，请稍候再试");
        }
    }

    /**
     * 解析提示消息，兼容 {@code {i18n.code}} 格式（此处简化为取码内容）。
     */
    private String resolveMessage(String message) {
        if (StrUtil.isNotBlank(message) && message.startsWith("{") && message.endsWith("}")) {
            String code = message.substring(1, message.length() - 1);
            return StrUtil.isBlank(code) ? "请求过于频繁，请稍后再试" : code;
        }
        return message;
    }

    private String getCombineKey(RateLimiter rateLimiter, JoinPoint point) {
        String key = rateLimiter.key();
        if (StrUtil.isNotBlank(key)) {
            MethodSignature signature = (MethodSignature) point.getSignature();
            Method targetMethod = signature.getMethod();
            Object[] args = point.getArgs();
            MethodBasedEvaluationContext context =
                new MethodBasedEvaluationContext(null, targetMethod, args, PND);
            if (beanFactory != null) {
                context.setBeanResolver(new BeanFactoryResolver(beanFactory));
            }
            Expression expression;
            if (key.startsWith(PARSER_CONTEXT.getExpressionPrefix()) && key.endsWith(PARSER_CONTEXT.getExpressionSuffix())) {
                expression = PARSER.parseExpression(key, PARSER_CONTEXT);
            } else {
                expression = PARSER.parseExpression(key);
            }
            key = expression.getValue(context, String.class);
        }
        StringBuilder sb = new StringBuilder(RATE_LIMIT_KEY);
        HttpServletRequest request = getCurrentRequest();
        sb.append(request == null ? "unknown" : request.getRequestURI()).append(":");
        if (rateLimiter.limitType() == LimitType.IP) {
            sb.append(getClientIP(request)).append(":");
        } else if (rateLimiter.limitType() == LimitType.CLUSTER) {
            sb.append(INSTANCE_ID).append(":");
        }
        return sb.append(StrUtil.nullToEmpty(key)).toString();
    }

    private HttpServletRequest getCurrentRequest() {
        ServletRequestAttributes attributes =
            (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes == null ? null : attributes.getRequest();
    }

    private static String resolveInstanceId() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "unknown";
        }
    }
}
