package com.tothefor.core.util;

import com.tothefor.core.enums.BizCodeType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** 业务编码生成工具测试 */
@DisplayName("业务编码生成工具测试")
class BizCodeUtilsTest {

    @Test
    @DisplayName("各场景编码为前缀加固定 8 位十六进制且仅含十六进制字符")
    void testGenerateByType() {
        for (BizCodeType type : BizCodeType.values()) {
            String code = BizCodeUtils.generate(type);
            assertTrue(code.startsWith(type.getPrefix()), type + " 应以配置前缀开头");
            assertEquals(9, code.length(), type + " 总长度应为 1 位前缀加 8 位十六进制");
            assertTrue(code.substring(1).matches("[0-9A-F]{8}"), type + " 十六进制部分应为 8 位大写字母或数字");
        }
    }

    @Test
    @DisplayName("所有场景的编码长度统一")
    void testFixedLength() {
        Set<Integer> lengths = new HashSet<>();
        for (BizCodeType type : BizCodeType.values()) {
            lengths.add(BizCodeUtils.generate(type).length());
        }
        assertEquals(1, lengths.size(), "各场景编码长度应统一为 9");
        assertEquals(9, lengths.iterator().next());
    }

    @Test
    @DisplayName("业务编码与道具编码使用指定前缀")
    void testConvenienceMethods() {
        assertTrue(BizCodeUtils.projectBusinessCode().startsWith("P"), "业务编码应以 P 开头");
        assertTrue(BizCodeUtils.goodsCode().startsWith("G"), "道具编码应以 G 开头");
        assertTrue(BizCodeUtils.gradeCode().startsWith("L"), "等级组件编码应以 L 开头");
        assertTrue(BizCodeUtils.poolCode().startsWith("A"), "奖池编码应以 A 开头");
        assertTrue(BizCodeUtils.ruleCode().startsWith("R"), "奖池规则编码应以 R 开头");
        assertTrue(BizCodeUtils.recordCode().startsWith("T"), "记录编码应以 T 开头");
    }

    @Test
    @DisplayName("指定种子生成结果确定且固定 8 位十六进制")
    void testGenerateWithSeed() {
        assertEquals("P0000001A", BizCodeUtils.generate(BizCodeType.PROJECT, 26L));
        assertEquals("R56789ABC", BizCodeUtils.generate(BizCodeType.AWARD_RULE, 0x123456789ABCL));
    }

    @Test
    @DisplayName("连续生成 1000 个业务编码全部唯一")
    void testUniqueBusinessCodes() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            codes.add(BizCodeUtils.projectBusinessCode());
        }
        assertEquals(1000, codes.size(), "1000 个业务编码应全部唯一");
    }

    @Test
    @DisplayName("按前缀识别编码场景")
    void testTypeOf() {
        assertEquals(BizCodeType.PROJECT, BizCodeUtils.typeOf(BizCodeUtils.projectBusinessCode()));
        assertEquals(BizCodeType.GOODS, BizCodeUtils.typeOf(BizCodeUtils.goodsCode().toLowerCase()));
        assertEquals(BizCodeType.GRADE, BizCodeUtils.typeOf(BizCodeUtils.gradeCode().toLowerCase()));
        assertNull(BizCodeUtils.typeOf("X0001"), "未知前缀应返回 null");
        assertNull(BizCodeUtils.typeOf(null), "空入参应返回 null");
        assertNull(BizCodeUtils.typeOf(""), "空字符串应返回 null");
    }

    @Test
    @DisplayName("编码场景为空时抛出 IllegalArgumentException")
    void testNullType() {
        assertThrows(IllegalArgumentException.class, () -> BizCodeUtils.generate(null));
    }

    @Test
    @DisplayName("十六进制可完整还原 32 位内的种子值")
    void testParseNumeric() {
        long seed = 0x12345678L;
        String code = BizCodeUtils.generate(BizCodeType.PROJECT, seed);
        assertEquals(seed, BizCodeUtils.parseNumeric(code));
    }

    @Test
    @DisplayName("分表下标等于编码数值对表数取模且同一编码路由稳定")
    void testShardIndex() {
        String code = BizCodeUtils.generate(BizCodeType.PROJECT, 26L);
        assertEquals(26, BizCodeUtils.parseNumeric(code));
        assertEquals(2, BizCodeUtils.shardIndex(code, 8), "26 对 8 取模应为 2");
        assertEquals(BizCodeUtils.shardIndex(code, 8), BizCodeUtils.shardIndex(code, 8), "同一编码路由应稳定");
        assertTrue(BizCodeUtils.shardIndex(code, 16) >= 0);
        assertTrue(BizCodeUtils.shardIndex(code, 16) < 16);
    }

    @Test
    @DisplayName("1024 分表后缀固定 4 位且不足时左侧补零")
    void testShard1024Suffix() {
        assertEquals("0026", BizCodeUtils.shard1024Suffix(BizCodeUtils.generate(BizCodeType.PROJECT, 26L)));
        assertEquals("1023", BizCodeUtils.shard1024Suffix(BizCodeUtils.generate(BizCodeType.PROJECT, 1023L)));
        assertEquals("0000", BizCodeUtils.shard1024Suffix(BizCodeUtils.generate(BizCodeType.PROJECT, 1024L)));
        String suffix = BizCodeUtils.shard1024Suffix(BizCodeUtils.projectBusinessCode());
        assertEquals(4, suffix.length(), "后缀应固定 4 位");
        assertTrue(suffix.matches("[0-9]{4}"), "后缀应全为数字");
    }

    @Test
    @DisplayName("分表名由前缀与 4 位下标拼接")
    void testShardTable() {
        String code = BizCodeUtils.generate(BizCodeType.PROJECT, 26L);
        assertEquals("pw_project_0002", BizCodeUtils.shardTable(code, "pw_project", 8));
    }

    @Test
    @DisplayName("大量随机业务编码在 1024 分表中分布均匀")
    void testShardDistribution() {
        int[] hits = new int[BizCodeUtils.TABLE_COUNT_1024];
        for (int i = 0; i < 10240; i++) {
            hits[BizCodeUtils.shardIndex(BizCodeUtils.projectBusinessCode(), BizCodeUtils.TABLE_COUNT_1024)]++;
        }
        int used = 0;
        for (int h : hits) {
            if (h > 0) {
                used++;
            }
        }
        assertTrue(used > 1000, "1 万条数据应覆盖绝大多数分表，实际覆盖 " + used);
    }

    @Test
    @DisplayName("非法编码与非法分表数量抛出异常")
    void testShardInvalidArgs() {
        assertThrows(IllegalArgumentException.class, () -> BizCodeUtils.parseNumeric(null));
        assertThrows(IllegalArgumentException.class, () -> BizCodeUtils.parseNumeric("P"));
        assertThrows(IllegalArgumentException.class, () -> BizCodeUtils.shardIndex(BizCodeUtils.projectBusinessCode(), 0));
    }
}
