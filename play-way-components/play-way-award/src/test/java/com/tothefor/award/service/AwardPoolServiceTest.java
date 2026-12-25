package com.tothefor.award.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.entity.AwardPool;
import com.tothefor.award.entity.AwardRule;
import com.tothefor.award.mapper.AwardPoolMapper;
import com.tothefor.award.mapper.AwardRuleMapper;
import com.tothefor.award.service.impl.AwardPoolServiceImpl;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.transaction.api.TransactionApi;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionCallback;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 校验奖池状态直接更新与事务边界。
 */
@ExtendWith(MockitoExtension.class)
class AwardPoolServiceTest {

    @BeforeAll
    static void initLambdaCache() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AwardPool.class);
    }

    @Mock
    private AwardPoolMapper awardPoolMapper;

    @Mock
    private AwardRuleMapper awardRuleMapper;

    @Mock
    private TransactionApi transactionApi;

    @InjectMocks
    private AwardPoolServiceImpl awardPoolService;

    @Test
    @DisplayName("updateStatus 仅按 id 更新 status 与 update_time，不做前置查询")
    void updateStatusOnlyStatus() {
        when(awardPoolMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);

        assertEquals(1, awardPoolService.updateStatus(7L, 0));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaUpdateWrapper<AwardPool>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(awardPoolMapper).update(isNull(), captor.capture());
        String sqlSegment = captor.getValue().getSqlSet() + " " + captor.getValue().getSqlSegment();
        assertTrue(sqlSegment.contains("status"));
        assertTrue(sqlSegment.contains("update_time"));
        assertFalse(sqlSegment.contains("pool_name"));
        assertFalse(sqlSegment.contains("business_code"));
        verify(awardPoolMapper, never()).selectById(any());
    }

    @Test
    @DisplayName("updateStatus 拒绝非法状态与空主键")
    void updateStatusInvalid() {
        assertThrows(BizRuntimeException.class, () -> awardPoolService.updateStatus(7L, 9));
        assertThrows(BizRuntimeException.class, () -> awardPoolService.updateStatus(null, 0));
        verify(awardPoolMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("updatePool 按 id 单条更新，不查库、不回查，也不改写业务编码与奖池编码")
    void updatePoolOnlyById() {
        when(awardPoolMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);
        AwardPoolBO bo = new AwardPoolBO();
        bo.setId(7L);
        bo.setBusinessCode("biz");
        bo.setPoolCode("A00000001");
        bo.setPoolName("新名称");
        bo.setStartTime(LocalDateTime.of(2026, 1, 1, 0, 0));
        bo.setEndTime(LocalDateTime.of(2026, 12, 31, 0, 0));
        bo.setStatus(1);

        assertEquals(1, awardPoolService.updatePool(bo));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaUpdateWrapper<AwardPool>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(awardPoolMapper).update(isNull(), captor.capture());
        String sqlSegment = captor.getValue().getSqlSet() + " " + captor.getValue().getSqlSegment();
        assertTrue(sqlSegment.contains("pool_name"));
        assertTrue(sqlSegment.contains("start_time"));
        assertTrue(sqlSegment.contains("end_time"));
        assertTrue(sqlSegment.contains("status"));
        assertTrue(sqlSegment.contains("update_time"));
        assertTrue(sqlSegment.contains("id"), "更新条件应包含 id: " + sqlSegment);
        assertFalse(sqlSegment.contains("business_code"));
        assertFalse(sqlSegment.contains("pool_code"));
        verify(awardPoolMapper, never()).selectById(any());
    }

    @Test
    @DisplayName("updatePool 校验业务编码、奖池编码与时间区间")
    void updatePoolInvalidParams() {
        AwardPoolBO bo = new AwardPoolBO();
        bo.setId(7L);
        bo.setPoolCode("A00000001");
        assertThrows(BizRuntimeException.class, () -> awardPoolService.updatePool(bo));
        bo.setBusinessCode("biz");
        bo.setPoolCode(null);
        assertThrows(BizRuntimeException.class, () -> awardPoolService.updatePool(bo));
        bo.setPoolCode("A00000001");
        bo.setStartTime(LocalDateTime.of(2026, 12, 31, 0, 0));
        bo.setEndTime(LocalDateTime.of(2026, 1, 1, 0, 0));
        assertThrows(BizRuntimeException.class, () -> awardPoolService.updatePool(bo));
        verify(awardPoolMapper, never()).update(any(), any());
    }

    private boolean[] stubTxFlag() {
        boolean[] inTx = {false};
        when(transactionApi.execute(any(TransactionCallback.class))).thenAnswer(invocation -> {
            inTx[0] = true;
            try {
                TransactionCallback<?> callback = invocation.getArgument(0);
                return callback.doInTransaction(null);
            } finally {
                inTx[0] = false;
            }
        });
        return inTx;
    }

    @Test
    @DisplayName("createPool 仅奖池与兜底规则写入在事务内，编码查重在事务外")
    void createPoolTransactionOnlyCoversWrites() {
        boolean[] inTx = stubTxFlag();
        when(awardPoolMapper.selectByCode(eq("biz"), anyString())).thenAnswer(invocation -> {
            assertFalse(inTx[0]);
            return null;
        });
        when(awardPoolMapper.insert(any(AwardPool.class))).thenAnswer(invocation -> {
            assertTrue(inTx[0]);
            return 1;
        });
        when(awardRuleMapper.insert(any(AwardRule.class))).thenAnswer(invocation -> {
            assertTrue(inTx[0]);
            return 1;
        });

        AwardPoolBO bo = new AwardPoolBO();
        bo.setBusinessCode("biz");
        bo.setPoolName("测试奖池");
        assertNotNull(awardPoolService.createPool(bo));
    }

    @Test
    @DisplayName("deletePool 仅级联删除在事务内，奖池查询在事务外")
    void deletePoolTransactionOnlyCoversWrites() {
        boolean[] inTx = stubTxFlag();
        when(awardPoolMapper.selectById(7L)).thenAnswer(invocation -> {
            assertFalse(inTx[0]);
            AwardPool pool = new AwardPool();
            pool.setId(7L);
            pool.setBusinessCode("biz");
            pool.setPoolCode("A00000001");
            return pool;
        });
        when(awardRuleMapper.deleteByPoolCode("biz", "A00000001")).thenAnswer(invocation -> {
            assertTrue(inTx[0]);
            return 1;
        });
        when(awardPoolMapper.deleteById(7L)).thenAnswer(invocation -> {
            assertTrue(inTx[0]);
            return 1;
        });

        assertTrue(awardPoolService.deletePool(7L));
    }
}
