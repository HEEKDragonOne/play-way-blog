package com.tothefor.marketing.service;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.bo.AwardRecordQueryBO;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.entity.PageResult;
import com.tothefor.marketing.constant.MarketingConstants;
import com.tothefor.marketing.service.impl.MarketingAwardRecordServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 验证后台发奖记录服务固定业务编码、归属隔离与补发/回滚委派。
 */
@ExtendWith(MockitoExtension.class)
class MarketingAwardRecordServiceTest {

    @Mock
    private AwardApi awardApi;

    @InjectMocks
    private MarketingAwardRecordServiceImpl marketingAwardRecordService;

    private static final String BIZ = MarketingConstants.DEFAULT_BUSINESS_CODE;

    @BeforeEach
    void verifyConstant() {
        assertEquals("tothefor", BIZ);
    }

    private AwardRecordVO recordVO(String businessCode, Integer status) {
        AwardRecordVO vo = new AwardRecordVO();
        vo.setId(1L);
        vo.setBusinessCode(businessCode);
        vo.setSourceCode("L00000001");
        vo.setPoolCode("A00000001");
        vo.setRuleCode("R00000001");
        vo.setUserId("user-001");
        vo.setSendStatus(status);
        return vo;
    }

    @Test
    @DisplayName("分页查询强制使用默认业务编码，忽略前端伪造编码")
    void pageRecordsForcesBusinessCode() {
        AwardRecordQueryBO query = new AwardRecordQueryBO();
        query.setBusinessCode("forged");
        query.setSourceCode("L00000001");
        when(awardApi.pageRecords(any(AwardRecordQueryBO.class)))
                .thenReturn(PageResult.of(List.of(recordVO(BIZ, 1)), 1L, 1L, 20L));

        PageResult<AwardRecordVO> result = marketingAwardRecordService.pageRecords(query);

        assertEquals(BIZ, query.getBusinessCode());
        assertEquals(1, result.getRecords().size());
        verify(awardApi).pageRecords(query);
    }

    @Test
    @DisplayName("补发与回滚先校验归属，跨业务记录拒绝操作")
    void resendAndRollbackCheckOwnership() {
        when(awardApi.getRecordById(1L)).thenReturn(recordVO("other", 2));
        assertThrows(BizRuntimeException.class, () -> marketingAwardRecordService.getRecord(1L));
        assertThrows(BizRuntimeException.class, () -> marketingAwardRecordService.resend(1L));
        assertThrows(BizRuntimeException.class, () -> marketingAwardRecordService.rollback(1L, null));
        verify(awardApi, never()).resendPrize(anyString(), anyLong());
        verify(awardApi, never()).rollbackSendPrize(anyLong(), anyString());

        when(awardApi.getRecordById(2L)).thenReturn(recordVO(BIZ, 2));
        when(awardApi.resendPrize(BIZ, 2L)).thenReturn(recordVO(BIZ, 3));
        when(awardApi.rollbackSendPrize(2L, "后台手动回滚")).thenReturn(true);

        assertEquals(BIZ, marketingAwardRecordService.resend(2L).getBusinessCode());
        assertEquals(BIZ, marketingAwardRecordService.rollback(2L, "  ").getBusinessCode());
        verify(awardApi).resendPrize(BIZ, 2L);
        verify(awardApi).rollbackSendPrize(2L, "后台手动回滚");
    }
}
