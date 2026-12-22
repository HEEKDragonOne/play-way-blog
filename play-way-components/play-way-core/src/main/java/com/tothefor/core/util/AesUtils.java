package com.tothefor.core.util;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.crypto.symmetric.AES;

import java.nio.charset.StandardCharsets;

/** AES 对称加密工具：用于用应用主密钥加密用户 RSA 私钥后再落库 */
public final class AesUtils {

    private AesUtils() {
    }

    /**
     * 使用应用主密钥加密明文。
     *
     * @param content 明文
     * @param secret  应用主密钥（任意长度）
     * @return Base64 密文
     */
    public static String encrypt(String content, String secret) {
        if (content == null) {
            return null;
        }
        return aes(secret).encryptBase64(content);
    }

    /**
     * 使用应用主密钥解密密文。
     *
     * @param cipherBase64 Base64 密文
     * @param secret       应用主密钥（任意长度）
     * @return 明文
     */
    public static String decrypt(String cipherBase64, String secret) {
        if (StrUtil.isBlank(cipherBase64)) {
            return null;
        }
        return StrUtil.str(aes(secret).decrypt(cipherBase64), StandardCharsets.UTF_8);
    }

    /** 由应用主密钥派生固定 32 字节 AES 密钥 */
    private static AES aes(String secret) {
        byte[] key = DigestUtil.sha256(StrUtil.emptyToDefault(secret, "playway"));
        return SecureUtil.aes(key);
    }
}
