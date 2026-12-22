package com.tothefor.core.aspectj;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.crypto.SecureUtil;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.core.result.Result;
import com.tothefor.core.service.RedisService;
import com.tothefor.core.util.JsonUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.validation.BindingResult;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.Collection;
import java.util.Map;
import java.util.StringJoiner;

/** 防止重复提交切面 */
@Slf4j
@Aspect
public class RepeatSubmitAspect {

    /** 防重缓存 key 前缀 */
    private static final String REPEAT_SUBMIT_KEY = "repeat_submit:";

    /** 常见 token 请求头，按优先级读取 */
    private static final String[] TOKEN_HEADERS = {"Authorization", "satoken", "token"};

    private static final ThreadLocal<String> KEY_CACHE = new ThreadLocal<>();

    private final RedisService redisService;

    public RepeatSubmitAspect(RedisService redisService) {
        this.redisService = redisService;
    }

    @Before("@annotation(repeatSubmit)")
    public void doBefore(JoinPoint point, RepeatSubmit repeatSubmit) {
        long interval = repeatSubmit.timeUnit().toMillis(repeatSubmit.interval());
        if (interval < 1000) {
            throw new BizRuntimeException("重复提交间隔时间不能小于'1'秒");
        }
        HttpServletRequest request = getCurrentRequest();
        if (request == null) {
            // 非 Web 环境（如内部调用）不参与防重
            return;
        }
        String nowParams = argsArrayToString(point.getArgs());
        String url = request.getRequestURI();
        String submitKey = resolveToken(request);
        String hashedKey = SecureUtil.md5(submitKey + ":" + nowParams);
        String cacheRepeatKey = REPEAT_SUBMIT_KEY + url + hashedKey;

        Boolean acquired = redisService.setIfAbsent(cacheRepeatKey, "", Duration.ofMillis(interval));
        if (Boolean.TRUE.equals(acquired)) {
            KEY_CACHE.set(cacheRepeatKey);
        } else {
            throw new BizRuntimeException(resolveMessage(repeatSubmit.message()));
        }
    }

    /**
     * 处理完请求后执行：业务失败时释放防重 key，成功则保留至过期。
     */
    @AfterReturning(pointcut = "@annotation(repeatSubmit)", returning = "jsonResult")
    public void doAfterReturning(JoinPoint joinPoint, RepeatSubmit repeatSubmit, Object jsonResult) {
        try {
            // 仅当明确返回失败结果时释放 key；void/原始类型等正常返回均视为成功，保留至过期。
            if (jsonResult instanceof Result<?> result && !result.isSuccess()) {
                releaseKey();
            }
        } finally {
            // 所有返回类型都必须清理 ThreadLocal，避免线程池线程间残留污染
            KEY_CACHE.remove();
        }
    }

    /**
     * 拦截异常操作：异常时释放防重 key。
     */
    @AfterThrowing(value = "@annotation(repeatSubmit)", throwing = "e")
    public void doAfterThrowing(JoinPoint joinPoint, RepeatSubmit repeatSubmit, Exception e) {
        releaseKey();
        KEY_CACHE.remove();
    }

    private void releaseKey() {
        String key = KEY_CACHE.get();
        if (key != null) {
            redisService.delete(key);
        }
    }

    /**
     * 解析提示消息，兼容 {@code {i18n.code}} 格式（此处简化为取码内容）。
     */
    private String resolveMessage(String message) {
        if (message != null && message.startsWith("{") && message.endsWith("}")) {
            String code = message.substring(1, message.length() - 1);
            return code.isEmpty() ? "请求过于频繁，请勿重复提交" : code;
        }
        return message;
    }

    private String resolveToken(HttpServletRequest request) {
        for (String header : TOKEN_HEADERS) {
            String value = request.getHeader(header);
            if (value != null && !value.isEmpty()) {
                return value;
            }
        }
        // 未登录请求（如前台评论、发验证码）没有 token，用客户端 IP + UA 兜底，
        // 避免不同用户提交相同参数时被误判为同一次重复提交。
        String forwarded = request.getHeader("X-Forwarded-For");
        String ip = forwarded != null && !forwarded.isBlank()
                ? forwarded.split(",")[0].trim()
                : request.getHeader("X-Real-IP");
        if (ip == null || ip.isBlank()) {
            ip = request.getRemoteAddr();
        }
        String ua = request.getHeader("User-Agent");
        return (ip == null ? "" : ip) + "|" + (ua == null ? "" : ua);
    }

    private HttpServletRequest getCurrentRequest() {
        ServletRequestAttributes attributes =
            (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes == null ? null : attributes.getRequest();
    }

    /** 参数拼装 */
    private String argsArrayToString(Object[] paramsArray) {
        StringJoiner params = new StringJoiner(" ");
        if (ArrayUtil.isEmpty(paramsArray)) {
            return params.toString();
        }
        for (Object o : paramsArray) {
            if (ObjectUtil.isNotNull(o) && !isFilterObject(o)) {
                params.add(JsonUtils.toJson(o));
            }
        }
        return params.toString();
    }

    /** 判断是否需要过滤的对象 */
    public boolean isFilterObject(final Object o) {
        Class<?> clazz = o.getClass();
        if (clazz.isArray()) {
            return MultipartFile.class.isAssignableFrom(clazz.getComponentType());
        } else if (Collection.class.isAssignableFrom(clazz)) {
            Collection<?> collection = (Collection<?>) o;
            for (Object value : collection) {
                return value instanceof MultipartFile;
            }
        } else if (Map.class.isAssignableFrom(clazz)) {
            Map<?, ?> map = (Map<?, ?>) o;
            for (Object value : map.values()) {
                return value instanceof MultipartFile;
            }
        }
        return o instanceof MultipartFile || o instanceof HttpServletRequest || o instanceof HttpServletResponse
               || o instanceof BindingResult;
    }
}
