package com.tothefor.core.aspectj;

import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.annotation.ApiSignature;
import com.tothefor.core.filter.ApiSignatureRequestWrapper;
import com.tothefor.core.service.RedisService;
import com.tothefor.core.service.SignatureKeyPair;
import com.tothefor.core.service.SignatureKeyProvider;
import com.tothefor.core.util.RsaKeyUtils;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiSignatureAspectTest {

    private static final String URI = "/api/blog/score";
    private static final String BODY = "{\"score\":10}";

    private final Map<String, String> redisStore = new HashMap<>();
    private SignatureKeyPair keyPair;
    private ApiSignature annotation;
    private ApiSignatureAspect aspect;
    private HttpServletRequest raw;

    @BeforeEach
    void setUp() {
        Map<String, String> generated = RsaKeyUtils.generateKeyPair();
        keyPair = new SignatureKeyPair(generated.get("publicKey"), generated.get("privateKey"));
        annotation = mock(ApiSignature.class);
        when(annotation.expireSeconds()).thenReturn(180);

        RedisService redisService = mock(RedisService.class);
        when(redisService.setIfAbsent(anyString(), any(), any(Duration.class))).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            if (redisStore.containsKey(key)) return false;
            redisStore.put(key, "");
            return true;
        });
        when(redisService.delete(anyString())).thenAnswer(inv -> redisStore.remove(inv.getArgument(0)) != null);

        @SuppressWarnings("unchecked")
        ObjectProvider<SignatureKeyProvider> provider = mock(ObjectProvider.class);
        SignatureKeyProvider keyProvider = () -> keyPair;
        when(provider.getIfAvailable()).thenReturn(keyProvider);
        aspect = new ApiSignatureAspect(redisService, provider);
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void validSignaturePasses() throws IOException {
        String ts = String.valueOf(System.currentTimeMillis());
        String nonce = "0123456789abcdef";
        initRequest(BODY);
        sign(ts, nonce, BODY);

        aspect.doBefore(annotation);
        assertEquals(1, redisStore.size());
    }

    @Test
    void missingHeaderRejected() throws IOException {
        initRequest(BODY);
        when(raw.getHeader(ApiSignatureAspect.HEADER_SIGN)).thenReturn("cipher");

        assertEquals(BizErrors.E23000011.errorMessage(),
                assertThrows(BizRuntimeException.class, () -> aspect.doBefore(annotation)).getMessage());
    }

    @Test
    void expiredTimestampRejected() throws IOException {
        initRequest(BODY);
        sign(String.valueOf(System.currentTimeMillis() - 200_000L), "0123456789abcdef", BODY);

        assertEquals(BizErrors.E23000012.errorMessage(),
                assertThrows(BizRuntimeException.class, () -> aspect.doBefore(annotation)).getMessage());
    }

    @Test
    void repeatedNonceRejected() throws IOException {
        String ts = String.valueOf(System.currentTimeMillis());
        String nonce = "0123456789abcdef";
        initRequest(BODY);
        sign(ts, nonce, BODY);
        aspect.doBefore(annotation);
        initRequest(BODY);
        sign(ts, nonce, BODY);

        assertEquals(BizErrors.E23000015.errorMessage(),
                assertThrows(BizRuntimeException.class, () -> aspect.doBefore(annotation)).getMessage());
    }

    @Test
    void tamperedBodyRejectedAndNonceReleased() throws IOException {
        String ts = String.valueOf(System.currentTimeMillis());
        String nonce = "0123456789abcdef";
        initRequest("{\"score\":999}");
        sign(ts, nonce, BODY);

        assertEquals(BizErrors.E23000013.errorMessage(),
                assertThrows(BizRuntimeException.class, () -> aspect.doBefore(annotation)).getMessage());
        assertEquals(0, redisStore.size());
    }

    @Test
    void invalidCipherRejected() throws IOException {
        initRequest(BODY);
        when(raw.getHeader(ApiSignatureAspect.HEADER_TIMESTAMP)).thenReturn(String.valueOf(System.currentTimeMillis()));
        when(raw.getHeader(ApiSignatureAspect.HEADER_NONCE)).thenReturn("0123456789abcdef");
        when(raw.getHeader(ApiSignatureAspect.HEADER_SIGN)).thenReturn("not-a-cipher");

        assertEquals(BizErrors.E23000013.errorMessage(),
                assertThrows(BizRuntimeException.class, () -> aspect.doBefore(annotation)).getMessage());
        assertEquals(0, redisStore.size());
    }

    @Test
    void shortNonceRejected() throws IOException {
        initRequest(BODY);
        when(raw.getHeader(ApiSignatureAspect.HEADER_TIMESTAMP)).thenReturn(String.valueOf(System.currentTimeMillis()));
        when(raw.getHeader(ApiSignatureAspect.HEADER_NONCE)).thenReturn("abc");
        when(raw.getHeader(ApiSignatureAspect.HEADER_SIGN)).thenReturn("cipher");

        assertEquals(BizErrors.E23000011.errorMessage(),
                assertThrows(BizRuntimeException.class, () -> aspect.doBefore(annotation)).getMessage());
    }

    private void initRequest(String body) throws IOException {
        raw = mock(HttpServletRequest.class);
        when(raw.getMethod()).thenReturn("POST");
        when(raw.getRequestURI()).thenReturn(URI);
        when(raw.getInputStream()).thenReturn(new ByteArrayServletInputStream(body));
        ApiSignatureRequestWrapper wrapper = new ApiSignatureRequestWrapper(raw);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(wrapper));
    }

    private void sign(String timestamp, String nonce, String signedBody) {
        String canonical = ApiSignatureAspect.buildCanonical("POST", URI, timestamp, nonce, signedBody);
        String cipher = RsaKeyUtils.encryptByPublicOaep(canonical, keyPair.publicKey());
        when(raw.getHeader(ApiSignatureAspect.HEADER_TIMESTAMP)).thenReturn(timestamp);
        when(raw.getHeader(ApiSignatureAspect.HEADER_NONCE)).thenReturn(nonce);
        when(raw.getHeader(ApiSignatureAspect.HEADER_SIGN)).thenReturn(cipher);
    }

    private static class ByteArrayServletInputStream extends ServletInputStream {

        private final ByteArrayInputStream in;

        ByteArrayServletInputStream(String body) {
            this.in = new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public boolean isFinished() {
            return in.available() == 0;
        }

        @Override
        public boolean isReady() {
            return true;
        }

        @Override
        public void setReadListener(ReadListener readListener) {
        }

        @Override
        public int read() {
            return in.read();
        }
    }
}
