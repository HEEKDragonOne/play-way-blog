package com.tothefor.core.service.impl;

import com.tothefor.core.service.RedisService;
import com.tothefor.core.util.JsonUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/** Redis 服务实现，存在 StringRedisTemplate Bean 时自动生效，使用 FastJSON2 序列化值 */
@Service
@RequiredArgsConstructor
@ConditionalOnClass(name = "org.springframework.data.redis.core.StringRedisTemplate")
@ConditionalOnBean(name = "stringRedisTemplate")
public class StringRedisService implements RedisService {

    /** Redis 字符串操作模板，执行所有缓存读写命令 */
    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 将对象序列化为 JSON 字符串，null 序列化为 null。
     *
     * @param value 待序列化对象
     * @return JSON 字符串，入参为 null 时返回 null
     */
    private String toJson(Object value) {
        return JsonUtils.toJson(value);
    }

    /**
     * 将 JSON 字符串反序列化为指定类型。
     *
     * @param json 缓存中的 JSON 字符串
     * @param clazz 目标类型
     * @param <T> 返回值类型
     * @return 反序列化后的对象；json 为 null 时返回 null
     */
    @SuppressWarnings("unchecked")
    private <T> T fromJson(String json, Class<T> clazz) {
        if (!Objects.nonNull(json)) {
            return null;
        }
        if (clazz == String.class) {
            if (json.length() >= 2 && json.charAt(0) == '"' && json.charAt(json.length() - 1) == '"') {
                return (T) JsonUtils.parse(json, String.class);
            }
            return (T) json;
        }
        return JsonUtils.parse(json, clazz);
    }

    /**
     * 设置键值，永不过期，值以 JSON 字符串存储。
     *
     * @param key   键
     * @param value 值
     */
    @Override
    public void set(String key, Object value) {
        stringRedisTemplate.opsForValue().set(key, toJson(value));
    }

    /**
     * 设置键值并指定过期时间。
     *
     * @param key     键
     * @param value   值
     * @param timeout 过期时间
     */
    @Override
    public void set(String key, Object value, Duration timeout) {
        stringRedisTemplate.opsForValue().set(key, toJson(value), timeout);
    }

    /**
     * 仅当键不存在时设置值并设置过期时间（原子操作）。
     *
     * @param key     键
     * @param value   值
     * @param timeout 过期时间
     * @return 设置成功返回 true，键已存在返回 false
     */
    @Override
    public Boolean setIfAbsent(String key, Object value, Duration timeout) {
        return stringRedisTemplate.opsForValue().setIfAbsent(key, toJson(value), timeout);
    }

    /**
     * 读取键值并按 Object 类型反序列化。
     *
     * @param key 键
     * @return 键值；键不存在时返回 null
     */
    @Override
    public Object get(String key) {
        String json = stringRedisTemplate.opsForValue().get(key);
        return fromJson(json, Object.class);
    }

    /**
     * 读取键值并反序列化为指定类型。
     *
     * @param key   键
     * @param clazz 目标类型
     * @param <T>   返回值类型
     * @return 转换后的值；键不存在时返回 null
     */
    @Override
    public <T> T get(String key, Class<T> clazz) {
        String json = stringRedisTemplate.opsForValue().get(key);
        return fromJson(json, clazz);
    }

    @Override
    public List<String> mget(Collection<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> values = stringRedisTemplate.opsForValue().multiGet(keys);
        return values == null ? new ArrayList<>() : values;
    }

    @Override
    public String getRaw(String key) {
        return stringRedisTemplate.opsForValue().get(key);
    }

    @Override
    public void setRaw(String key, String raw, Duration timeout) {
        stringRedisTemplate.opsForValue().set(key, raw, timeout);
    }

    @Override
    public void setRaw(String key, String raw) {
        stringRedisTemplate.opsForValue().set(key, raw);
    }

    /**
     * 删除键。
     *
     * @param key 键
     * @return 删除成功返回 true，键不存在返回 false
     */
    @Override
    public Boolean delete(String key) {
        return stringRedisTemplate.delete(key);
    }

    /**
     * 批量删除键。
     *
     * @param keys 键集合
     * @return 实际删除的键数量
     */
    @Override
    public Long delete(Collection<String> keys) {
        return stringRedisTemplate.delete(keys);
    }

    /**
     * 判断键是否存在。
     *
     * @param key 键
     * @return 存在返回 true，否则返回 false
     */
    @Override
    public Boolean hasKey(String key) {
        return stringRedisTemplate.hasKey(key);
    }

    /**
     * 按通配符模式匹配键。
     *
     * @param pattern 匹配模式，如 {@code prefix*}
     * @return 匹配的键集合
     */
    @Override
    public Set<String> keys(String pattern) {
        return stringRedisTemplate.keys(pattern);
    }

