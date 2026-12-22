package com.tothefor.core.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/** IdWorker 雪花算法 ID 生成器测试 */
@DisplayName("雪花算法 ID 生成器测试")
class IdWorkerTest {

    @Test
    @DisplayName("连续生成 1000 个 ID 全部唯一且递增")
    void testNextId_Success() {
        Set<Long> ids = new HashSet<>(1000);
        long prev = IdWorker.nextId();
        assertTrue(prev > 0, "首个 ID 应大于 0");
        ids.add(prev);

        for (int i = 1; i < 1000; i++) {
            long cur = IdWorker.nextId();
            assertTrue(cur > prev, "ID 应严格递增: cur=" + cur + ", prev=" + prev);
            ids.add(cur);
            prev = cur;
        }

        assertEquals(1000, ids.size(), "1000 个 ID 应全部唯一");
    }

    @Test
    @DisplayName("单线程生成 ID 不为空且大于 0")
    void testNextId_SingleThread() {
        long id = IdWorker.nextId();
        assertTrue(id > 0, "生成的 ID 应大于 0");

        IdWorker worker = IdWorker.createInstance();
        long id2 = worker.generateId();
        assertTrue(id2 > 0, "实例生成的 ID 应大于 0");

        IdWorker worker2 = IdWorker.createInstance(5L);
        long id3 = worker2.generateId();
        assertTrue(id3 > 0, "指定 workerId 的 ID 应大于 0");
    }

    @Test
    @DisplayName("多线程并发生成无重复")
    void testNextId_MultiThread() throws InterruptedException {
        int threadCount = 10;
        int perThread = 200;
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);
        Set<Long> allIds = Collections.synchronizedSet(new HashSet<>());
        AtomicLong total = new AtomicLong(0);

        for (int t = 0; t < threadCount; t++) {
            new Thread(() -> {
                try {
                    startLatch.await();
                    for (int i = 0; i < perThread; i++) {
                        long id = IdWorker.nextId();
                        allIds.add(id);
                        total.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            }, "id-worker-" + t).start();
        }

        startLatch.countDown();
        doneLatch.await();

        assertEquals(threadCount * perThread, total.get(), "总生成数应正确");
        assertEquals(threadCount * perThread, allIds.size(), "并发生成不应出现重复 ID");
    }

    @Test
    @DisplayName("构造参数越界抛出 IllegalArgumentException")
    void testConstructor_IllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> new IdWorker(-1L, 1L));
        assertThrows(IllegalArgumentException.class, () -> new IdWorker(32L, 1L));
        assertThrows(IllegalArgumentException.class, () -> new IdWorker(1L, -1L));
        assertThrows(IllegalArgumentException.class, () -> new IdWorker(1L, 32L));
    }
}
