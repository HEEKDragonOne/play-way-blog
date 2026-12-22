package com.tothefor.core.util;

import lombok.Data;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** JsonUtils JSON 工具类测试 */
@DisplayName("JSON 工具类测试")
class JsonUtilsTest {

    @Data
    static class User {
        private Long id;
        private String name;
        private int age;

        public User() {
        }

        public User(Long id, String name, int age) {
            this.id = id;
            this.name = name;
            this.age = age;
        }
    }

    @Test
    @DisplayName("对象转 JSON 字符串")
    void testToJson_Success() {
        User u = new User(1L, "Alice", 20);
        String json = JsonUtils.toJson(u);
        assertNotNull(json);
        assertTrue(json.contains("\"id\":1"));
        assertTrue(json.contains("\"name\":\"Alice\""));
        assertTrue(json.contains("\"age\":20"));
    }

    @Test
    @DisplayName("JSON 字符串转对象 (parse)")
    void testFromJson_Success() {
        String json = "{\"id\":2,\"name\":\"Bob\",\"age\":30}";
        User u = JsonUtils.parse(json, User.class);
        assertNotNull(u);
        assertEquals(2L, u.getId());
        assertEquals("Bob", u.getName());
        assertEquals(30, u.getAge());
    }

    @Test
    @DisplayName("对象 → JSON → 对象 字段值一致")
    void testRoundTrip_Success() {
        User origin = new User(99L, "RoundTrip", 25);
        String json = JsonUtils.toJson(origin);
        User restored = JsonUtils.parse(json, User.class);
        assertEquals(origin.getId(), restored.getId());
        assertEquals(origin.getName(), restored.getName());
        assertEquals(origin.getAge(), restored.getAge());
    }

    @Test
    @DisplayName("非法 JSON - isValidJson 返回 false")
    void testFromJson_InvalidJson() {
        assertFalse(JsonUtils.isValidJson("not a json"));
        assertFalse(JsonUtils.isValidJson("{unclosed"));
        assertFalse(JsonUtils.isValidJson(""));
        assertFalse(JsonUtils.isValidJson(null));
    }

    @Test
    @DisplayName("parse 空字符串 / null 返回 null")
    void testParse_NullOrEmpty() {
        assertNull(JsonUtils.parse(null, User.class));
        assertNull(JsonUtils.parse("", User.class));
        assertNull(JsonUtils.parseObject(null));
        assertNull(JsonUtils.parseObject(""));
        assertNull(JsonUtils.parseArray(null));
        assertNull(JsonUtils.parseArray(""));
    }

    @Test
    @DisplayName("null 对象 toJson 返回 null")
    void testToJson_Null() {
        assertNull(JsonUtils.toJson(null));
        assertNull(JsonUtils.toPrettyJson(null));
        assertNull(JsonUtils.toJSONObject(null));
        assertNull(JsonUtils.toMap(null));
    }

    @Test
    @DisplayName("isJsonObject / isJsonArray 正确识别")
    void testJsonTypeCheck() {
        assertTrue(JsonUtils.isJsonObject("{\"a\":1}"));
        assertFalse(JsonUtils.isJsonObject("[1,2,3]"));
        assertTrue(JsonUtils.isJsonArray("[1,2,3]"));
        assertFalse(JsonUtils.isJsonArray("{\"a\":1}"));
    }

    @Test
    @DisplayName("parseList 正常解析数组")
    void testParseList_Success() {
        String json = "[{\"id\":1,\"name\":\"A\",\"age\":10},{\"id\":2,\"name\":\"B\",\"age\":20}]";
        List<User> list = JsonUtils.parseList(json, User.class);
        assertNotNull(list);
        assertEquals(2, list.size());
        assertEquals("A", list.get(0).getName());
        assertEquals("B", list.get(1).getName());
    }
}