    /**
     * 设置键的过期时间。
     *
     * @param key     键
     * @param timeout 过期时间
     * @return 设置成功返回 true，键不存在返回 false
     */
    @Override
    public Boolean expire(String key, Duration timeout) {
        return stringRedisTemplate.expire(key, timeout);
    }

    /**
     * 查询键的剩余过期时间，单位秒。
     *
     * @param key 键
     * @return 剩余秒数；-1 表示永不过期，-2 表示键不存在
     */
    @Override
    public Long getExpire(String key) {
        return stringRedisTemplate.getExpire(key, TimeUnit.SECONDS);
    }

    /**
     * 键值自增 1。
     *
     * @param key 键
     * @return 自增后的值
     */
    @Override
    public Long increment(String key) {
        return stringRedisTemplate.opsForValue().increment(key);
    }

    /**
     * 键值按指定步长自增。
     *
     * @param key   键
     * @param delta 自增步长
     * @return 自增后的值
     */
    @Override
    public Long increment(String key, long delta) {
        return stringRedisTemplate.opsForValue().increment(key, delta);
    }

    /**
     * 向 HyperLogLog 添加元素。
     *
     * @param key    键
     * @param values 元素
     * @return 内部结构是否发生变化，1 表示发生变化
     */
    @Override
    public Long pfAdd(String key, String... values) {
        return stringRedisTemplate.opsForHyperLogLog().add(key, values);
    }

    /**
     * 统计 HyperLogLog 中的近似去重数量。
     *
     * @param key 键
     * @return 近似去重数量
     */
    @Override
    public Long pfCount(String key) {
        return stringRedisTemplate.opsForHyperLogLog().size(key);
    }

    /**
     * 键值自减 1。
     *
     * @param key 键
     * @return 自减后的值
     */
    @Override
    public Long decrement(String key) {
        return stringRedisTemplate.opsForValue().decrement(key);
    }

    /**
     * 键值按指定步长自减。
     *
     * @param key   键
     * @param delta 自减步长
     * @return 自减后的值
     */
    @Override
    public Long decrement(String key, long delta) {
        return stringRedisTemplate.opsForValue().decrement(key, delta);
    }

    /**
     * 设置 Hash 字段值，字段值以 JSON 字符串存储。
     *
     * @param key     键
     * @param hashKey 字段名
     * @param value   字段值
     */
    @Override
    public void hSet(String key, String hashKey, Object value) {
        stringRedisTemplate.opsForHash().put(key, hashKey, toJson(value));
    }

    /**
     * 批量设置 Hash 字段，所有字段值统一序列化为 JSON 字符串。
     *
     * @param key 键
     * @param map 字段名与字段值的映射
     */
    @Override
    public void hSetAll(String key, Map<String, Object> map) {
        Map<String, String> values = new HashMap<>(map.size());
        map.forEach((k, v) -> values.put(k, toJson(v)));
        stringRedisTemplate.opsForHash().putAll(key, values);
    }

    /**
     * 读取 Hash 字段值，返回缓存中的原始字符串。
     *
     * @param key     键
     * @param hashKey 字段名
     * @return 字段值；字段不存在时返回 null
     */
    @Override
    public Object hGet(String key, String hashKey) {
        return stringRedisTemplate.opsForHash().get(key, hashKey);
    }

    /**
     * 读取 Hash 全部字段，返回原始字符串映射。
     *
     * @param key 键
     * @return 字段名与字段值的映射
     */
    @Override
    public Map<Object, Object> hGetAll(String key) {
        return stringRedisTemplate.opsForHash().entries(key);
    }

    /**
     * 删除 Hash 字段。
     *
     * @param key      键
     * @param hashKeys 待删除字段名
     * @return 实际删除的字段数量
     */
    @Override
    public Long hDelete(String key, Object... hashKeys) {
        return stringRedisTemplate.opsForHash().delete(key, hashKeys);
    }

    /**
     * 判断 Hash 字段是否存在。
     *
     * @param key     键
     * @param hashKey 字段名
     * @return 存在返回 true，否则返回 false
     */
    @Override
    public Boolean hHasKey(String key, String hashKey) {
        return stringRedisTemplate.opsForHash().hasKey(key, hashKey);
    }

    /**
     * 向 Set 添加元素，元素先序列化为 JSON 字符串。
     *
     * @param key    键
     * @param values 待添加元素
     * @return 实际添加的元素数量
     */
    @Override
    public Long sAdd(String key, Object... values) {
        Set<String> serialized = new HashSet<>(values.length);
        for (Object value : values) {
            serialized.add(toJson(value));
        }
        return stringRedisTemplate.opsForSet().add(key, serialized.toArray(new String[0]));
    }

