package com.tothefor.core.util;

import cn.hutool.crypto.SecureUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 通用验签工具类，所有接口统一使用该签名规则
 * <p>
 * appKey：
 * appSecret：
 *
 * sign：
 * 仅对 业务参数 进行升序排序，最后再拼接上字符串 as 以及 appSecret 的值。
 * 例如请求参数：
 * {
 * "ak": "148ed7b432682aead648e578",
 * "sign": "923e777820ff4f6208069518b719d13d",
 * "timestamp": 1780887907144,
 * "pageNum": 1,
 * "pageSize": 10
 * }
 * 对业务参数排序处理：pageNum1pageSize10timestamp1780887907144
 * 拼接appSecret：
 * pageNum1pageSize10timestamp1780887907144ascafd0df418147273d0b3c50a43be124528a15c
 * f74ad369f85a595dd56c46ffe6
 * 然后进行md5签名（32位小写）：923e777820ff4f6208069518b719d13d
 */

@Slf4j
public class SignUtils {

    /**
     * 生成签名
     *
     * @param params    所有请求参数（包含appId、timestamp）
     * @param appSecret 用户专属密钥
     * @return md5签名串
     */
    public static String generateSign(Map<String, Object> params, String appSecret) {
        // 1. 字典序排序
        TreeMap<String, Object> sortMap = new TreeMap<>(params);
        StringBuilder signStr = new StringBuilder();
        sortMap.forEach((k, v) -> signStr.append(k).append(v));
        signStr.append("as").append(appSecret);
        String sign = DigestUtils.md5DigestAsHex(signStr.toString().getBytes(StandardCharsets.UTF_8));
        log.info("appSecret={}; sign={}; signStr={}; sortParams={}", appSecret, sign, signStr, sortMap);

        // 4. MD5 32位小写
        return sign;
    }

    /**
     * 校验签名
     */
    public static boolean verifySign(Map<String, Object> params, String sign, String appSecret) {
        String targetSign = generateSign(params, appSecret);
        return targetSign.equals(sign);
    }

    /**
     * 生成 appKey（公开标识，新增）
     */
    public static String generateAppKey() {
        // 生成 24 位安全、唯一、无规律的 appKey
        return SecureUtil.md5(UUID.randomUUID().toString()).substring(0, 24);
    }

    /**
     * 生成 64位 超长 appSecret（更高安全等级，可选）
     */
    public static String generateAppSecret64() {
        // 修复：UUID先转字符串，再拼接时间戳
        String uuidStr = UUID.randomUUID().toString();
        String timestampStr = String.valueOf(System.nanoTime());
        return SecureUtil.sha256(uuidStr + timestampStr);
    }

    public static void main(String[] args) {
        System.out.println(generateAppKey());
        System.out.println(generateAppSecret64());

        Date now = new Date();
        long time = now.getTime();
//        long time = 1780887907144L;
        System.out.println(time);
        Map<String, Object> params = new HashMap<>();
        params.put("timestamp", time);
        params.put("pageNum", 1);
        params.put("pageSize", 10);
        params.put("docDate", "2026-05-25");
        String sign = generateSign(params, "cafd0df418147273d0b3c50a43be124528a15cf74ad369f85a595dd56c46ffe6");
        System.out.println(sign);
    }
}
