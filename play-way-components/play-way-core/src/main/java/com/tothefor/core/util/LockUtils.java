package com.tothefor.core.util;

import com.tothefor.core.service.LockService;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Objects;
/** 分布式锁释放工具类 */
public final class LockUtils {

    private LockUtils() {
    }

    /**
     * 在当前事务结束后释放锁；无事务时立即释放。需在加锁成功后调用。
     *
     * @param lockService 锁服务
     * @param lockKey     锁 Key
     */
    public static void releaseAfterTransaction(LockService lockService, String lockKey) {
        if (!Objects.nonNull(lockService) || !Objects.nonNull(lockKey)) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                /**
                 * 事务完成（提交或回滚）后释放锁。
                 *
                 * @param status 事务完成状态，提交或回滚
                 */
                @Override
                public void afterCompletion(int status) {
                    lockService.unlock(lockKey);
                }
            });
        } else {
            lockService.unlock(lockKey);
        }
    }
}
