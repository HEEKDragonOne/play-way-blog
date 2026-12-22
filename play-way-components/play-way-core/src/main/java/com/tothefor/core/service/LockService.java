package com.tothefor.core.service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/** 分布式锁服务接口 */
public interface LockService {

    /** 默认锁等待时间（秒） */
    long DEFAULT_WAIT_SECONDS = 3L;

    /** 默认锁持有时间（秒） */
    long DEFAULT_LEASE_SECONDS = 30L;

    /**
     * 获取分布式锁，默认等待 3 秒，持有 30 秒
     *
     * @param lockKey 锁 key
     * @return 是否获取成功
     */
    boolean tryLock(String lockKey);

    /**
     * 获取分布式锁
     *
     * @param lockKey   锁 key
     * @param waitTime  等待时间
     * @param leaseTime 持有时间
     * @param unit      时间单位
     * @return 是否获取成功
     */
    boolean tryLock(String lockKey, long waitTime, long leaseTime, TimeUnit unit);

    /**
     * 获取分布式锁（使用 Duration）
     *
     * @param lockKey     锁 key
     * @param waitTime    等待时间
     * @param leaseTime   持有时间
     * @return 是否获取成功
     */
    boolean tryLock(String lockKey, Duration waitTime, Duration leaseTime);

    /**
     * 阻塞式获取锁，直到获取成功或线程中断
     *
     * @param lockKey   锁 key
     * @param leaseTime 持有时间
     * @return 是否获取成功
     */
    boolean lock(String lockKey, Duration leaseTime);

    /**
     * 释放分布式锁
     *
     * @param lockKey 锁 key
     */
    void unlock(String lockKey);

    /**
     * 检查锁是否被持有
     *
     * @param lockKey 锁 key
     * @return 是否被持有
     */
    boolean isLocked(String lockKey);

    /**
     * 强制释放锁（不推荐，可能释放其他线程的锁）
     *
     * @param lockKey 锁 key
     */
    void forceUnlock(String lockKey);
}
