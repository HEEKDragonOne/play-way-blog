package com.tothefor.core.util;

/** 雪花算法 ID 生成器，基于时间戳、机器号与数据中心号生成趋势递增的全局唯一 long 型 ID */
public final class IdWorker {

    /**
     * 默认机器 ID，取值范围 0-31。
     */
    private static final long DEFAULT_WORKER_ID = 1L;

    /**
     * 默认数据中心 ID，取值范围 0-31。
     */
    private static final long DEFAULT_DATACENTER_ID = 1L;

    /**
     * 起始时间戳（2024-01-01 00:00:00 UTC+8），用于缩短生成的 ID 数值。
     */
    private static final long EPOCH = 1704067200000L;

    /**
     * 机器 ID 占用位数。
     */
    private static final long WORKER_ID_BITS = 5L;

    /**
     * 数据中心 ID 占用位数。
     */
    private static final long DATACENTER_ID_BITS = 5L;

    /**
     * 机器 ID 最大值，由占用位数计算得出。
     */
    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);

    /**
     * 数据中心 ID 最大值，由占用位数计算得出。
     */
    private static final long MAX_DATACENTER_ID = ~(-1L << DATACENTER_ID_BITS);

    /**
     * 同一毫秒内的序列号占用位数。
     */
    private static final long SEQUENCE_BITS = 12L;

    /**
     * 机器 ID 在 ID 中的左移位数。
     */
    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;

    /**
     * 数据中心 ID 在 ID 中的左移位数。
     */
    private static final long DATACENTER_ID_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;

    /**
     * 时间戳在 ID 中的左移位数。
     */
    private static final long TIMESTAMP_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS + DATACENTER_ID_BITS;

    /**
     * 序列号掩码，用于取低 SEQUENCE_BITS 位。
     */
    private static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS);

    /**
     * 默认单例实例，使用默认机器号与数据中心号。
     */
    private static final IdWorker INSTANCE = new IdWorker(DEFAULT_WORKER_ID, DEFAULT_DATACENTER_ID);

    /**
     * 当前实例的机器 ID，用于区分不同生成节点。
     */
    private final long workerId;
    /**
     * 当前实例的数据中心 ID，用于区分不同机房。
     */
    private final long datacenterId;
    /**
     * 同一毫秒内的自增序列号，达到上限后进位到下一毫秒。
     */
    private long sequence = 0L;
    /**
     * 上一次生成 ID 的时间戳，用于检测时钟回拨与同毫秒内序列号递增。
     */
    private long lastTimestamp = -1L;

    /**
     * 使用指定机器号和数据中心号创建生成器。
     *
     * @param workerId     机器 ID，范围 0-31
     * @param datacenterId 数据中心 ID，范围 0-31
     * @throws IllegalArgumentException 机器号或数据中心号越界时抛出
     */
    public IdWorker(long workerId, long datacenterId) {
        if (workerId > MAX_WORKER_ID || workerId < 0) {
            throw new IllegalArgumentException("workerId 范围为 0-" + MAX_WORKER_ID);
        }
        if (datacenterId > MAX_DATACENTER_ID || datacenterId < 0) {
            throw new IllegalArgumentException("datacenterId 范围为 0-" + MAX_DATACENTER_ID);
        }
        this.workerId = workerId;
        this.datacenterId = datacenterId;
    }

    /**
     * 使用默认实例生成下一个 ID，线程安全。
     *
     * @return 64 位长整型 ID，整体趋势递增
     */
    public static synchronized long nextId() {
        return INSTANCE.generateId();
    }

    /**
     * 生成下一个 ID：同毫秒内序列号递增，序列号溢出时等待下一毫秒。
     *
     * @return 64 位长整型 ID
     * @throws RuntimeException 时钟回拨超过 5 毫秒、等待时钟同步被中断时抛出
     */
    public synchronized long generateId() {
        long timestamp = System.currentTimeMillis();

        // 时钟回拨处理
        if (timestamp < lastTimestamp) {
            long offset = lastTimestamp - timestamp;
            if (offset <= 5) {
                try {
                    wait(offset << 1);
                    timestamp = System.currentTimeMillis();
                    if (timestamp < lastTimestamp) {
                        throw new RuntimeException("时钟回拨，拒绝生成ID");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("等待时钟同步被中断", e);
                }
            } else {
                throw new RuntimeException("时钟回拨超过5毫秒，拒绝生成ID");
            }
        }

        if (lastTimestamp == timestamp) {
            sequence = (sequence + 1) & SEQUENCE_MASK;
            if (sequence == 0) {
                timestamp = tilNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }

        lastTimestamp = timestamp;

        return ((timestamp - EPOCH) << TIMESTAMP_SHIFT)
                | (datacenterId << DATACENTER_ID_SHIFT)
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    /**
     * 自旋等待直到系统时间超过上一毫秒。
     *
     * @param lastTimestamp 上一次生成 ID 的时间戳
     * @return 严格大于 lastTimestamp 的当前时间戳
     */
    private long tilNextMillis(long lastTimestamp) {
        long timestamp = System.currentTimeMillis();
        while (timestamp <= lastTimestamp) {
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }

    /**
     * 使用默认机器号和数据中心号创建新实例。
     *
     * @return 新的 ID 生成器实例
     */
    public static IdWorker createInstance() {
        return new IdWorker(DEFAULT_WORKER_ID, DEFAULT_DATACENTER_ID);
    }

    /**
     * 使用指定机器号和默认数据中心号创建新实例。
     *
     * @param workerId 机器 ID，范围 0-31
     * @return 新的 ID 生成器实例
     */
    public static IdWorker createInstance(long workerId) {
        return new IdWorker(workerId, DEFAULT_DATACENTER_ID);
    }
}
