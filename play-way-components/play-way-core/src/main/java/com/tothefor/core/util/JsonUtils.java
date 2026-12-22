package com.tothefor.core.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.TypeReference;
import com.alibaba.fastjson2.filter.Filter;
import com.alibaba.fastjson2.writer.ObjectWriter;

import java.util.List;
import java.util.Map;

import java.util.Objects;
/** JSON 工具类，基于 FastJSON2 提供序列化、反序列化与合法性判断 */
public final class JsonUtils {

    private JsonUtils() {
    }

    static {
        // 开启安全模式，避免 autoType 风险
        JSONFactory.setAutoTypeSupport(false);
    }

    /**
     * 将对象序列化为 JSON 字符串。
     *
     * @param obj 待序列化对象
     * @return JSON 字符串；入参为 null 时返回 null
     */
    public static String toJson(Object obj) {
        if (!Objects.nonNull(obj)) {
            return null;
        }
        return JSON.toJSONString(obj);
    }

    /**
     * 将对象序列化为格式化（缩进）的 JSON 字符串。
     *
     * @param obj 待序列化对象
     * @return 格式化 JSON 字符串；入参为 null 时返回 null
     */
    public static String toPrettyJson(Object obj) {
        if (!Objects.nonNull(obj)) {
            return null;
        }
        return JSON.toJSONString(obj, com.alibaba.fastjson2.JSONWriter.Feature.PrettyFormat);
    }

    /**
     * 使用过滤器将对象序列化为 JSON 字符串，可排除或转换指定字段。
     *
     * @param obj     待序列化对象
     * @param filters 序列化过滤器
     * @return JSON 字符串；入参为 null 时返回 null
     */
    public static String toJson(Object obj, Filter... filters) {
        if (!Objects.nonNull(obj)) {
            return null;
        }
        return JSON.toJSONString(obj, filters);
    }

    /**
     * 将 JSON 字符串反序列化为指定类型对象。
     *
     * @param json   JSON 字符串
     * @param clazz  目标类型
     * @param <T>    返回值类型
     * @return 反序列化对象；json 为 null、空串或解析失败时返回 null 或抛出异常
     */
    public static <T> T parse(String json, Class<T> clazz) {
        if (!Objects.nonNull(json) || json.isEmpty()) {
            return null;
        }
        return JSON.parseObject(json, clazz);
    }

    /**
     * 将 JSON 字符串反序列化为带泛型的目标类型对象。
     *
     * @param json          JSON 字符串
     * @param typeReference 描述目标泛型类型的引用
     * @param <T>           返回值类型
     * @return 反序列化对象；json 为 null 或空串时返回 null
     */
    public static <T> T parse(String json, TypeReference<T> typeReference) {
        if (!Objects.nonNull(json) || json.isEmpty()) {
            return null;
        }
        return JSON.parseObject(json, typeReference);
    }

    /**
     * 将 JSON 字符串解析为 JSONObject。
     *
     * @param json JSON 字符串
     * @return JSONObject；json 为 null、空串或非对象时返回 null 或抛出异常
     */
    public static JSONObject parseObject(String json) {
        if (!Objects.nonNull(json) || json.isEmpty()) {
            return null;
        }
        return JSON.parseObject(json);
    }

    /**
     * 将 JSON 字符串解析为 JSONArray。
     *
     * @param json JSON 字符串
     * @return JSONArray；json 为 null、空串或非数组时返回 null 或抛出异常
     */
    public static JSONArray parseArray(String json) {
        if (!Objects.nonNull(json) || json.isEmpty()) {
            return null;
        }
        return JSON.parseArray(json);
    }

    /**
     * 将 JSON 数组字符串解析为指定类型的 List。
     *
     * @param json  JSON 数组字符串
     * @param clazz 元素目标类型
     * @param <T>   元素类型
     * @return 对象列表；json 为 null 或空串时返回 null
     */
    public static <T> List<T> parseList(String json, Class<T> clazz) {
        if (!Objects.nonNull(json) || json.isEmpty()) {
            return null;
        }
        return JSON.parseArray(json, clazz);
    }

    /**
     * 将普通对象转换为 JSONObject。
     *
     * @param obj 待转换对象
     * @return JSONObject；入参为 null 时返回 null
     */
    public static JSONObject toJSONObject(Object obj) {
        if (!Objects.nonNull(obj)) {
            return null;
        }
        return JSONObject.from(obj);
    }

    /**
     * 将普通对象转换为 Map，键为属性名，值为属性值。
     *
     * @param obj 待转换对象
     * @return 属性映射；入参为 null 时返回 null
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> toMap(Object obj) {
        if (!Objects.nonNull(obj)) {
            return null;
        }
        return (Map<String, Object>) JSONObject.from(obj);
    }

    /**
     * 将 Map 转换为指定类型对象。
     *
     * @param map   属性映射
     * @param clazz 目标类型
     * @param <T>   返回值类型
     * @return 目标类型对象；map 为 null 时返回 null
     */
    public static <T> T fromMap(Map<String, Object> map, Class<T> clazz) {
        if (!Objects.nonNull(map)) {
            return null;
        }
        return JSON.to(clazz, map);
    }

    /**
     * 判断字符串是否为合法 JSON。
     *
     * @param json 待判断字符串
     * @return 合法返回 true；为 null、空串或解析失败返回 false
     */
    public static boolean isValidJson(String json) {
        if (!Objects.nonNull(json) || json.isEmpty()) {
            return false;
        }
        try {
            JSON.parse(json);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 判断字符串是否为合法的 JSON 对象。
     *
     * @param json 待判断字符串
     * @return 是 JSON 对象返回 true，否则返回 false
     */
    public static boolean isJsonObject(String json) {
        if (!Objects.nonNull(json) || json.isEmpty()) {
            return false;
        }
        try {
            JSON.parseObject(json);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 判断字符串是否为合法的 JSON 数组。
     *
     * @param json 待判断字符串
     * @return 是 JSON 数组返回 true，否则返回 false
     */
    public static boolean isJsonArray(String json) {
        if (!Objects.nonNull(json) || json.isEmpty()) {
            return false;
        }
        try {
            JSON.parseArray(json);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * FastJSON2 全局配置辅助类，集中处理安全模式等静态设置。
     */
    private static final class JSONFactory {
        /**
         * 设置 autoType 支持，FastJSON2 2.x 默认安全模式，此处保留配置入口。
         *
         * @param support 是否允许 autoType，当前实现忽略该参数
         */
        private static void setAutoTypeSupport(boolean support) {
            // no-op: fastjson2 2.x 默认安全模式
        }
    }
}
