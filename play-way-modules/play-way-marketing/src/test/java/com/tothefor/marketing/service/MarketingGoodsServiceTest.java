package com.tothefor.marketing.service;

import com.tothefor.award.api.AwardApi;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.goods.api.GoodsApi;
import com.tothefor.goods.bo.GoodsBO;
import com.tothefor.goods.bo.GoodsStatusBO;
import com.tothefor.goods.enums.GoodsTypeEnum;
import com.tothefor.goods.vo.GoodsVO;
import com.tothefor.marketing.constant.MarketingConstants;
import com.tothefor.marketing.service.impl.MarketingGoodsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 验证后台道具服务所有调用均使用默认业务编码，并做归属隔离。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class MarketingGoodsServiceTest {

    @Mock
    private GoodsApi goodsApi;

    @Mock
    private AwardApi awardApi;

    @InjectMocks
    private MarketingGoodsServiceImpl marketingGoodsService;

    private GoodsVO goodsVO(String businessCode) {
        GoodsVO vo = new GoodsVO();
        vo.setId(7L);
        vo.setBusinessCode(businessCode);
        vo.setGoodsName("10积分");
        return vo;
    }

    private GoodsBO goodsBO() {
        GoodsBO bo = new GoodsBO();
        bo.setBusinessCode("other-business");
        bo.setGoodsCode("hacked_code");
        bo.setGoodsName("10积分");
        bo.setGoodsType(GoodsTypeEnum.POINTS);
        bo.setGoodsValue(10L);
        return bo;
    }

    @BeforeEach
    void verifyConstant() {
        assertEquals("tothefor", MarketingConstants.DEFAULT_BUSINESS_CODE);
    }

    @Test
    @DisplayName("列表查询固定使用默认业务编码")
    void testListUsesDefaultBusinessCode() {
        when(goodsApi.listGoodsByCondition(MarketingConstants.DEFAULT_BUSINESS_CODE, null, null))
                .thenReturn(List.of(goodsVO(MarketingConstants.DEFAULT_BUSINESS_CODE)));

        List<GoodsVO> list = marketingGoodsService.listGoods();

        assertEquals(1, list.size());
        verify(goodsApi).listGoodsByCondition("tothefor", null, null);
    }

    @Test
    @DisplayName("新增时覆盖入参业务编码、id 与 goodsCode")
    void testCreateOverridesBusinessCode() {
        GoodsBO bo = goodsBO();
        bo.setId(99L);
        when(goodsApi.createGoods(any(GoodsBO.class))).thenReturn(goodsVO("tothefor"));

        marketingGoodsService.createGoods(bo);

        ArgumentCaptor<GoodsBO> captor = ArgumentCaptor.forClass(GoodsBO.class);
        verify(goodsApi).createGoods(captor.capture());
        assertEquals("tothefor", captor.getValue().getBusinessCode());
        assertNull(captor.getValue().getId());
        assertNull(captor.getValue().getGoodsCode());
        assertEquals("10积分", captor.getValue().getGoodsName());
    }

    @Test
    @DisplayName("更新时校验归属并强制默认业务编码")
    void testUpdateOwnedGoods() {
        when(goodsApi.getById(7L)).thenReturn(goodsVO("tothefor"));
        when(goodsApi.updateGoods(any(GoodsBO.class))).thenReturn(goodsVO("tothefor"));

        GoodsBO bo = goodsBO();
        marketingGoodsService.updateGoods(7L, bo);

        ArgumentCaptor<GoodsBO> captor = ArgumentCaptor.forClass(GoodsBO.class);
        verify(goodsApi).updateGoods(captor.capture());
        assertEquals(7L, captor.getValue().getId());
        assertEquals("tothefor", captor.getValue().getBusinessCode());
        assertNull(captor.getValue().getGoodsCode());
    }

    @Test
    @DisplayName("更新非当前业务的道具 → 拒绝")
    void testUpdateOtherBusinessRejected() {
        when(goodsApi.getById(7L)).thenReturn(goodsVO("other"));

        assertThrows(BizRuntimeException.class, () -> marketingGoodsService.updateGoods(7L, goodsBO()));
        verify(goodsApi, never()).updateGoods(any());
    }

    @Test
    @DisplayName("状态切换携带默认业务编码，避免跨业务操作")
    void testChangeStatusCarriesBusinessCode() {
        when(goodsApi.changeStatus(any(GoodsStatusBO.class))).thenReturn(goodsVO("tothefor"));

        marketingGoodsService.changeStatus(7L, 0);

        ArgumentCaptor<GoodsStatusBO> captor = ArgumentCaptor.forClass(GoodsStatusBO.class);
        verify(goodsApi).changeStatus(captor.capture());
        assertEquals("tothefor", captor.getValue().getBusinessCode());
        assertEquals(7L, captor.getValue().getId());
        assertEquals(0, captor.getValue().getStatus());
    }

    @Test
    @DisplayName("删除按默认业务编码与主键执行，并校验奖池规则引用")
    void testDeleteUsesDefaultBusinessCode() {
        GoodsVO own = goodsVO("tothefor");
        own.setGoodsCode("points_10");
        when(goodsApi.getById(7L)).thenReturn(own);
        when(awardApi.countRulesByGoodsCode("tothefor", "points_10")).thenReturn(0L);

        marketingGoodsService.deleteGoods(7L);

        verify(awardApi).countRulesByGoodsCode("tothefor", "points_10");
        verify(goodsApi).deleteByBusinessCodeAndId("tothefor", 7L);
    }

    @Test
    @DisplayName("道具被奖池规则引用时拒绝删除")
    void testDeleteRejectsReferencedGoods() {
        GoodsVO own = goodsVO("tothefor");
        own.setGoodsCode("points_10");
        when(goodsApi.getById(7L)).thenReturn(own);
        when(awardApi.countRulesByGoodsCode("tothefor", "points_10")).thenReturn(2L);

        assertThrows(BizRuntimeException.class, () -> marketingGoodsService.deleteGoods(7L));
        verify(goodsApi, never()).deleteByBusinessCodeAndId(anyString(), anyLong());
    }
}
