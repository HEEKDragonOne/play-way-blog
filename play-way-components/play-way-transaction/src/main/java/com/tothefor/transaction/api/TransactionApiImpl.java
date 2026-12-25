package com.tothefor.transaction.api;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.support.TransactionCallback;

import java.lang.reflect.UndeclaredThrowableException;

/**
 * 本地编程式事务实现：手动开启事务、提交或按异常回滚。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
@RequiredArgsConstructor
public class TransactionApiImpl implements TransactionApi {

    private static final Logger LOGGER = LoggerFactory.getLogger(TransactionApiImpl.class);

    private final PlatformTransactionManager transactionManager;

    @Override
    public <T> T execute(TransactionDefinition transactionDefinition, TransactionCallback<T> action) throws TransactionException {
        TransactionStatus status = this.transactionManager.getTransaction(transactionDefinition);
        T result;
        try {
            result = action.doInTransaction(status);
        } catch (RuntimeException ex) {
            rollbackOnException(status, ex);
            throw ex;
        } catch (Error err) {
            rollbackOnException(status, err);
            throw err;
        } catch (Throwable ex) {
            rollbackOnException(status, ex);
            throw new UndeclaredThrowableException(ex, "TransactionCallback threw undeclared checked exception");
        }
        this.transactionManager.commit(status);
        return result;
    }

    @Override
    public <T> T execute(TransactionCallback<T> action) throws TransactionException {
        return this.execute(new DefaultTransactionDefinition(), action);
    }

    /**
     * 执行回滚，并处理回滚过程自身抛出的异常。
     *
     * @param status 当前事务状态
     * @param ex     业务抛出的异常或错误
     */
    private void rollbackOnException(TransactionStatus status, Throwable ex) throws TransactionException {
        try {
            this.transactionManager.rollback(status);
        } catch (TransactionSystemException ex2) {
            LOGGER.error("Application exception overridden by rollback exception", ex);
            ex2.initApplicationException(ex);
            throw ex2;
        } catch (RuntimeException ex2) {
            LOGGER.error("Application exception overridden by rollback exception", ex);
            throw ex2;
        } catch (Error err) {
            LOGGER.error("Application exception overridden by rollback error", ex);
            throw err;
        }
    }
}
