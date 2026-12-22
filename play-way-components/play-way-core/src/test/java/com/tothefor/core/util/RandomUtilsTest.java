package com.tothefor.core.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** RandomUtils 随机工具类测试 */
@DisplayName("随机工具类测试")
class RandomUtilsTest {

    @Test
    @DisplayName("生成默认 8 位邀请码")
    void testGenInviteCode_Default() {
        String code = RandomUtils.generateInviteCode();
        assertNotNull(code);
        assertEquals(8, code.length());
    }

    @Test
    @DisplayName("生成 12 位邀请码")
    void testGenInviteCode_Length12() {
        String code = RandomUtils.generateInviteCode(12);
        assertNotNull(code);
        assertEquals(12, code.length());
    }

    @Test
    @DisplayName("纯数字随机串 - 使用 randomNumeric")
    void testGenInviteCode_NumberOnly() {
        String num = RandomUtils.randomNumeric(8);
        assertNotNull(num);
        assertEquals(8, num.length());
        assertTrue(num.matches("[0-9]{8}"), "应为纯数字");
    }

    @Test
    @DisplayName("1000 次生成不含特殊字符")
    void testGenInviteCode_NoSpecialChar() {
        for (int i = 0; i < 1000; i++) {
            String code = RandomUtils.generateInviteCode();
            for (char c : code.toCharArray()) {
                assertTrue(Character.isLetterOrDigit(c),
                        "邀请码字符应均为字母或数字, 实际含: '" + c + "' in " + code);
            }
        }
    }

    @Test
    @DisplayName("randomString 非法参数抛异常")
    void testRandomString_InvalidArgs() {
        assertThrows(IllegalArgumentException.class, () -> RandomUtils.randomString(null, 8));
        assertThrows(IllegalArgumentException.class, () -> RandomUtils.randomString("", 8));
        assertThrows(IllegalArgumentException.class, () -> RandomUtils.randomString("ABC", 0));
        assertThrows(IllegalArgumentException.class, () -> RandomUtils.randomString("ABC", -1));
    }

    @Test
    @DisplayName("权重随机空数组抛异常")
    void testWeightedRandom_EmptyList() {
        assertThrows(IllegalArgumentException.class, () -> RandomUtils.randomByWeight(null));
        assertThrows(IllegalArgumentException.class, () -> RandomUtils.randomByWeight(new int[0]));
    }

    @Test
    @DisplayName("权重随机含负数抛异常")
    void testWeightedRandom_NegativeWeight() {
        assertThrows(IllegalArgumentException.class, () -> RandomUtils.randomByWeight(new int[]{1, -2, 3}));
    }

    @Test
    @DisplayName("权重随机单元素返回索引 0")
    void testWeightedRandom_SingleItem() {
        for (int i = 0; i < 100; i++) {
            assertEquals(0, RandomUtils.randomByWeight(new int[]{5}));
        }
    }

    @Test
    @DisplayName("加权随机分布符合权重比 1:3:6 (允许 ±5%)")
    void testWeightedRandom_Normal() {
        int[] weights = {1, 3, 6};
        int total = 10000;
        Map<Integer, Integer> counts = new HashMap<>();
        counts.put(0, 0);
        counts.put(1, 0);
        counts.put(2, 0);

        for (int i = 0; i < total; i++) {
            int idx = RandomUtils.randomByWeight(weights);
            counts.merge(idx, 1, Integer::sum);
        }

        double ratio0 = counts.get(0) * 100.0 / total; // 预期 ~10%
        double ratio1 = counts.get(1) * 100.0 / total; // 预期 ~30%
        double ratio2 = counts.get(2) * 100.0 / total; // 预期 ~60%

        assertTrue(Math.abs(ratio0 - 10.0) <= 5.0,
                "索引 0 占比应约 10%, 实际: " + ratio0 + "%");
        assertTrue(Math.abs(ratio1 - 30.0) <= 5.0,
                "索引 1 占比应约 30%, 实际: " + ratio1 + "%");
        assertTrue(Math.abs(ratio2 - 60.0) <= 5.0,
                "索引 2 占比应约 60%, 实际: " + ratio2 + "%");
    }

    @Test
    @DisplayName("randomInt 范围边界")
    void testRandomInt_Range() {
        for (int i = 0; i < 500; i++) {
            int v = RandomUtils.randomInt(5, 10);
            assertTrue(v >= 5 && v <= 10, "应在 [5,10] 范围内, 实际: " + v);
        }
        // min > max 时应自动交换
        int v2 = RandomUtils.randomInt(10, 5);
        assertTrue(v2 >= 5 && v2 <= 10);
    }
}
