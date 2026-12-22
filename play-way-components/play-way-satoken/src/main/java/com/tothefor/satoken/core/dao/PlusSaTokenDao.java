package com.tothefor.satoken.core.dao;

import cn.dev33.satoken.dao.SaTokenDao;
import cn.dev33.satoken.util.SaFoxUtil;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.tothefor.core.service.RedisService;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Sa-Token 持久层实现，基于 playway 的 RedisService */
@Slf4j
public class PlusSaTokenDao implements SaTokenDao {

    /** 本地一级缓存，降低 Redis 查询压力 */
    private static final Cache<String, Object> CAFFEINE = Caffeine.newBuilder()
        .expireAfterWrite(5, TimeUnit.SECONDS)
        .initialCapacity(100)
        .maximumSize(1000)
        .build();

    /** 带类型信息的 JSON 序列化器，保证 SaSession / LoginUser 往返后类型不丢失 */
    private static final ObjectMapper OBJECT_MAPPER = createObjectMapper();

    private final RedisService redisService;

    public PlusSaTokenDao(RedisService redisService) {
        this.redisService = redisService;
    }

    private static ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        mapper.activateDefaultTyping(
            LaissezFaireSubTypeValidator.instance,
            ObjectMapper.DefaultTyping.NON_FINAL,
            com.fasterxml.jackson.annotation.JsonTypeInfo.As.PROPERTY);
        mapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
        // LoginUser.getLoginId() 等计算属性会被序列化进 JSON，但无对应 setter，反序列化需忽略未知字段
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        return mapper;
    }

    /** 获取 Value，如无返空 */
    @Override
    public String get(String key) {
        Object o = CAFFEINE.get(key, k -> redisService.getRaw(key));
        // set(String) 写入的是普通字符串（非 JSON），getRaw 取回即为原值
        return o == null ? null : String.valueOf(o);
    }

    /** 写入 Value，并设定存活时间（单位：秒） */
    @Override
    public void set(String key, String value, long timeout) {
        if (timeout == 0 || timeout <= NOT_VALUE_EXPIRE) {
            return;
        }
        if (timeout == NEVER_EXPIRE) {
            redisService.setRaw(key, value);
        } else {
            redisService.setRaw(key, value, Duration.ofSeconds(timeout));
        }
        CAFFEINE.invalidate(key);
    }

    /** 修改指定 key-value 键值对（过期时间不变） */
    @Override
    public void update(String key, String value) {
        if (Boolean.TRUE.equals(redisService.hasKey(key))) {
            setWithKeepTtlRaw(key, value);
            CAFFEINE.invalidate(key);
        }
    }

    /** 删除 Value */
    @Override
    public void delete(String key) {
        redisService.delete(key);
        CAFFEINE.invalidate(key);
    }

    /** 获取 Value 的剩余存活时间（单位：秒） */
    @Override
    public long getTimeout(String key) {
        Long expire = redisService.getExpire(key);
        return expire == null ? -2 : expire;
    }

    /** 修改 Value 的剩余存活时间（单位：秒） */
    @Override
    public void updateTimeout(String key, long timeout) {
        redisService.expire(key, Duration.ofSeconds(timeout));
    }

    /** 获取 Object，如无返空（带类型还原） */
    @Override
    public Object getObject(String key) {
        return CAFFEINE.get(key, k -> {
            String json = redisService.getRaw(key);
            if (json == null) {
                return null;
            }
            try {
                return OBJECT_MAPPER.readValue(json, Object.class);
            } catch (Exception e) {
                log.error("Sa-Token 会话反序列化失败，key={}", key, e);
                return null;
            }
        });
    }

    /** 写入 Object，并设定存活时间（单位：秒），带类型信息 */
    @Override
    public void setObject(String key, Object object, long timeout) {
        if (timeout == 0 || timeout <= NOT_VALUE_EXPIRE) {
            return;
        }
        String json = toJson(object);
        if (timeout == NEVER_EXPIRE) {
            redisService.setRaw(key, json);
        } else {
            redisService.setRaw(key, json, Duration.ofSeconds(timeout));
        }
        CAFFEINE.invalidate(key);
    }

    /** 更新 Object（过期时间不变） */
    @Override
    public void updateObject(String key, Object object) {
        if (Boolean.TRUE.equals(redisService.hasKey(key))) {
            setWithKeepTtlRaw(key, toJson(object));
            CAFFEINE.invalidate(key);
        }
    }

    /** 删除 Object */
    @Override
    public void deleteObject(String key) {
        redisService.delete(key);
        CAFFEINE.invalidate(key);
    }

    /** 获取 Object 的剩余存活时间（单位：秒） */
    @Override
    public long getObjectTimeout(String key) {
        Long expire = redisService.getExpire(key);
        return expire == null ? -2 : expire;
    }

    /** 修改 Object 的剩余存活时间（单位：秒） */
    @Override
    public void updateObjectTimeout(String key, long timeout) {
        redisService.expire(key, Duration.ofSeconds(timeout));
    }

    /** 搜索数据 */
    @SuppressWarnings("unchecked")
    @Override
    public List<String> searchData(String prefix, String keyword, int start, int size, boolean sortType) {
        String keyStr = prefix + "*" + keyword + "*";
        return (List<String>) CAFFEINE.get(keyStr, k -> {
            List<String> list = new ArrayList<>(redisService.keys(keyStr));
            return SaFoxUtil.searchList(list, start, size, sortType);
        });
    }

    /** 序列化对象为带类型信息的 JSON */
    private static String toJson(Object object) {
        try {
            return OBJECT_MAPPER.writeValueAsString(object);
        } catch (Exception e) {
            throw new IllegalStateException("Sa-Token 会话序列化失败", e);
        }
    }

    /** 更新原始字符串值并保留原有过期时间 */
    private void setWithKeepTtlRaw(String key, String value) {
        Long ttl = redisService.getExpire(key);
        if (ttl != null && ttl > 0) {
            redisService.setRaw(key, value, Duration.ofSeconds(ttl));
        } else {
            redisService.setRaw(key, value);
        }
    }
}