    /**
     * 读取 Set 全部元素，返回缓存中的原始字符串集合。
     *
     * @param key 键
     * @return 元素集合；键不存在时返回空集合
     */
    @Override
    public Set<Object> sMembers(String key) {
        return new HashSet<>(stringRedisTemplate.opsForSet().members(key));
    }

    /**
     * 判断元素是否在 Set 中，比较前先序列化为 JSON 字符串。
     *
     * @param key   键
     * @param value 元素
     * @return 存在返回 true，否则返回 false
     */
    @Override
    public Boolean sIsMember(String key, Object value) {
        return stringRedisTemplate.opsForSet().isMember(key, toJson(value));
    }

    /**
     * 获取 Set 元素数量。
     *
     * @param key 键
     * @return 元素数量
     */
    @Override
    public Long sSize(String key) {
        return stringRedisTemplate.opsForSet().size(key);
    }

    /**
     * 从 List 左侧插入元素，元素序列化为 JSON 字符串。
     *
     * @param key   键
     * @param value 元素
     * @return 插入后 List 长度
     */
    @Override
    public Long lPush(String key, Object value) {
        return stringRedisTemplate.opsForList().leftPush(key, toJson(value));
    }

    /**
     * 从 List 右侧插入元素，元素序列化为 JSON 字符串。
     *
     * @param key   键
     * @param value 元素
     * @return 插入后 List 长度
     */
    @Override
    public Long rPush(String key, Object value) {
        return stringRedisTemplate.opsForList().rightPush(key, toJson(value));
    }

    /**
     * 从 List 左侧弹出元素，返回缓存中的原始字符串。
     *
     * @param key 键
     * @return 弹出的元素；List 为空时返回 null
     */
    @Override
    public Object lPop(String key) {
        return stringRedisTemplate.opsForList().leftPop(key);
    }

    /**
     * 读取 List 指定区间的元素，返回缓存中的原始字符串列表。
     *
     * @param key   键
     * @param start 起始下标
     * @param end   结束下标
     * @return 区间内的元素列表
     */
    @Override
    public List<Object> lRange(String key, long start, long end) {
        return new ArrayList<>(stringRedisTemplate.opsForList().range(key, start, end));
    }

    /**
     * 获取 List 长度。
     *
     * @param key 键
     * @return 元素数量
     */
    @Override
    public Long lSize(String key) {
        return stringRedisTemplate.opsForList().size(key);
    }

    /**
     * 向有序集合添加成员，成员序列化为 JSON 字符串。
     *
     * @param key    键
     * @param member 成员对象
     * @param score  排序分值
     * @return 新添加返回 true，已存在且更新分值返回 false
     */
    public Boolean zAdd(String key, Object member, double score) {
        return stringRedisTemplate.opsForZSet().add(key, toJson(member), score);
    }

    /**
     * 查询成员在有序集合中的分值。
     *
     * @param key    键
     * @param member 成员对象
     * @return 排序分值；成员不存在时返回 null
     */
    public Double zScore(String key, Object member) {
        return stringRedisTemplate.opsForZSet().score(key, toJson(member));
    }

    /**
     * 查询成员在有序集合中的升序排名（从 1 开始）。
     *
     * @param key    键
     * @param member 成员对象
     * @return 从 1 开始的排名；成员不存在时返回 null
     */
    public Long zRank(String key, Object member) {
        Long rank = stringRedisTemplate.opsForZSet().rank(key, toJson(member));
        return Objects.nonNull(rank) ? rank + 1 : null;
    }

    /**
     * 查询成员在有序集合中的降序排名（从 1 开始）。
     *
     * @param key    键
     * @param member 成员对象
     * @return 从 1 开始的排名；成员不存在时返回 null
     */
    public Long zRevRank(String key, Object member) {
        Long rank = stringRedisTemplate.opsForZSet().reverseRank(key, toJson(member));
        return Objects.nonNull(rank) ? rank + 1 : null;
    }

    /**
     * 按降序读取有序集合指定区间的成员，返回缓存中的原始字符串。
     *
     * @param key   键
     * @param start 起始下标
     * @param end   结束下标
     * @return 成员字符串集合
     */
    public Set<String> zRevRange(String key, long start, long end) {
        return stringRedisTemplate.opsForZSet().reverseRange(key, start, end);
    }

    /**
     * 从有序集合移除成员，成员先序列化为 JSON 字符串。
     *
     * @param key     键
     * @param members 待移除成员
     * @return 实际移除的成员数量
     */
    public Long zRemove(String key, Object... members) {
        String[] serialized = new String[members.length];
        for (int i = 0; i < members.length; i++) {
            serialized[i] = toJson(members[i]);
        }
        return stringRedisTemplate.opsForZSet().remove(key, (Object[]) serialized);
    }
}
