package com.tothefor.core.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** BaseEntity 基础实体测试 */
@DisplayName("BaseEntity 测试")
class BaseEntityTest {

    @Test
    @DisplayName("setter/getter 正常工作")
    void testSetterGetter() {
        BaseEntity e = new BaseEntity();

        LocalDateTime now = LocalDateTime.now();
        e.setId(100L);
        e.setCreateTime(now);
        e.setUpdateTime(now.plusSeconds(10));
        e.setCreateUser("admin");
        e.setUpdateUser("admin");
        e.setDeleted(0);

        assertEquals(Long.valueOf(100L), e.getId());
        assertEquals(now, e.getCreateTime());
        assertEquals(now.plusSeconds(10), e.getUpdateTime());
        assertEquals("admin", e.getCreateUser());
        assertEquals("admin", e.getUpdateUser());
        assertEquals(Integer.valueOf(0), e.getDeleted());
    }

    @Test
    @DisplayName("非空字段参与 equals/hashCode")
    void testEqualsAndHashCode() {
        BaseEntity e1 = new BaseEntity();
        e1.setId(1L);
        e1.setCreateUser("u");

        BaseEntity e2 = new BaseEntity();
        e2.setId(1L);
        e2.setCreateUser("u");

        assertEquals(e1, e2);
        assertEquals(e1.hashCode(), e2.hashCode());

        e2.setId(2L);
        assertNotEquals(e1, e2);
    }

    @Test
    @DisplayName("toString 包含所有字段")
    void testToString() {
        BaseEntity e = new BaseEntity();
        e.setId(7L);
        e.setCreateUser("x");

        String s = e.toString();
        assertTrue(s.contains("7"));
        assertTrue(s.contains("x"));
    }

    @Test
    @DisplayName("默认构造字段为 null")
    void testDefaultConstructor() {
        BaseEntity e = new BaseEntity();
        assertNull(e.getId());
        assertNull(e.getCreateTime());
        assertNull(e.getUpdateTime());
        assertNull(e.getCreateUser());
        assertNull(e.getUpdateUser());
        assertNull(e.getDeleted());
    }

    @Test
    @DisplayName("子类继承 BaseEntity 正常")
    void testSubclass() {
        class ChildEntity extends BaseEntity {
            private String extra;

            public String getExtra() { return extra; }
            public void setExtra(String extra) { this.extra = extra; }
        }

        ChildEntity c = new ChildEntity();
        c.setId(42L);
        c.setCreateUser("tester");
        c.setExtra("extra-value");

        assertEquals(Long.valueOf(42L), c.getId());
        assertEquals("tester", c.getCreateUser());
        assertEquals("extra-value", c.getExtra());
    }
}
