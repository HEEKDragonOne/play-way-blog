package com.tothefor.goods.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.goods.bo.GoodsRecordBO;
import com.tothefor.goods.entity.Goods;
import com.tothefor.goods.entity.GoodsRecord;
import com.tothefor.goods.enums.GoodsChangeTypeEnum;
import com.tothefor.goods.mapper.GoodsMapper;
import com.tothefor.goods.mapper.GoodsRecordMapper;
import com.tothefor.goods.service.impl.GoodsRecordServiceImpl;
import com.tothefor.goods.vo.GoodsIssueStatsVO;
import com.tothefor.goods.vo.GoodsRecordVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 覆盖单表道具获取/消耗记录的登记、校验与发放统计聚合逻辑。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GoodsRecordServiceTest {

    private static final String BIZ = "tothefor";

    @BeforeAll
    static void initLambdaCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Goods.class);
        TableInfoHelper.initTableInfo(assistant, GoodsRecord.class);
    }

    @Mock
    private GoodsMapper goodsMapper;

    @Mock
    private GoodsRecordMapper goodsRecordMapper;

    @InjectMocks
    private GoodsRecordServiceImpl goodsRecordService;

    private Goods goods() {
        Goods goods = new Goods();
        goods.setId(10L);
        goods.setBusinessCode(BIZ);
        goods.setGoodsCode("G0000001");
        goods.setGoodsName("10积分");
        return goods;
    }

    private GoodsRecordBO recordBO(GoodsChangeTypeEnum type, int quantity) {
        GoodsRecordBO bo = new GoodsRecordBO();
        bo.setBusinessCode(BIZ);
        bo.setGoodsCode("G0000001");
        bo.setUserId("u-1");
        bo.setChangeType(type);
        bo.setQuantity(quantity);
        bo.setSource("ADMIN_GRANT");
        return bo;
    }

    @Test
    @DisplayName("登记记录：按奖品编码校验，原样保存调用方传入的来源")
    void createRecordSnapshotAndSource() {
        when(goodsMapper.selectByBusinessCodeAndCode(BIZ, "G0000001")).thenReturn(goods());
        when(goodsRecordMapper.insert(any(GoodsRecord.class))).thenReturn(1);

        GoodsRecordBO acquire = recordBO(GoodsChangeTypeEnum.ACQUIRE, 3);
        GoodsRecordVO acquired = goodsRecordService.createRecord(acquire);
        assertEquals("G0000001", acquired.getGoodsCode());
        assertEquals("ADMIN_GRANT", acquired.getSource());
        assertEquals(BIZ, acquired.getBusinessCode());
        assertNotNull(acquired.getCreateTime());

        GoodsRecordBO consume = recordBO(GoodsChangeTypeEnum.CONSUME, 2);
        consume.setSource("用户自定义来源：积分兑换");
        GoodsRecordVO consumed = goodsRecordService.createRecord(consume);
        assertEquals("用户自定义来源：积分兑换", consumed.getSource());
        assertEquals(GoodsChangeTypeEnum.CONSUME, consumed.getChangeType());

        ArgumentCaptor<GoodsRecord> captor = ArgumentCaptor.forClass(GoodsRecord.class);
        verify(goodsRecordMapper, times(2)).insert(captor.capture());
        assertEquals("用户自定义来源：积分兑换", captor.getAllValues().get(1).getSource());
    }

    @Test
    @DisplayName("登记记录：校验数量、来源长度与跨业务奖品")
    void createRecordValidation() {
        GoodsRecordBO bo = recordBO(GoodsChangeTypeEnum.ACQUIRE, 0);
        assertThrows(BizRuntimeException.class, () -> goodsRecordService.createRecord(bo));

        bo.setQuantity(1);
        bo.setSource(" ");
        assertThrows(BizRuntimeException.class, () -> goodsRecordService.createRecord(bo));

        bo.setSource("S".repeat(129));
        assertThrows(BizRuntimeException.class, () -> goodsRecordService.createRecord(bo));

        bo.setSource("ADMIN_GRANT");
        bo.setGoodsCode(" ");
        assertThrows(BizRuntimeException.class, () -> goodsRecordService.createRecord(bo));

        bo.setGoodsCode("G0000001");
        when(goodsMapper.selectByBusinessCodeAndCode(BIZ, "G0000001")).thenReturn(null);
        assertThrows(BizRuntimeException.class, () -> goodsRecordService.createRecord(bo));
    }

    @Test
    @DisplayName("发放统计：按奖品编码合并发放与消耗汇总，并覆盖无记录奖品")
    void getIssueStatsMergesSingleTableStats() {
        Goods g2 = new Goods();
        g2.setId(20L);
        g2.setBusinessCode(BIZ);
        g2.setGoodsCode("G0000002");
        g2.setGoodsName("优惠券");
        when(goodsMapper.selectAllByBusinessCode(BIZ)).thenReturn(List.of(goods(), g2));

        GoodsIssueStatsVO stat = new GoodsIssueStatsVO();
        stat.setGoodsCode("G0000001");
        stat.setAcquireCount(3L);
        stat.setAcquireQuantity(7L);
        stat.setConsumeQuantity(4L);
        stat.setNetQuantity(3L);
        when(goodsRecordMapper.selectStats(BIZ)).thenReturn(List.of(stat));

        List<GoodsIssueStatsVO> stats = goodsRecordService.getIssueStats(BIZ);
        assertEquals(2, stats.size());
        assertEquals("G0000001", stats.get(0).getGoodsCode());
        assertEquals(3L, stats.get(0).getAcquireCount());
        assertEquals(7L, stats.get(0).getAcquireQuantity());
        assertEquals(4L, stats.get(0).getConsumeQuantity());
        assertEquals(3L, stats.get(0).getNetQuantity());
        assertEquals(0L, stats.get(1).getAcquireQuantity());
        assertEquals("优惠券", stats.get(1).getGoodsName());
    }
}
