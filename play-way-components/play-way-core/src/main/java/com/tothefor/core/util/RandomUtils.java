package com.tothefor.core.util;

import java.security.SecureRandom;
import java.util.Random;

import java.util.Objects;
/** 随机工具类 */
public final class RandomUtils {

    private RandomUtils() {
    }

    /** 安全随机数生成器 */
    private static final Random RANDOM = new SecureRandom();

    /**
     * 数字字符
     */
    private static final String NUMERIC = "0123456789";

    /**
     * 字母字符（不含易混淆字符 O o 0 1 l I）
     */
    private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz";

    /**
     * 字母+数字（不含易混淆字符）
     */
    private static final String ALPHANUMERIC = ALPHABET + "23456789";

    /** 大写字母+数字（不含易混淆字符 O 0 1 I） */
    public static final String UPPER_ALPHANUMERIC = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    /**
     * 生成指定长度的随机数字字符串
     *
     * @param length 长度
     * @return 数字字符串
     */
    public static String randomNumeric(int length) {
        return randomString(NUMERIC, length);
    }

    /**
     * 生成指定长度的随机字母字符串
     *
     * @param length 长度
     * @return 字母字符串
     */
    public static String randomAlphabetic(int length) {
        return randomString(ALPHABET, length);
    }

    /**
     * 生成指定长度的随机字母+数字字符串（不含易混淆字符）
     *
     * @param length 长度
     * @return 字母数字字符串
     */
    public static String randomAlphanumeric(int length) {
        return randomString(ALPHANUMERIC, length);
    }

    /**
     * 生成邀请码（默认 8 位字母数字，不含易混淆字符）
     *
     * @return 邀请码
     */
    public static String generateInviteCode() {
        return randomString(ALPHANUMERIC, 8);
    }

    /**
     * 生成指定长度的邀请码
     *
     * @param length 长度
     * @return 邀请码
     */
    public static String generateInviteCode(int length) {
        return randomString(ALPHANUMERIC, length);
    }

    /**
     * 生成默认 8 位的大写字母+数字组合邀请码，不含易混淆字符。
     *
     * @return 8 位大写邀请码
     */
    public static String generateUpperInviteCode() {
        return randomString(UPPER_ALPHANUMERIC, 8);
    }

    /**
     * 生成指定长度的大写字母+数字组合邀请码，不含易混淆字符。
     *
     * @param length 邀请码长度，必须大于 0
     * @return 指定长度的大写邀请码
     */
    public static String generateUpperInviteCode(int length) {
        return randomString(UPPER_ALPHANUMERIC, length);
    }

    /**
     * 从指定字符集中生成随机字符串
     *
     * @param chars  字符集
     * @param length 长度
     * @return 随机字符串
     */
    public static String randomString(String chars, int length) {
        if (!Objects.nonNull(chars) || chars.isEmpty()) {
            throw new IllegalArgumentException("字符集不能为空");
        }
        if (length <= 0) {
            throw new IllegalArgumentException("长度必须大于0");
        }
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(RANDOM.nextInt(chars.length())));
        }
        return sb.toString();
    }

    /**
     * 生成指定范围内的随机整数 [min, max]
     *
     * @param min 最小值（包含）
     * @param max 最大值（包含）
     * @return 随机整数
     */
    public static int randomInt(int min, int max) {
        if (min > max) {
            int temp = min;
            min = max;
            max = temp;
        }
        return RANDOM.nextInt(max - min + 1) + min;
    }

    /**
     * 生成指定范围内的随机长整数 [min, max]
     *
     * @param min 最小值（包含）
     * @param max 最大值（包含）
     * @return 随机长整数
     */
    public static long randomLong(long min, long max) {
        if (min > max) {
            long temp = min;
            min = max;
            max = temp;
        }
        long range = max - min + 1;
        if (range <= 0) {
            return min;
        }
        long result = Math.abs(RANDOM.nextLong()) % range;
        return result + min;
    }

    /**
     * 生成 0-100 的随机百分比整数
     *
     * @return 0-100
     */
    public static int randomPercent() {
        return randomInt(0, 100);
    }

    /**
     * 根据权重进行随机选择
     *
     * @param weights 权重数组（总和为 100 或任意正数）
     * @return 选中的索引
     */
    public static int randomByWeight(int[] weights) {
        if (!Objects.nonNull(weights) || weights.length == 0) {
            throw new IllegalArgumentException("权重数组不能为空");
        }
        int total = 0;
        for (int w : weights) {
            if (w < 0) {
                throw new IllegalArgumentException("权重不能为负数");
            }
            total += w;
        }
        if (total == 0) {
            return randomInt(0, weights.length - 1);
        }
        int random = RANDOM.nextInt(total);
        int cumulative = 0;
        for (int i = 0; i < weights.length; i++) {
            cumulative += weights[i];
            if (random < cumulative) {
                return i;
            }
        }
        return weights.length - 1;
    }
}
