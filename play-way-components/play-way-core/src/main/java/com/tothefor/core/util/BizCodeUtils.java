package com.tothefor.core.util;

import com.tothefor.core.enums.BizCodeType;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Objects;

/** 业务编码生成工具：按场景生成「前缀 + 8 位十六进制」编码 */
public final class BizCodeUtils {

    /** 分表数量：1024 张 */
    public static final int TABLE_COUNT_1024 = 1024;

    /** 十六进制部分长度：4 字节，固定 8 位 */
    private static final int HEX_LENGTH = 8;

    /** 分表后缀位数：4 位，如 0049 */
    private static final int SUFFIX_LENGTH = 4;

    /** 编码前缀长度：1 位场景字母 */
    private static final int PREFIX_LENGTH = 1;

    /** 安全随机数生成器，保证生成编码的随机性 */
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private BizCodeUtils() {
    }

    /**
     * 按场景生成唯一编码，随机源为 SecureRandom
     *
     * @param type 编码场景，不能为 null
     * @return 场景前缀加 8 位十六进制的编码
     */
    public static String generate(BizCodeType type) {
        if (!Objects.nonNull(type)) {
            throw new IllegalArgumentException("编码场景不能为空");
        }
        byte[] bytes = new byte[HEX_LENGTH / 2];
        SECURE_RANDOM.nextBytes(bytes);
        StringBuilder hex = new StringBuilder(HEX_LENGTH);
        for (byte b : bytes) {
            hex.append(String.format(Locale.ROOT, "%02X", b & 0xFF));
        }
        return type.getPrefix() + hex;
    }

    /**
     * 按场景和指定种子生成编码，相同种子生成相同编码
     *
     * @param type 编码场景，不能为 null
     * @param seed 随机种子，仅取低 32 位
     * @return 场景前缀加 8 位十六进制的编码
     */
    public static String generate(BizCodeType type, long seed) {
        if (!Objects.nonNull(type)) {
            throw new IllegalArgumentException("编码场景不能为空");
        }
        String hex = String.format(Locale.ROOT, "%08X", seed);
        if (hex.length() > HEX_LENGTH) {
            hex = hex.substring(hex.length() - HEX_LENGTH);
        }
        return type.getPrefix() + hex;
    }

    /**
     * 生成业务编码（P 前缀，十六进制）
     *
     * @return 业务编码
     */
    public static String projectBusinessCode() {
        return generate(BizCodeType.PROJECT);
    }

    /**
     * 生成道具编码（G 前缀，十六进制）
     *
     * @return 道具编码
     */
    public static String goodsCode() {
        return generate(BizCodeType.GOODS);
    }

    /**
     * 生成等级组件编码（L 前缀，十六进制）
     *
     * @return 等级组件编码
     */
    public static String gradeCode() {
        return generate(BizCodeType.GRADE);
    }

    /**
     * 生成奖池编码（A 前缀，十六进制）
     *
     * @return 奖池编码
     */
    public static String poolCode() {
        return generate(BizCodeType.AWARD_POOL);
    }

    /**
     * 生成奖池规则编码（R 前缀，十六进制）
     *
     * @return 奖池规则编码
     */
    public static String ruleCode() {
        return generate(BizCodeType.AWARD_RULE);
    }

    /**
     * 生成发奖记录编码（T 前缀，十六进制）
     *
     * @return 发奖记录编码
     */
    public static String recordCode() {
        return generate(BizCodeType.AWARD_RECORD);
    }

    /**
     * 生成关联组件编码（C 前缀，十六进制）
     *
     * @return 关联组件编码
     */
    public static String relationCode() {
        return generate(BizCodeType.RELATION);
    }

    /**
     * 根据编码前缀识别所属场景
     *
     * @param code 业务编码
     * @return 匹配的编码场景，无法识别或入参为空时返回 null
     */
    public static BizCodeType typeOf(String code) {
        if (!Objects.nonNull(code) || code.isEmpty()) {
            return null;
        }
        String first = code.substring(0, PREFIX_LENGTH).toUpperCase(Locale.ROOT);
        for (BizCodeType type : BizCodeType.values()) {
            if (type.getPrefix().equals(first)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 从业务编码中解析出无符号数值，去除场景前缀后按 16 进制解析
     *
     * @param code 业务编码，不能为空且十六进制部分必须合法
     * @return 十六进制部分对应的无符号长整型数值
     */
    public static long parseNumeric(String code) {
        if (!Objects.nonNull(code) || code.length() < PREFIX_LENGTH + 1) {
            throw new IllegalArgumentException("业务编码格式不合法");
        }
        return Long.parseUnsignedLong(code.substring(PREFIX_LENGTH), 16);
    }

    /**
     * 计算业务编码对应的分表下标，编码数值对分表数量取模，同一编码始终路由到同一下标。
     *
     * @param code       业务编码，不能为空
     * @param tableCount 分表数量，必须大于 0
     * @return 分表下标，范围 [0, tableCount)
     */
    public static int shardIndex(String code, int tableCount) {
        if (tableCount <= 0) {
            throw new IllegalArgumentException("分表数量必须大于 0");
        }
        return (int) Math.floorMod(parseNumeric(code), (long) tableCount);
    }

    /**
     * 计算业务编码在 1024 张分表中的 4 位后缀，不足 4 位左侧补零，如 00049
     *
     * @param code 业务编码，不能为空
     * @return 4 位分表后缀
     */
    public static String shard1024Suffix(String code) {
        long index = Math.floorMod(parseNumeric(code), (long) TABLE_COUNT_1024);
        StringBuilder suffix = new StringBuilder(Long.toString(index));
        while (suffix.length() < SUFFIX_LENGTH) {
            suffix.insert(0, '0');
        }
        return suffix.toString();
    }

    /**
     * 计算业务编码对应的分表名，表名由前缀与 4 位下标按「前缀_下标」拼接。
     *
     * @param code        业务编码，不能为空
     * @param tablePrefix 分表前缀，如 pw_project
     * @param tableCount  分表数量，必须大于 0
     * @return 分表名，如 pw_project_0049
     */
    public static String shardTable(String code, String tablePrefix, int tableCount) {
        String index = Long.toString(Math.floorMod(parseNumeric(code), (long) tableCount));
        StringBuilder suffix = new StringBuilder(index);
        while (suffix.length() < SUFFIX_LENGTH) {
            suffix.insert(0, '0');
        }
        return tablePrefix + "_" + suffix;
    }
}
