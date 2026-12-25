package com.tothefor.marketing.service;

import com.tothefor.award.api.AwardApi;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.goods.api.GoodsApi;
import com.tothefor.goods.bo.GoodsBO;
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
 * 验证后台道具服务创建默认值回填与按实际业务编码透传。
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
    @DisplayName("列表查询按传入业务编码透传")
    void testListPassesThroughBusinessCode() {
        when(goodsApi.listGoodsByCondition("other-business", "积分", 1))
                .thenReturn(List.of(goodsVO("other-business")));

        List<GoodsVO> list = marketingGoodsService.listGoods("other-business", "积分", 1);

        assertEquals(1, list.size());
        verify(goodsApi).listGoodsByCondition("other-business", "积分", 1);
    }

    @Test
    @DisplayName("记录列表查询按传入业务编码透传")
    void testListRecordsPassesThroughBusinessCode() {
        when(goodsApi.listRecords("other-business", "points_10", "u1", "ACQUIRE", 20))
                .thenReturn(List.of());

        assertTrue(marketingGoodsService.listRecords("other-business", "points_10", "u1", "ACQUIRE", 20).isEmpty());
        verify(goodsApi).listRecords("other-business", "points_10", "u1", "ACQUIRE", 20);
    }

    @Test
    @DisplayName("新增时业务编码为空才回填默认值，保留其余入参不做多余置空")
    void testCreateDefaultsOnlyWhenBlank() {
        GoodsBO bo = goodsBO();
        bo.setBusinessCode(null);
        bo.setId(99L);
        when(goodsApi.createGoods(any(GoodsBO.class))).thenReturn(goodsVO("tothefor"));

        marketingGoodsService.createGoods(bo);

        ArgumentCaptor<GoodsBO> captor = ArgumentCaptor.forClass(GoodsBO.class);
        verify(goodsApi).createGoods(captor.capture());
        assertEquals("tothefor", captor.getValue().getBusinessCode());
        assertEquals(99L, captor.getValue().getId());
        assertEquals("hacked_code", captor.getValue().getGoodsCode());
        assertEquals("10积分", captor.getValue().getGoodsName());
    }

    @Test
    @DisplayName("新增时前端已传业务编码则原样保留")
    void testCreateKeepsPassedBusinessCode() {
        GoodsBO bo = goodsBO();
        when(goodsApi.createGoods(any(GoodsBO.class))).thenReturn(goodsVO("other-business"));

        marketingGoodsService.createGoods(bo);

        ArgumentCaptor<GoodsBO> captor = ArgumentCaptor.forClass(GoodsBO.class);
        verify(goodsApi).createGoods(captor.capture());
        assertEquals("other-business", captor.getValue().getBusinessCode());
    }

    @Test
    @DisplayName("更新时透传前端实际业务编码，不额外查询道具")
    void testUpdatePassesThroughBusinessCode() {
        when(goodsApi.updateGoods(any(GoodsBO.class))).thenReturn(1);

        GoodsBO bo = goodsBO();
        bo.setId(7L);
        assertEquals(1, marketingGoodsService.updateGoods(bo));

        ArgumentCaptor<GoodsBO> captor = ArgumentCaptor.forClass(GoodsBO.class);
        verify(goodsApi).updateGoods(captor.capture());
        assertEquals(7L, captor.getValue().getId());
        assertEquals("other-business", captor.getValue().getBusinessCode());
        verify(goodsApi, never()).getById(any());
    }

    @Test
    @DisplayName("状态切换直接按 id 与 status 委派，不做多余查询")
    void testChangeStatusDelegatesDirectly() {
        when(goodsApi.updateStatus(7L, 0)).thenReturn(1);

        assertEquals(1, marketingGoodsService.changeStatus(7L, 0));

        verify(goodsApi).updateStatus(7L, 0);
        verify(goodsApi, never()).getById(any());
    }

    @Test
    @DisplayName("按主键查询直接委派，不校验默认业务编码")
    void testGetDelegatesById() {
        GoodsVO other = goodsVO("other-business");
        when(goodsApi.getById(7L)).thenReturn(other);

        assertSame(other, marketingGoodsService.getGoods(7L));
        verify(goodsApi).getById(7L);
    }

    @Test
    @DisplayName("删除按道具实际业务编码校验规则引用后仅按主键执行")
    void testDeleteById() {
        GoodsVO other = goodsVO("other-business");
        other.setGoodsCode("points_10");
        when(goodsApi.getById(7L)).thenReturn(other);
        when(awardApi.countRulesByGoodsCode("other-business", "points_10")).thenReturn(0L);

        marketingGoodsService.deleteGoods(7L);

        verify(awardApi).countRulesByGoodsCode("other-business", "points_10");
        verify(goodsApi).deleteById(7L);
    }

    @Test
    @DisplayName("道具被奖池规则引用时拒绝删除")
    void testDeleteRejectsReferencedGoods() {
        GoodsVO other = goodsVO("other-business");
        other.setGoodsCode("points_10");
        when(goodsApi.getById(7L)).thenReturn(other);
        when(awardApi.countRulesByGoodsCode("other-business", "points_10")).thenReturn(2L);

        assertThrows(BizRuntimeException.class, () -> marketingGoodsService.deleteGoods(7L));
        verify(goodsApi, never()).deleteById(anyLong());
    }
}
