package com.tothefor.core.service;

/** 当前登录用户的 RSA 密钥对（私钥已解密，PKCS#8 Base64） */
public record SignatureKeyPair(String publicKey, String privateKey) {
}
