package com.tothefor.core.util;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.asymmetric.KeyType;
import cn.hutool.crypto.asymmetric.RSA;
import cn.hutool.crypto.asymmetric.Sign;
import cn.hutool.crypto.asymmetric.SignAlgorithm;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.HashMap;
import java.util.Map;

/** RSA 非对称密钥工具：生成用户独立密钥对，并提供签名/验签、加解密能力 */
public final class RsaKeyUtils {

    /** RSA 密钥位数 */
    private static final int KEY_SIZE = 2048;

    private RsaKeyUtils() {
    }

    /**
     * 生成一对 RSA 密钥（2048 位）。
     *
     * @return 包含 {@code privateKey} / {@code publicKey}（均为 Base64 字符串）的 Map
     */
    public static Map<String, String> generateKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(KEY_SIZE);
            KeyPair keyPair = generator.generateKeyPair();
            Map<String, String> result = new HashMap<>(2);
            result.put("privateKey", Base64.encode(keyPair.getPrivate().getEncoded()));
            result.put("publicKey", Base64.encode(keyPair.getPublic().getEncoded()));
            return result;
        } catch (Exception e) {
            throw new IllegalStateException("生成 RSA 密钥对失败", e);
        }
    }

    /**
     * 使用私钥签名（SHA256withRSA）。
     *
     * @param content          明文
     * @param privateKeyBase64 PKCS#8 私钥 Base64
     * @return 签名 Base64
     */
    public static String sign(String content, String privateKeyBase64) {
        byte[] sign = new Sign(SignAlgorithm.SHA256withRSA, privateKeyBase64, null)
                .sign(StrUtil.bytes(content, StandardCharsets.UTF_8));
        return Base64.encode(sign);
    }

    /**
     * 使用公钥验签。
     */
    public static boolean verify(String content, String signBase64, String publicKeyBase64) {
        return new Sign(SignAlgorithm.SHA256withRSA, null, publicKeyBase64)
                .verify(StrUtil.bytes(content, StandardCharsets.UTF_8), Base64.decode(signBase64));
    }

    /**
     * 公钥加密，返回 Base64 密文。
     */
    public static String encryptByPublic(String content, String publicKeyBase64) {
        RSA rsa = new RSA(null, publicKeyBase64);
        return Base64.encode(rsa.encrypt(StrUtil.bytes(content, StandardCharsets.UTF_8), KeyType.PublicKey));
    }

    /**
     * 私钥解密。
     */
    public static String decryptByPrivate(String cipherBase64, String privateKeyBase64) {
        RSA rsa = new RSA(privateKeyBase64, null);
        return StrUtil.str(rsa.decrypt(Base64.decode(cipherBase64), KeyType.PrivateKey), StandardCharsets.UTF_8);
    }
}
