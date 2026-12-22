package com.tothefor.core.service.impl;

import com.tothefor.core.service.LockService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/** 基于 Redis Lua 脚本的分布式锁实现，在引入 Spring Data Redis 但未引入 Redisson 时生效 */
@Service
@ConditionalOnBean(name = "stringRedisTemplate")
@ConditionalOnMissingBean(name = "redissonClient")
public class RedisLuaLockService implements LockService {

    /** 日志对象 */
    private static final Logger log = LoggerFactory.getLogger(RedisLuaLockService.class);

    /**
     * 解锁 Lua 脚本：仅当 value 等于自身 uuid 时才删除，避免误删其他线程/实例的锁。
     */
    private static final String UNLOCK_SCRIPT =
            "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                    "return redis.call('del', KEYS[1]) " +
                    "else return 0 end";

    /**
     * 封装解锁 Lua 脚本，返回值为 Long（删除成功返回 1，否则返回 0）。
     */
    private static final RedisScript<Long> UNLOCK_REDIS_SCRIPT =
            new DefaultRedisScript<>(UNLOCK_SCRIPT, Long.class);

    /**
     * 自旋等待时的重试间隔（毫秒）。
     */
    private static final long RETRY_INTERVAL_MILLIS = 50L;

    /**
     * 本地维护锁 Key 到 uuid 的映射，解锁时取出比对；使用 ConcurrentHashMap 保证线程安全。
     */
    private final ConcurrentHashMap<String, String> lockUuidMap = new ConcurrentHashMap<>();

    /**
     * Redis 字符串操作模板，用于执行加锁、解锁与锁状态查询命令。
     */
    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 创建 Redis Lua 锁实例。
     *
     * @param stringRedisTemplate Spring 容器中的 Redis 字符串操作模板
     */
    public RedisLuaLockService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    /**
     * 获取分布式锁，使用默认等待 3 秒、持有 30 秒。
     *
     * @param lockKey 锁 Key
     * @return 在等待时间内加锁成功返回 true，超时或线程被中断返回 false
     */
    @Override
    public boolean tryLock(String lockKey) {
        return tryLock(lockKey, DEFAULT_WAIT_SECONDS, DEFAULT_LEASE_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * 在指定等待时间内自旋获取锁，每次尝试均写入新的 uuid。
     *
     * @param lockKey   锁 Key
     * @param waitTime  最长等待时间
     * @param leaseTime 锁持有时间，防止死锁
     * @param unit      等待与持有时间的单位
     * @return 加锁成功返回 true；超时、加锁失败或线程被中断返回 false
     */
    @Override
    public boolean tryLock(String lockKey, long waitTime, long leaseTime, TimeUnit unit) {
        long waitMillis = unit.toMillis(waitTime);
        long leaseMillis = unit.toMillis(leaseTime);
        long deadline = System.currentTimeMillis() + waitMillis;

        String uuid = UUID.randomUUID().toString();

        do {
            // SET key uuid NX PX leaseMs —— 单条原子命令，Redis 2.6.12+
            Boolean acquired = stringRedisTemplate.opsForValue()
                    .setIfAbsent(lockKey, uuid, leaseMillis, TimeUnit.MILLISECONDS);

            if (Boolean.TRUE.equals(acquired)) {
                // 加锁成功，记录 uuid 供解锁校验
                lockUuidMap.put(lockKey, uuid);
                return true;
            }

            // 加锁失败，若还有等待时间则睡眠后重试
            if (System.currentTimeMillis() < deadline) {
                try {
                    Thread.sleep(RETRY_INTERVAL_MILLIS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        } while (System.currentTimeMillis() < deadline);

        return false;
    }

    /**
     * 使用 Duration 指定等待与持有时间获取锁。
     *
     * @param lockKey   锁 Key
     * @param waitTime  最长等待时间
     * @param leaseTime 锁持有时间
     * @return 加锁成功返回 true，超时或线程被中断返回 false
     */
    @Override
    public boolean tryLock(String lockKey, java.time.Duration waitTime, java.time.Duration leaseTime) {
        return tryLock(lockKey, waitTime.toMillis(), leaseTime.toMillis(), TimeUnit.MILLISECONDS);
    }

    /**
     * 阻塞式获取锁，按固定间隔无限重试直到成功或线程被中断。
     *
     * @param lockKey   锁 Key
     * @param leaseTime 锁持有时间
     * @return 加锁成功返回 true；线程被中断返回 false
     */
    @Override
    public boolean lock(String lockKey, java.time.Duration leaseTime) {
        // 阻塞式获取：无限等待直到成功
        String uuid = UUID.randomUUID().toString();
        long leaseMillis = leaseTime.toMillis();

        while (true) {
            Boolean acquired = stringRedisTemplate.opsForValue()
                    .setIfAbsent(lockKey, uuid, leaseMillis, TimeUnit.MILLISECONDS);
            if (Boolean.TRUE.equals(acquired)) {
                lockUuidMap.put(lockKey, uuid);
                return true;
            }
            try {
                Thread.sleep(RETRY_INTERVAL_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
    }

    /**
     * 释放当前实例持有的锁：仅当 Redis 中 value 与本地 uuid 一致时才删除。
     *
     * @param lockKey 锁 Key
     */
    @Override
    public void unlock(String lockKey) {
        String uuid = lockUuidMap.remove(lockKey);
        if (!Objects.nonNull(uuid)) {
            // 本地没有记录，说明不是本实例持有的锁，不操作
            return;
        }
        // Lua 脚本原子校验 + 删除
        Long result = stringRedisTemplate.execute(
                UNLOCK_REDIS_SCRIPT,
                Collections.singletonList(lockKey),
                uuid
        );
        if (!Objects.nonNull(result) || result == 0L) {
            log.warn("[Play-Way] 释放锁失败或锁已过期，key={}", lockKey);
        }
    }

    /**
     * 查询锁是否被持有。
     *
     * @param lockKey 锁 Key
     * @return Redis 中存在该 Key 时返回 true，否则返回 false
     */
    @Override
    public boolean isLocked(String lockKey) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(lockKey));
    }

    /**
     * 强制释放锁，不校验 uuid 直接删除，可能影响其他线程持有的锁，仅用于异常补偿。
     *
     * @param lockKey 锁 Key
     */
    @Override
    public void forceUnlock(String lockKey) {
        // 强制解锁：不校验 uuid，直接删除（慎用，可能释放其他线程的锁）
        lockUuidMap.remove(lockKey);
        stringRedisTemplate.delete(lockKey);
    }
}
