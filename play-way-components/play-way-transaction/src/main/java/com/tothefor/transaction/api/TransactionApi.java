package com.tothefor.transaction.api;

import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionCallback;

/**
 * 本地编程式事务接口。
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface TransactionApi {

    /**
     * 按指定事务定义执行回调，并在回调成功返回后提交事务，抛出异常时回滚。
     *
     * @param transactionDefinition 事务定义
     * @param action                事务内执行的回调
     * @param <T>                   返回值类型
     * @return 回调返回值，无返回值时为 {@code null}
     * @throws TransactionException 事务初始化、回滚或系统异常
     * @throws RuntimeException     回调抛出的运行时异常
     */
    <T> T execute(TransactionDefinition transactionDefinition, TransactionCallback<T> action) throws TransactionException;

    /**
     * 使用默认事务定义执行回调。
     *
     * @param action 事务内执行的回调
     * @param <T>    返回值类型
     * @return 回调返回值，无返回值时为 {@code null}
     * @throws TransactionException 事务初始化、回滚或系统异常
     * @throws RuntimeException     回调抛出的运行时异常
     */
    <T> T execute(TransactionCallback<T> action) throws TransactionException;
}
