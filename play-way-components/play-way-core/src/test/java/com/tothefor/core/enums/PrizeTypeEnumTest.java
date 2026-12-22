package com.tothefor.core.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** PrizeTypeEnum 奖品类型枚举测试 */
@DisplayName("PrizeTypeEnum 测试")
class PrizeTypeEnumTest {

    @Test
    @DisplayName("values 包含全部 5 个枚举")
    void testValues() {
        PrizeTypeEnum[] values = PrizeTypeEnum.values();
        assertEquals(5, values.length);

        assertNotNull(PrizeTypeEnum.valueOf("POINTS"));
        assertNotNull(PrizeTypeEnum.valueOf("COUPON"));
        assertNotNull(PrizeTypeEnum.valueOf("PHYSICAL"));
        assertNotNull(PrizeTypeEnum.valueOf("VIRTUAL"));
        assertNotNull(PrizeTypeEnum.valueOf("THANKS"));
    }

    @Test
    @DisplayName("valueOf 按枚举名取")
    void testValueOf() {
        assertEquals(PrizeTypeEnum.COUPON, PrizeTypeEnum.valueOf("COUPON"));
        assertEquals(PrizeTypeEnum.POINTS, PrizeTypeEnum.valueOf("POINTS"));

        assertThrows(IllegalArgumentException.class,
                () -> PrizeTypeEnum.valueOf("NOT_EXIST"));
    }

    @Test
    @DisplayName("每个枚举有唯一 code")
    void testCode() {
        Set<Integer> codes = new HashSet<>();
        for (PrizeTypeEnum e : PrizeTypeEnum.values()) {
            assertNotNull(e.getCode(), e.name() + " code 不应为 null");
            assertTrue(codes.add(e.getCode()),
                    e.name() + " code 重复: " + e.getCode());
            assertNotNull(e.getDesc(), e.name() + " desc 不应为 null");
        }

        assertEquals(Integer.valueOf(1), PrizeTypeEnum.POINTS.getCode());
        assertEquals(Integer.valueOf(2), PrizeTypeEnum.COUPON.getCode());
        assertEquals(Integer.valueOf(3), PrizeTypeEnum.PHYSICAL.getCode());
        assertEquals(Integer.valueOf(4), PrizeTypeEnum.VIRTUAL.getCode());
        assertEquals(Integer.valueOf(5), PrizeTypeEnum.THANKS.getCode());
    }

    @Test
    @DisplayName("of(Integer) 按 code 查找")
    void testOf() {
        assertEquals(PrizeTypeEnum.POINTS, PrizeTypeEnum.of(1));
        assertEquals(PrizeTypeEnum.COUPON, PrizeTypeEnum.of(2));
        assertEquals(PrizeTypeEnum.PHYSICAL, PrizeTypeEnum.of(3));
        assertEquals(PrizeTypeEnum.VIRTUAL, PrizeTypeEnum.of(4));
        assertEquals(PrizeTypeEnum.THANKS, PrizeTypeEnum.of(5));
        assertNull(PrizeTypeEnum.of(null));
        assertNull(PrizeTypeEnum.of(999));
    }
}
