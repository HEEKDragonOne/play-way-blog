package com.tothefor.core.service;

/** 当前登录用户的 RSA 密钥提供者 */
public interface SignatureKeyProvider {

    /** 当前登录用户的 RSA 密钥对 */
    SignatureKeyPair currentKeyPair();
}
