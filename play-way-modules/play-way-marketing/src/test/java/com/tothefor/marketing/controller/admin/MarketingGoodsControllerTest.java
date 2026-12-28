package com.tothefor.marketing.controller.admin;

import com.tothefor.goods.vo.GoodsVO;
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

/** 验证后台道具列表接口业务编码参数默认值与透传 */
@ExtendWith(MockitoExtension.class)
class MarketingGoodsControllerTest {

    @Mock
    private MarketingGoodsService marketingGoodsService;

    @InjectMocks
    private MarketingGoodsController marketingGoodsController;

    @Test
    @DisplayName("未提供 businessCode 时使用默认业务编码")
    void listUsesDefaultBusinessCode() {
        when(marketingGoodsService.listGoods(CoreConstants.DEFAULT_BUSINESS_CODE, "积分", 1))
                .thenReturn(List.of(new GoodsVO()));

        assertEquals(1, marketingGoodsController.list(null, "积分", 1).size());
        verify(marketingGoodsService).listGoods(CoreConstants.DEFAULT_BUSINESS_CODE, "积分", 1);
    }

    @Test
    @DisplayName("传入 businessCode 时按实际值查询")
    void listUsesPassedBusinessCode() {
        when(marketingGoodsService.listGoods("custom-biz", "积分", 1))
                .thenReturn(List.of(new GoodsVO()));

        assertEquals(1, marketingGoodsController.list("custom-biz", "积分", 1).size());
        verify(marketingGoodsService).listGoods("custom-biz", "积分", 1);
    }
}
