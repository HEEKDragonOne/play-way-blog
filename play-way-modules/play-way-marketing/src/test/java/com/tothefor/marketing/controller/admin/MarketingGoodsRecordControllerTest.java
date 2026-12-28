package com.tothefor.marketing.controller.admin;

import com.tothefor.goods.vo.GoodsRecordVO;
import com.tothefor.core.constant.CoreConstants;
import com.tothefor.marketing.service.MarketingGoodsService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 验证后台道具记录列表接口业务编码参数默认值与透传 */
@ExtendWith(MockitoExtension.class)
class MarketingGoodsRecordControllerTest {

    @Mock
    private MarketingGoodsService marketingGoodsService;

    @InjectMocks
    private MarketingGoodsRecordController marketingGoodsRecordController;

    @Test
    @DisplayName("未提供 businessCode 时使用默认业务编码")
    void listUsesDefaultBusinessCode() {
        when(marketingGoodsService.listRecords(CoreConstants.DEFAULT_BUSINESS_CODE, "points_10", "u1", "ACQUIRE", 20))
                .thenReturn(List.of(new GoodsRecordVO()));

        assertEquals(1, marketingGoodsRecordController.list(null, "points_10", "u1", "ACQUIRE", 20).size());
        verify(marketingGoodsService).listRecords(CoreConstants.DEFAULT_BUSINESS_CODE, "points_10", "u1", "ACQUIRE", 20);
    }

    @Test
    @DisplayName("传入 businessCode 时按实际值查询")
    void listUsesPassedBusinessCode() {
        when(marketingGoodsService.listRecords("custom-biz", "points_10", "u1", "ACQUIRE", 20))
                .thenReturn(List.of(new GoodsRecordVO()));

        assertEquals(1, marketingGoodsRecordController.list("custom-biz", "points_10", "u1", "ACQUIRE", 20).size());
        verify(marketingGoodsService).listRecords("custom-biz", "points_10", "u1", "ACQUIRE", 20);
    }
}
