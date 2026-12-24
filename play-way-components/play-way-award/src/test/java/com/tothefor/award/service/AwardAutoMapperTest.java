package com.tothefor.award.service;

import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.bo.AwardRuleBO;
import com.tothefor.award.entity.AwardPool;
import com.tothefor.award.entity.AwardRecord;
import com.tothefor.award.entity.AwardRule;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.award.vo.AwardRuleVO;
import com.tothefor.core.util.MapstructUtils;
import com.tothefor.goods.enums.GoodsTypeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** 校验 award 模块 BO/VO 与 Entity 的 @AutoMapper 映射一致性 */
@DisplayName("award 实体映射测试")
class AwardAutoMapperTest {

    @Test
    @DisplayName("AwardPool BO/VO 与 Entity 互转")
    void awardPoolMapping() {
        AwardPoolBO bo = new AwardPoolBO();
        bo.setBusinessCode("tothefor");
        bo.setPoolCode("A00000001");
        bo.setPoolName("抽奖奖池");
        LocalDateTime now = LocalDateTime.now();
        bo.setStartTime(now.minusDays(1));
        bo.setEndTime(now.plusDays(1));
        bo.setStatus(1);

        AwardPool entity = MapstructUtils.convert(bo, AwardPool.class);
        assertEquals("tothefor", entity.getBusinessCode());
        assertEquals("A00000001", entity.getPoolCode());
        assertEquals("抽奖奖池", entity.getPoolName());
        assertEquals(now.minusDays(1), entity.getStartTime());

        AwardPoolVO vo = MapstructUtils.convert(entity, AwardPoolVO.class);
        assertEquals("A00000001", vo.getPoolCode());
        assertEquals(1, vo.getStatus().intValue());
        assertEquals(now.plusDays(1), vo.getEndTime());
    }

    @Test
    @DisplayName("AwardRule BO/VO 与 Entity 互转保留规则编码、奖品编码、概率、数量限制与保底次数")
    void awardRuleMapping() {
        AwardRuleBO bo = new AwardRuleBO();
        bo.setBusinessCode("tothefor");
        bo.setPoolCode("A00000001");
        bo.setRuleCode("R00000001");
        bo.setGoodsCode("points_10");
        bo.setProbability(new BigDecimal("33.33"));
        bo.setStock(500);
        bo.setLimitScope("USER");
        bo.setLimitPeriod("DAY");
        bo.setLimitCount(2);
        bo.setGuaranteeScope("ALL");
        bo.setGuaranteeCount(5);
        bo.setStatus(1);

        AwardRule entity = MapstructUtils.convert(bo, AwardRule.class);
        assertEquals("R00000001", entity.getRuleCode());
        assertEquals("points_10", entity.getGoodsCode());
        assertEquals(new BigDecimal("33.33"), entity.getProbability());
        assertEquals(500, entity.getStock().intValue());
        assertEquals("USER", entity.getLimitScope());
        assertEquals("DAY", entity.getLimitPeriod());
        assertEquals(2, entity.getLimitCount().intValue());
        assertEquals("ALL", entity.getGuaranteeScope());
        assertEquals(5, entity.getGuaranteeCount().intValue());
        entity.setRemainStock(-1);

        AwardRuleVO vo = MapstructUtils.convert(entity, AwardRuleVO.class);
        assertEquals("R00000001", vo.getRuleCode());
        assertEquals("points_10", vo.getGoodsCode());
        assertEquals(new BigDecimal("33.33"), vo.getProbability());
        assertEquals(-1, vo.getRemainStock().intValue());
        assertEquals("USER", vo.getLimitScope());
        assertEquals("DAY", vo.getLimitPeriod());
        assertEquals(2, vo.getLimitCount().intValue());
        assertEquals("ALL", vo.getGuaranteeScope());
        assertEquals(5, vo.getGuaranteeCount().intValue());
    }

    @Test
    @DisplayName("AwardRecord Entity 转 VO 保留规则编码、奖池编码、奖品编码与奖品类型快照")
    void awardRecordMapping() {
        AwardRecord entity = new AwardRecord();
        entity.setId(1L);
        entity.setBusinessCode("tothefor");
        entity.setRuleCode("R00000001");
        entity.setPoolCode("A00000001");
        entity.setGoodsCode("points_10");
        entity.setUserId("user-001");
        entity.setPrizeName("10积分");
        entity.setPrizeType(GoodsTypeEnum.POINTS);
        entity.setPrizeValue(10L);
        entity.setSendStatus(1);

        AwardRecordVO vo = MapstructUtils.convert(entity, AwardRecordVO.class);
        assertEquals("R00000001", vo.getRuleCode());
        assertEquals("A00000001", vo.getPoolCode());
        assertEquals("points_10", vo.getGoodsCode());
        assertEquals(GoodsTypeEnum.POINTS, vo.getPrizeType());
        assertEquals(1, vo.getSendStatus().intValue());
    }
}
