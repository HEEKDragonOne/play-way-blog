package com.tothefor.core.service;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Redis 服务接口 */
public interface RedisService {

    /**
     * 设置值，永不过期
     *
     * @param key   键
     * @param value 值
     */
    void set(String key, Object value);

    /**
     * 设置值并指定过期时间
     *
     * @param key     键
     * @param value   值
     * @param timeout 过期时间
     */
    void set(String key, Object value, Duration timeout);

    /**
     * 获取值
     *
     * @param key 键
     * @return 键值，不存在时返回 null
     */
    Object get(String key);

    /**
     * 获取值并转换为指定类型
     *
     * @param key   键
     * @param clazz 目标类型
     * @param <T>   返回值类型
     * @return 转换后的值，不存在时返回 null
     */
    <T> T get(String key, Class<T> clazz);

    /**
     * 批量读取原始字符串值，一次网络往返。返回顺序与 keys 一致，缺失位置为 null。
     *
     * @param keys 键集合
     * @return 值列表
     */
    List<String> mget(Collection<String> keys);

    /**
     * 读取原始字符串值，不做任何 JSON 反序列化。
     * 供需要自行控制对象序列化/反序列化的场景使用（如 Sa-Token 会话的带类型还原）。
     *
     * @param key 键
     * @return Redis 中存储的原始字符串，不存在时返回 null
     */
    String getRaw(String key);

    /**
     * 写入原始字符串值，不做任何 JSON 序列化。
     *
     * @param key     键
     * @param raw     原始字符串
     * @param timeout 过期时间
     */
    void setRaw(String key, String raw, Duration timeout);

    /**
     * 写入原始字符串值（永不过期）。
     *
     * @param key 键
     * @param raw 原始字符串
     */
    void setRaw(String key, String raw);

    /**
     * 仅当键不存在时设置值（原子操作），常用于分布式锁与防重复提交。
     *
     * @param key     键
     * @param value   值
     * @param timeout 过期时间
     * @return 设置成功返回 true，键已存在返回 false
     */
    Boolean setIfAbsent(String key, Object value, Duration timeout);

    /**
     * 删除键
     *
     * @param key 键
     * @return 是否删除成功
     */
    Boolean delete(String key);

    /**
     * 批量删除键
     *
     * @param keys 键集合
     * @return 实际删除的键数量
     */
    Long delete(Collection<String> keys);

    /**
     * 判断键是否存在
     *
     * @param key 键
     * @return 存在返回 true
     */
    Boolean hasKey(String key);

    /**
     * 按通配符模式匹配键（用于 Sa-Token 会话搜索等场景）。
     *
     * @param pattern 匹配模式，如 {@code prefix*}
     * @return 匹配的键集合；无匹配时为空集合
     */
    Set<String> keys(String pattern);

    /**
     * 设置键的过期时间
     *
     * @param key     键
     * @param timeout 过期时间
     * @return 设置是否成功，键不存在时返回 false
     */
    Boolean expire(String key, Duration timeout);

    /**
     * 查询键的剩余过期时间
     *
     * @param key 键
     * @return 剩余秒数；-1 表示永不过期，-2 表示键不存在
     */
    Long getExpire(String key);

    /**
     * 键值自增 1
     *
     * @param key 键
     * @return 自增后的值
     */
    Long increment(String key);

    /**
     * 键值按指定步长自增
     *
     * @param key   键
     * @param delta 自增步长
     * @return 自增后的值
     */
    Long increment(String key, long delta);

    /**
     * 向 HyperLogLog 添加元素，用于统计近似去重数量。
     *
     * @param key    键
     * @param values 元素
     * @return 内部结构是否发生变化，1 表示发生变化
     */
    Long pfAdd(String key, String... values);

    /**
     * 统计 HyperLogLog 中的近似去重数量。
     *
     * @param key 键
     * @return 近似去重数量
     */
    Long pfCount(String key);

    /**
     * 键值自减 1
     *
     * @param key 键
     * @return 自减后的值
     */
    Long decrement(String key);

    /**
     * 键值按指定步长自减
     *
     * @param key   键
     * @param delta 自减步长
     * @return 自减后的值
     */
    Long decrement(String key, long delta);

    /**
     * 设置 Hash 字段值
     *
     * @param key     键
     * @param hashKey 字段名
     * @param value   字段值
     */
    void hSet(String key, String hashKey, Object value);

    /**
     * 批量设置 Hash 字段
     *
     * @param key 键
     * @param map 字段名与字段值的映射
     */
    void hSetAll(String key, Map<String, Object> map);

    /**
     * 获取 Hash 字段值
     *
     * @param key     键
     * @param hashKey 字段名
     * @return 字段值，字段不存在时返回 null
     */
    Object hGet(String key, String hashKey);

    /**
     * 获取 Hash 全部字段
     *
     * @param key 键
     * @return 字段名与字段值的映射
     */
    Map<Object, Object> hGetAll(String key);

    /**
     * 删除 Hash 字段
     *
     * @param key      键
     * @param hashKeys 待删除的字段名
     * @return 实际删除的字段数量
     */
    Long hDelete(String key, Object... hashKeys);

    /**
     * 判断 Hash 字段是否存在
     *
     * @param key     键
     * @param hashKey 字段名
     * @return 存在返回 true
     */
    Boolean hHasKey(String key, String hashKey);

    /**
     * 向 Set 添加元素
     *
     * @param key    键
     * @param values 待添加的元素
     * @return 实际添加的元素数量
     */
    Long sAdd(String key, Object... values);

    /**
     * 获取 Set 全部元素
     *
     * @param key 键
     * @return 元素集合
     */
    Set<Object> sMembers(String key);

    /**
     * 判断元素是否在 Set 中
     *
     * @param key   键
     * @param value 元素
     * @return 存在返回 true
     */
    Boolean sIsMember(String key, Object value);

    /**
     * 获取 Set 元素数量
     *
     * @param key 键
     * @return 元素数量
     */
    Long sSize(String key);

    /**
     * 从 List 左侧插入元素
     *
     * @param key   键
     * @param value 元素
     * @return 插入后 List 长度
     */
    Long lPush(String key, Object value);

    /**
     * 从 List 右侧插入元素
     *
     * @param key   键
     * @param value 元素
     * @return 插入后 List 长度
     */
    Long rPush(String key, Object value);

    /**
     * 从 List 左侧弹出元素
     *
     * @param key 键
     * @return 弹出的元素，List 为空时返回 null
     */
    Object lPop(String key);

    /**
     * 获取 List 指定区间元素
     *
     * @param key   键
     * @param start 起始下标
     * @param end   结束下标
     * @return 区间内的元素列表
     */
    List<Object> lRange(String key, long start, long end);

    /**
     * 获取 List 长度
     *
     * @param key 键
     * @return 元素数量
     */
    Long lSize(String key);
}
