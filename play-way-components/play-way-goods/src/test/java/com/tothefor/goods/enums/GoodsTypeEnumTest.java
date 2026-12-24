package com.tothefor.goods.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** GoodsTypeEnum 道具类型枚举测试 */
@DisplayName("GoodsTypeEnum 测试")
class GoodsTypeEnumTest {

    @Test
    @DisplayName("values 包含全部 5 个枚举")
    void testValues() {
        GoodsTypeEnum[] values = GoodsTypeEnum.values();
        assertEquals(5, values.length);

        assertNotNull(GoodsTypeEnum.valueOf("POINTS"));
        assertNotNull(GoodsTypeEnum.valueOf("COUPON"));
        assertNotNull(GoodsTypeEnum.valueOf("PHYSICAL"));
        assertNotNull(GoodsTypeEnum.valueOf("VIRTUAL"));
        assertNotNull(GoodsTypeEnum.valueOf("THANKS"));
    }

    @Test
    @DisplayName("valueOf 按枚举名取")
    void testValueOf() {
        assertEquals(GoodsTypeEnum.COUPON, GoodsTypeEnum.valueOf("COUPON"));
        assertEquals(GoodsTypeEnum.POINTS, GoodsTypeEnum.valueOf("POINTS"));

        assertThrows(IllegalArgumentException.class,
                () -> GoodsTypeEnum.valueOf("NOT_EXIST"));
    }

    @Test
    @DisplayName("每个枚举有唯一 code")
    void testCode() {
        Set<Integer> codes = new HashSet<>();
        for (GoodsTypeEnum e : GoodsTypeEnum.values()) {
            assertNotNull(e.getCode(), e.name() + " code 不应为 null");
            assertTrue(codes.add(e.getCode()),
                    e.name() + " code 重复: " + e.getCode());
            assertNotNull(e.getDesc(), e.name() + " desc 不应为 null");
        }

        assertEquals(Integer.valueOf(1), GoodsTypeEnum.POINTS.getCode());
        assertEquals(Integer.valueOf(2), GoodsTypeEnum.COUPON.getCode());
        assertEquals(Integer.valueOf(3), GoodsTypeEnum.PHYSICAL.getCode());
        assertEquals(Integer.valueOf(4), GoodsTypeEnum.VIRTUAL.getCode());
        assertEquals(Integer.valueOf(5), GoodsTypeEnum.THANKS.getCode());
    }

    @Test
    @DisplayName("of(Integer) 按 code 查找")
    void testOf() {
        assertEquals(GoodsTypeEnum.POINTS, GoodsTypeEnum.of(1));
        assertEquals(GoodsTypeEnum.COUPON, GoodsTypeEnum.of(2));
        assertEquals(GoodsTypeEnum.PHYSICAL, GoodsTypeEnum.of(3));
        assertEquals(GoodsTypeEnum.VIRTUAL, GoodsTypeEnum.of(4));
        assertEquals(GoodsTypeEnum.THANKS, GoodsTypeEnum.of(5));
        assertNull(GoodsTypeEnum.of(null));
        assertNull(GoodsTypeEnum.of(999));
    }

    @Test
    @DisplayName("ofName 按数据库持久化值查找，不抛异常")
    void testOfName() {
        for (GoodsTypeEnum e : GoodsTypeEnum.values()) {
            assertEquals(e, GoodsTypeEnum.ofName(e.name()));
        }
        assertNull(GoodsTypeEnum.ofName(null));
        assertNull(GoodsTypeEnum.ofName("UNKNOWN"));
    }
}
