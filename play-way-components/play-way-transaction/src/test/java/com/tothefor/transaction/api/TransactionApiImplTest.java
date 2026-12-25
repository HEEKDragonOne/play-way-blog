package com.tothefor.transaction.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.transaction.support.DefaultTransactionDefinition;

import java.lang.reflect.UndeclaredThrowableException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionApiImplTest {

    @Mock
    private PlatformTransactionManager transactionManager;
    @Mock
    private TransactionStatus status;

    private TransactionApi transactionApi;

    @BeforeEach
    void setUp() {
        transactionApi = new TransactionApiImpl(transactionManager);
    }

    @Test
    void executeWithDefaultDefinitionCommitsAndReturnsResult() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class))).thenReturn(status);

        Integer result = transactionApi.execute(s -> 42);

        assertEquals(42, result);
        verify(transactionManager).getTransaction(any(DefaultTransactionDefinition.class));
        verify(transactionManager).commit(status);
    }

    @Test
    void executeWithCustomDefinitionUsesGivenDefinition() {
        TransactionDefinition definition = new DefaultTransactionDefinition(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        when(transactionManager.getTransaction(definition)).thenReturn(status);

        String result = transactionApi.execute(definition, s -> "ok");

        assertEquals("ok", result);
        verify(transactionManager).commit(status);
    }

    @Test
    void executeRollsBackAndRethrowsRuntimeException() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class))).thenReturn(status);
        IllegalStateException expected = new IllegalStateException("boom");

        IllegalStateException actual = assertThrows(IllegalStateException.class,
                () -> transactionApi.execute(s -> {
                    throw expected;
                }));

        assertSame(expected, actual);
        verify(transactionManager).rollback(status);
        verify(transactionManager, never()).commit(status);
    }

    @Test
    void executeRollsBackAndRethrowsError() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class))).thenReturn(status);
        AssertionError expected = new AssertionError("fatal");

        AssertionError actual = assertThrows(AssertionError.class,
                () -> transactionApi.execute(s -> {
                    throw expected;
                }));

        assertSame(expected, actual);
        verify(transactionManager).rollback(status);
    }

    @Test
    void executeRollsBackAndWrapsCheckedException() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class))).thenReturn(status);
        Exception checked = new Exception("checked");

        UndeclaredThrowableException actual = assertThrows(UndeclaredThrowableException.class,
                () -> transactionApi.execute(s -> {
                    throw sneakyThrow(checked);
                }));

        assertSame(checked, actual.getCause());
        verify(transactionManager).rollback(status);
    }

    @Test
    void rollbackFailurePreservesApplicationException() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class))).thenReturn(status);
        IllegalStateException expected = new IllegalStateException("business");
        TransactionSystemException rollbackFailure = new TransactionSystemException("rollback failed");
        org.mockito.Mockito.doThrow(rollbackFailure).when(transactionManager).rollback(status);

        TransactionSystemException actual = assertThrows(TransactionSystemException.class,
                () -> transactionApi.execute(s -> {
                    throw expected;
                }));

        assertSame(rollbackFailure, actual);
        assertSame(expected, actual.getApplicationException());
    }

    @SuppressWarnings("unchecked")
    private static <E extends Throwable> RuntimeException sneakyThrow(Throwable ex) throws E {
        throw (E) ex;
    }
}
