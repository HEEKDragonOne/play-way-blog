package com.tothefor.core.aspectj;

import cn.hutool.crypto.SecureUtil;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.annotation.ApiSignature;
import com.tothefor.core.filter.ApiSignatureRequestWrapper;
import com.tothefor.core.service.RedisService;
import com.tothefor.core.service.SignatureKeyPair;
import com.tothefor.core.service.SignatureKeyProvider;
import com.tothefor.core.util.RsaKeyUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;

/** RSA 公钥加密签名校验切面 */
@Aspect
public class ApiSignatureAspect {

    /** 签名时间戳请求头（毫秒） */
    public static final String HEADER_TIMESTAMP = "X-Sign-Timestamp";
    /** 签名随机串请求头 */
    public static final String HEADER_NONCE = "X-Sign-Nonce";
    /** 签名密文请求头（Base64） */
    public static final String HEADER_SIGN = "X-Sign";

    private static final String NONCE_KEY_PREFIX = "api_signature:nonce:";
    private static final int MIN_NONCE_LENGTH = 8;
    private static final int MAX_NONCE_LENGTH = 128;

    private final RedisService redisService;
    private final ObjectProvider<SignatureKeyProvider> keyProviderProvider;

    public ApiSignatureAspect(RedisService redisService, ObjectProvider<SignatureKeyProvider> keyProviderProvider) {
        this.redisService = redisService;
        this.keyProviderProvider = keyProviderProvider;
    }

    /** 规范化待签名内容：method、uri、timestamp、nonce、body 按换行拼接 */
    public static String buildCanonical(String method, String uri, String timestamp, String nonce, String body) {
        return String.join("\n", method.toUpperCase(), uri, timestamp, nonce, body == null ? "" : body);
    }

    @Before("@annotation(apiSignature)")
    public void doBefore(ApiSignature apiSignature) {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return;
        }
        HttpServletRequest request = attributes.getRequest();
        String timestamp = request.getHeader(HEADER_TIMESTAMP);
        String nonce = request.getHeader(HEADER_NONCE);
        String sign = request.getHeader(HEADER_SIGN);
        if (!hasText(timestamp) || !hasText(nonce) || !hasText(sign)) {
            throw new BizRuntimeException(BizErrors.E23000011);
        }
        if (nonce.length() < MIN_NONCE_LENGTH || nonce.length() > MAX_NONCE_LENGTH) {
            throw new BizRuntimeException(BizErrors.E23000011);
        }
        long expireSeconds = apiSignature.expireSeconds();
        long ts;
        try {
            ts = Long.parseLong(timestamp.trim());
        } catch (NumberFormatException e) {
            throw new BizRuntimeException(BizErrors.E23000012);
        }
        if (Math.abs(System.currentTimeMillis() - ts) > expireSeconds * 1000L) {
            throw new BizRuntimeException(BizErrors.E23000012);
        }

        SignatureKeyProvider keyProvider = keyProviderProvider.getIfAvailable();
        SignatureKeyPair keyPair = keyProvider == null ? null : keyProvider.currentKeyPair();
        if (keyPair == null || !hasText(keyPair.publicKey()) || !hasText(keyPair.privateKey())) {
            throw new BizRuntimeException(BizErrors.E23000014);
        }
        String nonceKey = NONCE_KEY_PREFIX + SecureUtil.md5(keyPair.publicKey()) + ":" + nonce;
        if (!Boolean.TRUE.equals(redisService.setIfAbsent(nonceKey, "", Duration.ofSeconds(expireSeconds * 2)))) {
            throw new BizRuntimeException(BizErrors.E23000015);
        }
        try {
            String privateKey = keyPair.privateKey();
            String body = request instanceof ApiSignatureRequestWrapper wrapper ? wrapper.getBodyText() : "";
            String expected = buildCanonical(request.getMethod(), request.getRequestURI(),
                    timestamp.trim(), nonce.trim(), body);
            String decrypted;
            try {
                decrypted = RsaKeyUtils.decryptByPrivateOaep(sign.trim(), privateKey);
            } catch (Exception e) {
                throw new BizRuntimeException(BizErrors.E23000013);
            }
            if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                    decrypted.getBytes(StandardCharsets.UTF_8))) {
                throw new BizRuntimeException(BizErrors.E23000013);
            }
        } catch (RuntimeException e) {
            redisService.delete(nonceKey);
            throw e;
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
