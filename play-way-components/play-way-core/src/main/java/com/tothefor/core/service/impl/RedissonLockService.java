package com.tothefor.core.service.impl;

import com.tothefor.core.service.LockService;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/** 基于 Redisson 的分布式锁实现，存在 RedissonClient Bean 时自动生效，优先级高于 Redis Lua 实现 */
@Service
@RequiredArgsConstructor
@ConditionalOnClass(name = "org.redisson.api.RedissonClient")
@ConditionalOnBean(name = "redissonClient")
public class RedissonLockService implements LockService {

    /**
     * Redisson 客户端，用于获取可重入锁实例。
     */
    private final RedissonClient redissonClient;

    /**
     * 获取分布式锁，使用默认等待 3 秒、持有 30 秒。
     *
     * @param lockKey 锁 Key
     * @return 加锁成功返回 true，超时或线程被中断返回 false
     */
    @Override
    public boolean tryLock(String lockKey) {
        return tryLock(lockKey, DEFAULT_WAIT_SECONDS, DEFAULT_LEASE_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * 在指定等待时间内尝试获取锁，使用指定的持有时间与时间单位。
     *
     * @param lockKey   锁 Key
     * @param waitTime  最长等待时间
     * @param leaseTime 锁持有时间
     * @param unit      时间单位
     * @return 加锁成功返回 true；超时或线程被中断返回 false
     */
    @Override
    public boolean tryLock(String lockKey, long waitTime, long leaseTime, TimeUnit unit) {
        RLock lock = redissonClient.getLock(lockKey);
        try {
            return lock.tryLock(waitTime, leaseTime, unit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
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
    public boolean tryLock(String lockKey, Duration waitTime, Duration leaseTime) {
        return tryLock(lockKey, waitTime.toMillis(), leaseTime.toMillis(), TimeUnit.MILLISECONDS);
    }

    /**
     * 阻塞式获取锁，直到成功为止，持有时间由参数指定。
     *
     * @param lockKey   锁 Key
     * @param leaseTime 锁持有时间
     * @return 恒为 true，线程被中断时由 Redisson 自行处理
     */
    @Override
    public boolean lock(String lockKey, Duration leaseTime) {
        RLock lock = redissonClient.getLock(lockKey);
        lock.lock(leaseTime.toMillis(), TimeUnit.MILLISECONDS);
        return true;
    }

    /**
     * 释放当前线程持有的锁，非本线程持有时不做任何操作。
     *
     * @param lockKey 锁 Key
     */
    @Override
    public void unlock(String lockKey) {
        RLock lock = redissonClient.getLock(lockKey);
        if (lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }

    /**
     * 查询锁是否被任何线程持有。
     *
     * @param lockKey 锁 Key
     * @return 锁被持有时返回 true，否则返回 false
     */
    @Override
    public boolean isLocked(String lockKey) {
        RLock lock = redissonClient.getLock(lockKey);
        return lock.isLocked();
    }

    /**
     * 强制释放锁，不区分持有线程，仅用于异常补偿场景。
     *
     * @param lockKey 锁 Key
     */
    @Override
    public void forceUnlock(String lockKey) {
        RLock lock = redissonClient.getLock(lockKey);
        // 强制解锁：无论锁被哪个线程/实例持有都释放（用于异常补偿，慎用）
        if (lock.isLocked()) {
            lock.forceUnlock();
        }
    }
}
