package com.tothefor.core.util;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RsaKeyUtilsTest {

    @Test
    void oaepEncryptAndDecrypt() {
        Map<String, String> keyPair = RsaKeyUtils.generateKeyPair();
        String plain = "POST\n/api/blog/score\n1766000000000\n0123456789abcdef\n{\"score\":10}";

        String cipher = RsaKeyUtils.encryptByPublicOaep(plain, keyPair.get("publicKey"));
        assertEquals(plain, RsaKeyUtils.decryptByPrivateOaep(cipher, keyPair.get("privateKey")));
    }

    @Test
    void oaepDecryptFailsWithOtherPrivateKey() {
        Map<String, String> pairA = RsaKeyUtils.generateKeyPair();
        Map<String, String> pairB = RsaKeyUtils.generateKeyPair();
        String cipher = RsaKeyUtils.encryptByPublicOaep("hello", pairA.get("publicKey"));

        assertThrows(IllegalStateException.class,
                () -> RsaKeyUtils.decryptByPrivateOaep(cipher, pairB.get("privateKey")));
    }
}
