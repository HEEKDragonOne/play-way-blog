package com.tothefor.award.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.tothefor.award.entity.AwardPool;
import com.tothefor.award.mapper.AwardPoolMapper;
import com.tothefor.award.mapper.AwardRuleMapper;
import com.tothefor.award.service.impl.AwardPoolServiceImpl;
import com.tothefor.core.BizRuntimeException;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 校验奖池状态直接更新逻辑。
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
}
