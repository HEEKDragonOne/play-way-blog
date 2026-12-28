package com.tothefor.award.service;

import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.bo.AwardRecordQueryBO;
import com.tothefor.award.bo.AwardRuleBO;
import com.tothefor.award.constant.AwardConstants;
import com.tothefor.award.entity.AwardPool;
import com.tothefor.award.entity.AwardRecord;
import com.tothefor.award.entity.AwardRule;
import com.tothefor.award.enums.AwardSendStatusEnum;
import com.tothefor.award.mapper.AwardPoolMapper;
import com.tothefor.award.mapper.AwardRecordMapper;
import com.tothefor.award.mapper.AwardRuleMapper;
import com.tothefor.award.service.impl.AwardPoolServiceImpl;
import com.tothefor.award.service.impl.AwardRuleServiceImpl;
import com.tothefor.award.service.strategy.AwardRuleStrategy;
import com.tothefor.award.service.strategy.ProbabilityRuleStrategy;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.award.vo.AwardRuleOptionVO;
import com.tothefor.award.vo.AwardRuleVO;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.entity.PageResult;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tothefor.core.service.LockService;
import com.tothefor.core.util.MapstructUtils;
import com.tothefor.goods.api.GoodsApi;
import com.tothefor.goods.bo.GoodsRecordBO;
import com.tothefor.goods.enums.GoodsChangeTypeEnum;
import com.tothefor.goods.enums.GoodsTypeEnum;
import com.tothefor.goods.vo.GoodsVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.transaction.support.TransactionCallback;
import com.tothefor.transaction.api.TransactionApi;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 覆盖奖池创建、概率约束、按概率发奖、限制兜底与库存逻辑 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AwardRuleServiceTest {

    private static final String BIZ = "biz-award-001";
    private static final String USER = "user-001";
    private static final String POOL_CODE = "A00000001";
    private static final Long POOL_ID = 20L;
    private static final Long RULE_ID = 10L;
    private static final Long FALLBACK_RULE_ID = 11L;
    private static final String RULE_CODE = "R00000001";
    private static final String FALLBACK_RULE_CODE = "R00000002";
    private static final String GOODS_CODE = "points_10";
    private static final String COUPON_CODE = "coupon_5";
    private static final String THANKS_CODE = "thanks";

    @Mock private AwardRuleMapper awardRuleMapper;
    @Mock private AwardRecordMapper awardRecordMapper;
    @Mock private AwardPoolMapper awardPoolMapper;
    @Mock private AwardPoolService awardPoolService;
    @Mock private AwardRuleStrategy awardRuleStrategy;
    @Mock private LockService lockService;
    @Mock private TransactionApi transactionApi;
    @Mock private GoodsApi goodsApi;

    @InjectMocks private AwardRuleServiceImpl awardRuleService;
    @InjectMocks private AwardPoolServiceImpl awardPoolServiceImpl;

    @BeforeEach
    void stubThanksGoods() {
        lenient().when(goodsApi.listAllByBusinessCode(BIZ))
                .thenReturn(Arrays.asList(
                        goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS),
                        goodsVO(999L, THANKS_CODE, GoodsTypeEnum.THANKS)));
        stubTx();
    }

    private AwardPool pool(String code, Integer status) {
        AwardPool c = new AwardPool();
        c.setId(POOL_ID);
        c.setBusinessCode(BIZ);
        c.setPoolCode(code);
        c.setPoolName("测试奖池");
        c.setStatus(status);
        return c;
    }

    private AwardPoolVO poolVO(Integer status) {
        return MapstructUtils.convert(pool(POOL_CODE, status), AwardPoolVO.class);
    }

    private AwardRule rule(Long id, String goodsCode, String probability, int stock) {
        return rule(id, goodsCode, probability, stock, null, null, null);
    }

    private AwardRule rule(Long id, String goodsCode, String probability, int stock,
                           String limitScope, String limitPeriod, Integer limitCount) {
        AwardRule r = new AwardRule();
        r.setId(id);
        r.setBusinessCode(BIZ);
        r.setPoolCode(POOL_CODE);
        r.setRuleCode(THANKS_CODE.equals(goodsCode) ? FALLBACK_RULE_CODE : RULE_CODE);
        r.setGoodsCode(goodsCode);
        r.setProbability(new BigDecimal(probability));
        r.setStock(stock);
        r.setRemainStock(stock);
        r.setSendQuantity(1);
        r.setLimitScope(limitScope);
        r.setLimitPeriod(limitPeriod);
        r.setLimitCount(limitCount);
        r.setStatus(1);
        return r;
    }

    private AwardRule rule(Long id, String goodsCode, String probability, int stock, Integer sendQuantity) {
        AwardRule r = rule(id, goodsCode, probability, stock);
        r.setSendQuantity(sendQuantity);
        return r;
    }

    private AwardRule rule(Long id, String goodsCode, String probability, int stock,
                           String guaranteeScope, Integer guaranteeCount) {
        AwardRule r = rule(id, goodsCode, probability, stock);
        r.setGuaranteeScope(guaranteeScope);
        r.setGuaranteeCount(guaranteeCount);
        return r;
    }

    private AwardRuleVO ruleVO(AwardRule r) {
        return MapstructUtils.convert(r, AwardRuleVO.class);
    }

    private GoodsVO goodsVO(Long id, String code, GoodsTypeEnum type) {
        GoodsVO g = new GoodsVO();
        g.setId(id);
        g.setBusinessCode(BIZ);
        g.setGoodsCode(code);
        g.setGoodsName(type == GoodsTypeEnum.THANKS ? "谢谢参与" : (COUPON_CODE.equals(code) ? "5元优惠券" : "10积分"));
        g.setGoodsType(type);
        g.setGoodsValue(1L);
        g.setStatus(1);
        return g;
    }

    private AwardRecordVO sendAward() {
        return awardRuleService.sendByPool(BIZ, POOL_CODE, USER, null);
    }

    private AwardRuleBO ruleBO(String probability) {
        AwardRuleBO bo = new AwardRuleBO();
        bo.setBusinessCode(BIZ);
        bo.setPoolCode(POOL_CODE);
        bo.setGoodsCode(GOODS_CODE);
        bo.setProbability(new BigDecimal(probability));
        bo.setStock(100);
        return bo;
    }

    private void lockAcquired() {
        lenient().when(lockService.tryLock(anyString(), eq(3L), eq(30L), any(TimeUnit.class)))
                .thenReturn(true);
    }

    private void stubTx() {
        lenient().when(transactionApi.execute(any(TransactionCallback.class))).thenAnswer(invocation -> {
            TransactionCallback<?> cb = invocation.getArgument(0);
            return cb.doInTransaction(null);
        });
    }

    private List<AwardRule> defaultRules() {
        return Arrays.asList(
                rule(RULE_ID, GOODS_CODE, "50.00", 100),
                rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", 100));
    }

    /** 奖池创建与默认谢谢参与规则 */
    @Nested
    @DisplayName("奖池创建")
    class PoolCreateTests {

        @Test
        @DisplayName("创建奖池自动生成编码并插入谢谢参与规则")
        void createPoolInsertsFallback() {
            when(awardPoolMapper.selectByCode(eq(BIZ), anyString())).thenReturn(null);
            when(awardPoolMapper.insert(any(AwardPool.class))).thenReturn(1);

            AwardPoolVO created = awardPoolServiceImpl.createPool(poolBO());

            assertNotNull(created);
            assertTrue(created.getPoolCode().startsWith("A"));
            assertEquals(1, created.getStatus().intValue());
            ArgumentCaptor<AwardRule> captor = ArgumentCaptor.forClass(AwardRule.class);
            verify(awardRuleMapper).insert(captor.capture());
            AwardRule fallback = captor.getValue();
            assertEquals(created.getPoolCode(), fallback.getPoolCode());
            assertNotNull(fallback.getRuleCode());
            assertTrue(fallback.getRuleCode().startsWith("R"));
            assertEquals(com.tothefor.award.constant.AwardConstants.SYSTEM_THANKS_GOODS_CODE,
                    fallback.getGoodsCode());
            assertEquals(0, BigDecimal.ZERO.compareTo(fallback.getProbability()));
            assertEquals(-1, fallback.getRemainStock().intValue());
        }

        @Test
        @DisplayName("删除奖池时级联清理该奖池下全部规则")
        void deletePoolCascadesRules() {
            when(awardPoolMapper.selectById(POOL_ID)).thenReturn(pool(POOL_CODE, 1));
            when(awardPoolMapper.deleteById(POOL_ID)).thenReturn(1);

            assertTrue(awardPoolServiceImpl.deletePool(POOL_ID));

            verify(awardRuleMapper).deleteByPoolCode(BIZ, POOL_CODE);
            verify(awardPoolMapper).deleteById(POOL_ID);
        }

        @Test
        @DisplayName("无需配置谢谢参与道具，创建奖池自动写入系统内置兜底规则")
        void createPoolWithoutThanksGoods() {
            when(awardPoolMapper.selectByCode(eq(BIZ), anyString())).thenReturn(null);
            when(awardPoolMapper.insert(any(AwardPool.class))).thenReturn(1);
            when(goodsApi.listAllByBusinessCode(BIZ)).thenReturn(Collections.emptyList());

            AwardPoolVO created = awardPoolServiceImpl.createPool(poolBO());

            assertNotNull(created);
            verify(goodsApi, never()).createGoods(any());
            ArgumentCaptor<AwardRule> captor = ArgumentCaptor.forClass(AwardRule.class);
            verify(awardRuleMapper).insert(captor.capture());
            assertEquals(com.tothefor.award.constant.AwardConstants.SYSTEM_THANKS_GOODS_CODE,
                    captor.getValue().getGoodsCode());
            assertEquals(1, captor.getValue().getStatus().intValue());
        }

        @Test
        @DisplayName("奖池编码重复时拒绝创建")
        void createPoolDuplicate() {
            when(awardPoolMapper.selectByCode(BIZ, POOL_CODE)).thenReturn(pool(POOL_CODE, 1));
            AwardPoolBO bo = poolBO();
            bo.setPoolCode(POOL_CODE);
            assertThrows(BizRuntimeException.class, () -> awardPoolServiceImpl.createPool(bo));
        }

        private AwardPoolBO poolBO() {
            AwardPoolBO bo = new AwardPoolBO();
            bo.setBusinessCode(BIZ);
            bo.setPoolName("抽奖奖池");
            return bo;
        }
    }

    /** 概率配置与约束 */
    @Nested
    @DisplayName("概率规则配置")
    class RuleConfigTests {

        @Test
        @DisplayName("添加规则后概率总和不超过100% → 成功")
        void addRuleOk() {
            lockAcquired();
            stubTx();
            AwardRule existing = rule(RULE_ID, GOODS_CODE, "50.00", 100);
            AwardRule fallback = rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1);
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            when(goodsApi.getByCode(BIZ, COUPON_CODE))
                    .thenReturn(goodsVO(200L, COUPON_CODE, GoodsTypeEnum.COUPON));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE))
                    .thenReturn(Arrays.asList(existing, fallback));
            AwardRuleBO bo = ruleBO("40.00");
            bo.setGoodsCode(COUPON_CODE);

            AwardRuleVO created = awardRuleService.addRule(bo);

            assertEquals(COUPON_CODE, created.getGoodsCode());
            assertTrue(created.getRuleCode().startsWith("R"));
            assertEquals(new BigDecimal("40.00"), created.getProbability());
        }

        @Test
        @DisplayName("添加规则 sendQuantity 默认 1，可自定义正整数，非正数拒绝")
        void addRuleSendQuantity() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            when(goodsApi.getByCode(BIZ, GOODS_CODE)).thenReturn(goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE))
                    .thenReturn(Collections.singletonList(rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1)));

            AwardRuleBO bo = ruleBO("10.00");
            assertEquals(1, awardRuleService.addRule(bo).getSendQuantity().intValue());

            bo.setSendQuantity(5);
            assertEquals(5, awardRuleService.addRule(bo).getSendQuantity().intValue());

            bo.setSendQuantity(0);
            assertThrows(BizRuntimeException.class, () -> awardRuleService.addRule(bo));
        }

        @Test
        @DisplayName("updateRule - 修改每次发放份数，未传保持原值，非正数拒绝")
        void updateRuleSendQuantity() {
            lockAcquired();
            stubTx();
            AwardRule exist = rule(RULE_ID, GOODS_CODE, "50.00", 100, 2);
            AwardRule fallback = rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1);
            when(awardRuleMapper.selectById(RULE_ID)).thenReturn(exist);
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE))
                    .thenReturn(Arrays.asList(exist, fallback));
            doAnswer(invocation -> {
                exist.setSendQuantity(invocation.getArgument(11));
                return 1;
            }).when(awardRuleMapper).updateRule(anyString(), anyString(), anyString(),
                    any(), any(), any(), any(), any(), any(), any(), any(), anyInt(), anyInt(), anyInt(), any());

            AwardRuleBO bo = new AwardRuleBO();
            bo.setId(RULE_ID);
            bo.setSendQuantity(4);
            assertEquals(4, awardRuleService.updateRule(bo).getSendQuantity().intValue());

            bo.setSendQuantity(null);
            assertEquals(4, awardRuleService.updateRule(bo).getSendQuantity().intValue());

            bo.setSendQuantity(0);
            assertThrows(BizRuntimeException.class, () -> awardRuleService.updateRule(bo));
        }

        @Test
        @DisplayName("添加规则导致概率总和超过100% → 拒绝")
        void addRuleExceedProbability() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            when(goodsApi.getByCode(BIZ, GOODS_CODE)).thenReturn(goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(defaultRules());

            assertThrows(BizRuntimeException.class, () -> awardRuleService.addRule(ruleBO("60.00")));
            verify(awardRuleMapper, never()).insert(any(AwardRule.class));
        }

        @Test
        @DisplayName("添加 THANKS 类型道具 → 拒绝（由系统默认规则自动维护）")
        void addRuleRejectThanks() {
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            when(goodsApi.getByCode(BIZ, THANKS_CODE))
                    .thenReturn(goodsVO(999L, THANKS_CODE, GoodsTypeEnum.THANKS));
            AwardRuleBO bo = ruleBO("10.00");
            bo.setGoodsCode(THANKS_CODE);
            assertThrows(BizRuntimeException.class, () -> awardRuleService.addRule(bo));
        }

        @Test
        @DisplayName("查询奖池规则时谢谢参与概率动态等于100减用户概率之和")
        void getRulesWithDynamicFallbackProbability() {
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "50.00", 100),
                    rule(12L, COUPON_CODE, "15.00", 100),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1)));

            List<AwardRuleVO> rules = awardRuleService.getRulesByPoolCode(BIZ, POOL_CODE);

            assertEquals(3, rules.size());
            assertEquals(0, new BigDecimal("35.00").compareTo(rules.get(2).getProbability()));
            assertEquals(Boolean.TRUE, rules.get(2).getFallback());
            assertEquals("THANKS", rules.get(2).getGoodsType());
            assertEquals(1, rules.get(2).getStatus());
            BigDecimal total = rules.stream().map(AwardRuleVO::getProbability)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            assertEquals(0, new BigDecimal("100.00").compareTo(total));
        }

        @Test
        @DisplayName("道具表尚未初始化时，示例 thanks 规则仍标记为兜底并展示动态概率")
        void fallbackIdentifiedWithoutGoodsData() {
            when(goodsApi.listAllByBusinessCode(BIZ)).thenReturn(Collections.emptyList());
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "50.00", 100),
                    rule(12L, COUPON_CODE, "15.00", 100),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1)));

            List<AwardRuleVO> rules = awardRuleService.getRulesByPoolCode(BIZ, POOL_CODE);

            assertEquals(3, rules.size());
            AwardRuleVO fallback = rules.get(2);
            assertEquals(Boolean.TRUE, fallback.getFallback());
            assertEquals("THANKS", fallback.getGoodsType());
            assertEquals(1, fallback.getStatus());
            assertEquals(0, new BigDecimal("35.00").compareTo(fallback.getProbability()));
        }

        @Test
        @DisplayName("100%概率配置时谢谢参与概率为0，但候选仍包含谢谢参与")
        void fullProbabilityStillHasFallback() {
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "100.00", 100),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1)));

            List<AwardRuleVO> rules = awardRuleService.getRulesByPoolCode(BIZ, POOL_CODE);
            assertEquals(0, BigDecimal.ZERO.compareTo(rules.get(1).getProbability()));
            assertEquals(2, rules.size());
        }

        @Test
        @DisplayName("不允许修改或删除系统默认谢谢参与规则")
        void rejectFallbackModifyAndDelete() {
            AwardRule fallback = rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1);
            when(awardRuleMapper.selectById(FALLBACK_RULE_ID)).thenReturn(fallback);
            AwardRuleBO bo = new AwardRuleBO();
            bo.setId(FALLBACK_RULE_ID);
            bo.setProbability(new BigDecimal("10.00"));
            assertThrows(BizRuntimeException.class, () -> awardRuleService.updateRule(bo));
            assertThrows(BizRuntimeException.class, () -> awardRuleService.deleteRule(FALLBACK_RULE_ID));
        }

        @Test
        @DisplayName("规则增删改走同一奖池修改排异，排异失败时拒绝写入")
        void ruleChangesSharePoolEditExclusion() {
            String expectedLockKey = "pw:lock:awardrule:" + BIZ + ":" + POOL_CODE;
            AwardRuleBO bo = ruleBO("40.00");
            bo.setGoodsCode(COUPON_CODE);
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            when(goodsApi.getByCode(BIZ, COUPON_CODE))
                    .thenReturn(goodsVO(200L, COUPON_CODE, GoodsTypeEnum.COUPON));
            when(awardRuleMapper.selectById(RULE_ID)).thenReturn(rule(RULE_ID, GOODS_CODE, "50.00", 100));

            assertEquals(com.tothefor.core.BizErrors.E23000006.errorCode(),
                    assertThrows(BizRuntimeException.class, () -> awardRuleService.addRule(bo)).getCode());
            assertEquals(com.tothefor.core.BizErrors.E23000006.errorCode(),
                    assertThrows(BizRuntimeException.class, () -> awardRuleService.deleteRule(RULE_ID)).getCode());
            verify(awardRuleMapper, never()).insert(any(AwardRule.class));
            verify(awardRuleMapper, never()).deleteByCode(anyString(), anyString(), anyString());

            lockAcquired();
            when(awardRuleMapper.deleteByCode(BIZ, POOL_CODE, RULE_CODE)).thenReturn(1);
            assertTrue(awardRuleService.deleteRule(RULE_ID));
            verify(lockService, times(3)).tryLock(eq(expectedLockKey), eq(3L), eq(30L), any(TimeUnit.class));
            verify(lockService).unlock(expectedLockKey);
        }
    }

    /** 发奖与兜底 */
    @Nested
    @DisplayName("按奖池概率发奖")
    class SendTests {

        @Test
        @DisplayName("按概率抽中用户规则 → 正常发奖并记录奖品快照")
        void sendNormal() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(defaultRules());
            when(awardRuleStrategy.select(anyList())).thenReturn(ruleVO(defaultRules().get(0)));
            when(goodsApi.getByCode(BIZ, GOODS_CODE)).thenReturn(goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, RULE_CODE, 1)).thenReturn(1);
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO record = sendAward();

            assertNotNull(record);
            assertEquals(RULE_CODE, record.getRuleCode());
            assertEquals(POOL_CODE, record.getPoolCode());
            assertEquals(GOODS_CODE, record.getGoodsCode());
            assertEquals("10积分", record.getPrizeName());
            assertEquals(GoodsTypeEnum.POINTS, record.getPrizeType());
            assertEquals(1, record.getSendStatus().intValue());
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<AwardRuleVO>> captor = ArgumentCaptor.forClass(List.class);
            verify(awardRuleStrategy).select(captor.capture());
            assertEquals(2, captor.getValue().size());
            assertEquals(0, new BigDecimal("50.00").compareTo(captor.getValue().get(1).getProbability()));
            assertEquals(0, new BigDecimal("100.00").compareTo(
                    captor.getValue().get(0).getProbability().add(captor.getValue().get(1).getProbability())));
            ArgumentCaptor<GoodsRecordBO> goodsCaptor = ArgumentCaptor.forClass(GoodsRecordBO.class);
            verify(goodsApi).createRecord(goodsCaptor.capture());
            assertEquals(BIZ, goodsCaptor.getValue().getBusinessCode());
            assertEquals(GOODS_CODE, goodsCaptor.getValue().getGoodsCode());
            assertEquals(USER, goodsCaptor.getValue().getUserId());
            assertEquals(GoodsChangeTypeEnum.ACQUIRE, goodsCaptor.getValue().getChangeType());
            assertEquals(1, goodsCaptor.getValue().getQuantity());
            assertEquals(AwardConstants.SOURCE_CODE_AWARD, goodsCaptor.getValue().getSource());
        }

        @Test
        @DisplayName("发奖记录写入来源编码，未传默认 AWARD，超长拒绝")
        void sendRecordsSourceCode() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(defaultRules());
            when(awardRuleStrategy.select(anyList())).thenReturn(ruleVO(defaultRules().get(0)));
            when(goodsApi.getByCode(BIZ, GOODS_CODE)).thenReturn(goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, RULE_CODE, 1)).thenReturn(1);
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO withSource = awardRuleService.sendByPool(BIZ, POOL_CODE, USER, " L00000001 ");
            ArgumentCaptor<AwardRecord> captor = ArgumentCaptor.forClass(AwardRecord.class);
            verify(awardRecordMapper).insert(captor.capture());
            assertEquals("L00000001", captor.getValue().getSourceCode());
            assertEquals("L00000001", withSource.getSourceCode());

            clearInvocations(awardRecordMapper);
            assertEquals(AwardConstants.SOURCE_CODE_AWARD, sendAward().getSourceCode());
            ArgumentCaptor<AwardRecord> defaultCaptor = ArgumentCaptor.forClass(AwardRecord.class);
            verify(awardRecordMapper).insert(defaultCaptor.capture());
            assertEquals(AwardConstants.SOURCE_CODE_AWARD, defaultCaptor.getValue().getSourceCode());

            assertThrows(BizRuntimeException.class, () -> awardRuleService.sendByPool(BIZ, POOL_CODE, USER,
                    "X".repeat(AwardConstants.SOURCE_CODE_MAX_LENGTH + 1)));
            verify(awardRecordMapper, times(1)).insert(any(AwardRecord.class));
        }

        @Test
        @DisplayName("用户规则概率总和100% → 谢谢参与概率0%，100%奖品必中")
        void sendFullProbabilityNeverFallsBack() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            List<AwardRule> rules = Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "100.00", 100),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(rules);
            when(awardRuleStrategy.select(anyList())).thenAnswer(invocation -> {
                List<AwardRuleVO> candidates = invocation.getArgument(0);
                return new ProbabilityRuleStrategy().select(candidates);
            });
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, RULE_CODE, 1)).thenReturn(1);
            when(goodsApi.getByCode(BIZ, GOODS_CODE)).thenReturn(goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO record = sendAward();

            assertEquals(RULE_CODE, record.getRuleCode());
            assertEquals(POOL_CODE, record.getPoolCode());
            assertEquals(GOODS_CODE, record.getGoodsCode());
            verify(awardRuleMapper, never()).decreaseStock(anyString(), anyString(), eq(FALLBACK_RULE_CODE), anyInt());
        }

        @Test
        @DisplayName("按规则 send_quantity 发放份数扣减库存并记录，道具 goods_value 仅作为单份价值不影响发放份数")
        void sendUsesRuleSendQuantityAsQuantity() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            List<AwardRule> rules = Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "100.00", 100, 3),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(rules);
            when(awardRuleStrategy.select(anyList())).thenAnswer(invocation -> {
                List<AwardRuleVO> candidates = invocation.getArgument(0);
                return new ProbabilityRuleStrategy().select(candidates);
            });
            GoodsVO goods = goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS);
            goods.setGoodsValue(99L);
            when(goodsApi.getByCode(BIZ, GOODS_CODE)).thenReturn(goods);
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, RULE_CODE, 3)).thenReturn(1);
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO record = sendAward();

            assertEquals(3L, record.getPrizeValue());
            verify(awardRuleMapper).decreaseStock(BIZ, POOL_CODE, RULE_CODE, 3);
        }

        @Test
        @DisplayName("规则发放份数超过剩余库存时转谢谢参与兜底")
        void sendQuantityExceedsStockFallsBackToThanks() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            List<AwardRule> rules = Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "100.00", 2, 3),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(rules);
            when(awardRuleStrategy.select(anyList())).thenAnswer(invocation -> {
                List<AwardRuleVO> candidates = invocation.getArgument(0);
                return new ProbabilityRuleStrategy().select(candidates);
            });
            when(goodsApi.getByCode(BIZ, GOODS_CODE))
                    .thenReturn(goodsVO(1L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, FALLBACK_RULE_CODE, 1)).thenReturn(1);
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO record = sendAward();

            assertEquals(FALLBACK_RULE_CODE, record.getRuleCode());
            assertEquals(1L, record.getPrizeValue());
            verify(awardRuleMapper, never()).decreaseStock(eq(BIZ), eq(POOL_CODE), eq(RULE_CODE), anyInt());
        }

        @Test
        @DisplayName("用户规则概率100%但奖品无库存 → 概率全部转给谢谢参与并兜底发放")
        void sendFullProbabilityOutOfStockFallsBackToThanks() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            List<AwardRule> rules = Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "100.00", 0),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(rules);
            when(awardRuleStrategy.select(anyList())).thenAnswer(invocation -> {
                List<AwardRuleVO> candidates = invocation.getArgument(0);
                return new ProbabilityRuleStrategy().select(candidates);
            });
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, FALLBACK_RULE_CODE, 1)).thenReturn(1);
            when(goodsApi.getByCode(BIZ, GOODS_CODE))
                    .thenReturn(goodsVO(1L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(goodsApi.getByCode(BIZ, THANKS_CODE))
                    .thenReturn(goodsVO(999L, THANKS_CODE, GoodsTypeEnum.THANKS));
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO record = sendAward();

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<AwardRuleVO>> captor = ArgumentCaptor.forClass(List.class);
            verify(awardRuleStrategy).select(captor.capture());
            assertEquals(1, captor.getValue().size());
            assertEquals(FALLBACK_RULE_ID, captor.getValue().get(0).getId());
            assertEquals(0, new BigDecimal("100.00").compareTo(captor.getValue().get(0).getProbability()));
            assertEquals(FALLBACK_RULE_CODE, record.getRuleCode());
            assertEquals(POOL_CODE, record.getPoolCode());
            assertEquals(THANKS_CODE, record.getGoodsCode());
            verify(awardRuleMapper, never()).decreaseStock(anyString(), anyString(), eq(RULE_CODE), anyInt());
        }

        @Test
        @DisplayName("系统内置谢谢参与兜底发放不依赖道具表")
        void sendSystemFallbackWithoutGoodsConfig() {
            lockAcquired();
            stubTx();
            when(goodsApi.listAllByBusinessCode(BIZ)).thenReturn(Collections.emptyList());
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            List<AwardRule> rules = Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "100.00", 0),
                    rule(FALLBACK_RULE_ID,
                            com.tothefor.award.constant.AwardConstants.SYSTEM_THANKS_GOODS_CODE, "0.00", -1));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(rules);
            when(awardRuleStrategy.select(anyList())).thenAnswer(invocation ->
                    new ProbabilityRuleStrategy().select(invocation.getArgument(0)));
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, FALLBACK_RULE_CODE, 1)).thenReturn(1);
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO record = sendAward();

            assertEquals(com.tothefor.award.constant.AwardConstants.SYSTEM_THANKS_GOODS_CODE,
                    record.getGoodsCode());
            assertEquals("谢谢参与", record.getPrizeName());
            assertEquals(GoodsTypeEnum.THANKS, record.getPrizeType());
            assertEquals(1L, record.getPrizeValue());
            verify(goodsApi, never()).getByCode(eq(BIZ),
                    eq(com.tothefor.award.constant.AwardConstants.SYSTEM_THANKS_GOODS_CODE));
        }

        @Test
        @DisplayName("抽中用户规则已触达自身限领 → 由谢谢参与兜底发放")
        void sendFallbackOnLimitReached() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            List<AwardRule> rules = Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "50.00", 100, "USER", "DAY", 1),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", 100));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(rules);
            when(awardRuleStrategy.select(anyList())).thenReturn(ruleVO(rules.get(0)));
            when(awardRecordMapper.countForLimit(eq(BIZ), eq(POOL_CODE), eq(RULE_CODE), eq(GOODS_CODE), eq(USER),
                    eq("USER"), any(), any())).thenReturn(1L);
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, FALLBACK_RULE_CODE, 1)).thenReturn(1);
            when(goodsApi.getByCode(BIZ, GOODS_CODE))
                    .thenReturn(goodsVO(1L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(goodsApi.getByCode(BIZ, THANKS_CODE))
                    .thenReturn(goodsVO(999L, THANKS_CODE, GoodsTypeEnum.THANKS));
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO record = sendAward();

            assertEquals(FALLBACK_RULE_CODE, record.getRuleCode());
            assertEquals(THANKS_CODE, record.getGoodsCode());
            verify(awardRuleMapper).decreaseStock(BIZ, POOL_CODE, FALLBACK_RULE_CODE, 1);
            verify(awardRuleMapper, never()).decreaseStock(anyString(), anyString(), eq(RULE_CODE), anyInt());
        }

        @Test
        @DisplayName("抽中用户规则但库存不足 → 由谢谢参与兜底发放")
        void sendFallbackOnStockShortage() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            List<AwardRule> rules = defaultRules();
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(rules);
            when(awardRuleStrategy.select(anyList())).thenReturn(ruleVO(rules.get(0)));
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, RULE_CODE, 1)).thenReturn(0);
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, FALLBACK_RULE_CODE, 1)).thenReturn(1);
            when(goodsApi.getByCode(BIZ, GOODS_CODE))
                    .thenReturn(goodsVO(1L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(goodsApi.getByCode(BIZ, THANKS_CODE))
                    .thenReturn(goodsVO(999L, THANKS_CODE, GoodsTypeEnum.THANKS));
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO record = sendAward();
            assertEquals(FALLBACK_RULE_CODE, record.getRuleCode());
        }

        @Test
        @DisplayName("谢谢参与规则库存不足 → 抛异常")
        void sendFallbackStockShortage() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            List<AwardRule> rules = Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "100.00", 100),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", 0));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(rules);
            when(awardRuleStrategy.select(anyList())).thenReturn(ruleVO(rules.get(1)));
            when(goodsApi.getByCode(BIZ, THANKS_CODE))
                    .thenReturn(goodsVO(999L, THANKS_CODE, GoodsTypeEnum.THANKS));

            assertThrows(BizRuntimeException.class, () -> sendAward());
        }

        @Test
        @DisplayName("奖池已禁用或已过期 → 拒绝发奖")
        void sendPoolDisabledOrExpired() {
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(0));
            assertThrows(BizRuntimeException.class, () -> sendAward());

            AwardPoolVO expired = poolVO(1);
            expired.setEndTime(LocalDateTime.now().minusDays(1));
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(expired);
            assertThrows(BizRuntimeException.class, () -> sendAward());
            verify(awardRuleMapper, never()).selectByPoolCode(anyString(), anyString());
        }
    }

    /** 保底抽奖次数 */
    @Nested
    @DisplayName("保底抽奖次数")
    class GuaranteeTests {

        @Test
        @DisplayName("ALL 保底未达次数 → 规则不进入候选，概率全部归谢谢参与兜底")
        void guaranteeAllNotReached() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            List<AwardRule> rules = Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "100.00", 100, "ALL", 5),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(rules);
            when(awardRecordMapper.countDraws(BIZ, POOL_CODE, null, "ALL")).thenReturn(4L);
            when(awardRuleStrategy.select(anyList())).thenAnswer(invocation -> {
                List<AwardRuleVO> candidates = invocation.getArgument(0);
                return new ProbabilityRuleStrategy().select(candidates);
            });
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, FALLBACK_RULE_CODE, 1)).thenReturn(1);
            when(goodsApi.getByCode(BIZ, GOODS_CODE))
                    .thenReturn(goodsVO(1L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(goodsApi.getByCode(BIZ, THANKS_CODE))
                    .thenReturn(goodsVO(999L, THANKS_CODE, GoodsTypeEnum.THANKS));
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO record = sendAward();

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<AwardRuleVO>> captor = ArgumentCaptor.forClass(List.class);
            verify(awardRuleStrategy).select(captor.capture());
            assertEquals(1, captor.getValue().size());
            assertEquals(FALLBACK_RULE_ID, captor.getValue().get(0).getId());
            assertEquals(0, new BigDecimal("100.00").compareTo(captor.getValue().get(0).getProbability()));
            assertEquals(THANKS_CODE, record.getGoodsCode());
            verify(awardRuleMapper, never()).decreaseStock(anyString(), anyString(), eq(RULE_CODE), anyInt());
        }

        @Test
        @DisplayName("ALL 保底达到次数 → 规则按概率参与抽取并正常发奖")
        void guaranteeAllReached() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            List<AwardRule> rules = Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "100.00", 100, "ALL", 5),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(rules);
            when(awardRecordMapper.countDraws(BIZ, POOL_CODE, null, "ALL")).thenReturn(5L);
            when(awardRuleStrategy.select(anyList())).thenAnswer(invocation -> {
                List<AwardRuleVO> candidates = invocation.getArgument(0);
                return new ProbabilityRuleStrategy().select(candidates);
            });
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, RULE_CODE, 1)).thenReturn(1);
            when(goodsApi.getByCode(BIZ, GOODS_CODE)).thenReturn(goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO record = sendAward();

            assertEquals(GOODS_CODE, record.getGoodsCode());
            assertEquals(RULE_CODE, record.getRuleCode());
            verify(awardRecordMapper).countDraws(BIZ, POOL_CODE, null, "ALL");
        }

        @Test
        @DisplayName("USER 保底按用户隔离统计：已达用户正常出奖，未达用户兜底谢谢参与")
        void guaranteeUserScoped() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            List<AwardRule> rules = Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "100.00", 100, "user", 3),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(rules);
            when(awardRecordMapper.countDraws(eq(BIZ), eq(POOL_CODE), eq(USER), eq("USER"))).thenReturn(3L);
            when(awardRecordMapper.countDraws(eq(BIZ), eq(POOL_CODE), eq("user-002"), eq("USER"))).thenReturn(2L);
            when(awardRuleStrategy.select(anyList())).thenAnswer(invocation -> {
                List<AwardRuleVO> candidates = invocation.getArgument(0);
                return new ProbabilityRuleStrategy().select(candidates);
            });
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, RULE_CODE, 1)).thenReturn(1);
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, FALLBACK_RULE_CODE, 1)).thenReturn(1);
            when(goodsApi.getByCode(BIZ, GOODS_CODE)).thenReturn(goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(goodsApi.getByCode(BIZ, THANKS_CODE))
                    .thenReturn(goodsVO(999L, THANKS_CODE, GoodsTypeEnum.THANKS));
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO reached = sendAward();
            assertEquals(GOODS_CODE, reached.getGoodsCode());

            AwardRecordVO notReached = awardRuleService.sendByPool(BIZ, POOL_CODE, "user-002", null);
            assertEquals(THANKS_CODE, notReached.getGoodsCode());
        }

        @Test
        @DisplayName("addRule - 保底配置写入并规范化范围，半配置/非法范围/非正数拒绝")
        void addRuleGuarantee() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            when(goodsApi.getByCode(BIZ, GOODS_CODE)).thenReturn(goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE))
                    .thenReturn(Collections.singletonList(rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1)));

            AwardRuleBO bo = ruleBO("30.00");
            bo.setGuaranteeScope("all");
            bo.setGuaranteeCount(5);
            AwardRuleVO created = awardRuleService.addRule(bo);
            assertEquals("ALL", created.getGuaranteeScope());
            assertEquals(5, created.getGuaranteeCount().intValue());
            ArgumentCaptor<AwardRule> captor = ArgumentCaptor.forClass(AwardRule.class);
            verify(awardRuleMapper).insert(captor.capture());
            assertEquals("ALL", captor.getValue().getGuaranteeScope());

            AwardRuleBO half = ruleBO("10.00");
            half.setGuaranteeCount(3);
            assertThrows(BizRuntimeException.class, () -> awardRuleService.addRule(half));

            AwardRuleBO badScope = ruleBO("10.00");
            badScope.setGuaranteeScope("RULE");
            badScope.setGuaranteeCount(3);
            assertThrows(BizRuntimeException.class, () -> awardRuleService.addRule(badScope));

            AwardRuleBO badCount = ruleBO("10.00");
            badCount.setGuaranteeScope("USER");
            badCount.setGuaranteeCount(0);
            assertThrows(BizRuntimeException.class, () -> awardRuleService.addRule(badCount));
        }

        @Test
        @DisplayName("updateRule - 覆盖保底、不传保持原配置与 clearGuarantee 清空")
        void updateRuleGuarantee() {
            lockAcquired();
            stubTx();
            AwardRule existing = rule(RULE_ID, GOODS_CODE, "50.00", 100, "ALL", 5);
            AwardRule fallback = rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1);
            when(awardRuleMapper.selectById(RULE_ID)).thenReturn(existing);
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE))
                    .thenReturn(Arrays.asList(existing, fallback));

            AwardRuleBO override = new AwardRuleBO();
            override.setId(RULE_ID);
            override.setGuaranteeScope("USER");
            override.setGuaranteeCount(2);
            awardRuleService.updateRule(override);
            verify(awardRuleMapper).updateRule(eq(BIZ), eq(POOL_CODE), eq(RULE_CODE),
                    any(), any(), any(), any(), any(), any(), eq("USER"), eq(2), anyInt(), anyInt(), anyInt(), any());

            AwardRuleBO keep = new AwardRuleBO();
            keep.setId(RULE_ID);
            keep.setProbability(new BigDecimal("40.00"));
            awardRuleService.updateRule(keep);
            verify(awardRuleMapper).updateRule(eq(BIZ), eq(POOL_CODE), eq(RULE_CODE),
                    any(), any(), any(), any(), any(), any(), eq("ALL"), eq(5), anyInt(), anyInt(), anyInt(), any());

            AwardRuleBO clear = new AwardRuleBO();
            clear.setId(RULE_ID);
            clear.setClearGuarantee(true);
            awardRuleService.updateRule(clear);
            verify(awardRuleMapper).updateRule(eq(BIZ), eq(POOL_CODE), eq(RULE_CODE),
                    any(), any(), any(), any(), any(), any(), isNull(), isNull(), anyInt(), anyInt(), anyInt(), any());
        }

        @Test
        @DisplayName("randomRuleByPoolCode - USER 保底规则在无用户上下文时不进入候选")
        void randomRuleSkipsUserGuaranteeWithoutUserId() {
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "100.00", 100, "USER", 3),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1)));
            when(awardRuleStrategy.select(anyList())).thenAnswer(invocation -> {
                List<AwardRuleVO> candidates = invocation.getArgument(0);
                return new ProbabilityRuleStrategy().select(candidates);
            });

            AwardRuleVO selected = awardRuleService.randomRuleByPoolCode(BIZ, POOL_CODE);

            assertEquals(FALLBACK_RULE_ID, selected.getId());
            verify(awardRecordMapper, never()).countDraws(anyString(), anyString(), any(), anyString());
        }

        @Test
        @DisplayName("试抽 - 兜底规则编码与当前 THANKS 道具编码不同时按道具类型识别")
        void randomRuleRecognizesFallbackByGoodsType() {
            when(goodsApi.listAllByBusinessCode(BIZ)).thenReturn(Arrays.asList(
                    goodsVO(999L, "G_THANKS_NEW", GoodsTypeEnum.THANKS),
                    goodsVO(998L, THANKS_CODE, GoodsTypeEnum.THANKS),
                    goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS)));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(Arrays.asList(
                    rule(RULE_ID, GOODS_CODE, "50.00", -1),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1)));
            when(awardRuleStrategy.select(anyList())).thenAnswer(invocation -> {
                List<AwardRuleVO> candidates = invocation.getArgument(0);
                assertEquals(2, candidates.size());
                assertEquals(FALLBACK_RULE_ID, candidates.get(1).getId());
                assertEquals(new BigDecimal("50.00"), candidates.get(1).getProbability());
                return candidates.get(0);
            });

            AwardRuleVO selected = awardRuleService.randomRuleByPoolCode(BIZ, POOL_CODE);

            assertEquals(RULE_ID, selected.getId());
            verify(awardRuleMapper, never()).insert(any(AwardRule.class));
        }

        @Test
        @DisplayName("试抽 - 奖池缺少兜底规则时自动补建谢谢参与规则")
        void randomRuleCreatesFallbackWhenMissing() {
            lockAcquired();
            stubTx();
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE))
                    .thenReturn(Collections.emptyList())
                    .thenReturn(Collections.emptyList())
                    .thenReturn(Arrays.asList(
                            rule(RULE_ID, GOODS_CODE, "50.00", -1),
                            rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1)));
            when(awardRuleStrategy.select(anyList())).thenAnswer(invocation -> {
                List<AwardRuleVO> candidates = invocation.getArgument(0);
                assertEquals(2, candidates.size());
                assertEquals(FALLBACK_RULE_ID, candidates.get(1).getId());
                return candidates.get(1);
            });

            AwardRuleVO selected = awardRuleService.randomRuleByPoolCode(BIZ, POOL_CODE);

            assertEquals(FALLBACK_RULE_ID, selected.getId());
            ArgumentCaptor<AwardRule> captor = ArgumentCaptor.forClass(AwardRule.class);
            verify(awardRuleMapper).insert(captor.capture());
            assertEquals(com.tothefor.award.constant.AwardConstants.SYSTEM_THANKS_GOODS_CODE,
                    captor.getValue().getGoodsCode());
            assertEquals(1, captor.getValue().getStatus().intValue());
        }
    }

    /** 限制与库存 */
    @Nested
    @DisplayName("限制与库存")
    class LimitStockTests {

        @Test
        @DisplayName("addRule - 数量限制直接写入规则并规范化编码")
        void addRuleWithLimit() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            when(goodsApi.getByCode(BIZ, GOODS_CODE)).thenReturn(goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE))
                    .thenReturn(Collections.singletonList(rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1)));
            AwardRuleBO bo = ruleBO("30.00");
            bo.setLimitScope("user");
            bo.setLimitPeriod("day");
            bo.setLimitCount(1);

            AwardRuleVO created = awardRuleService.addRule(bo);

            assertEquals("USER", created.getLimitScope());
            assertEquals("DAY", created.getLimitPeriod());
            assertEquals(1, created.getLimitCount().intValue());
            ArgumentCaptor<AwardRule> captor = ArgumentCaptor.forClass(AwardRule.class);
            verify(awardRuleMapper).insert(captor.capture());
            assertEquals(GOODS_CODE, captor.getValue().getGoodsCode());
            assertEquals("USER", captor.getValue().getLimitScope());
            assertEquals("DAY", captor.getValue().getLimitPeriod());
            assertEquals(1, captor.getValue().getLimitCount().intValue());
        }

        @Test
        @DisplayName("addRule - 限制半配置、非法维度或数量非正数 → 拒绝")
        void addRuleInvalidLimit() {
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            when(goodsApi.getByCode(BIZ, GOODS_CODE)).thenReturn(goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS));

            AwardRuleBO half = ruleBO("10.00");
            half.setLimitScope("USER");
            assertThrows(BizRuntimeException.class, () -> awardRuleService.addRule(half));

            AwardRuleBO badScope = ruleBO("10.00");
            badScope.setLimitScope("PRIZE");
            badScope.setLimitPeriod("DAY");
            badScope.setLimitCount(1);
            assertThrows(BizRuntimeException.class, () -> awardRuleService.addRule(badScope));

            AwardRuleBO badCount = ruleBO("10.00");
            badCount.setLimitScope("USER");
            badCount.setLimitPeriod("DAY");
            badCount.setLimitCount(0);
            assertThrows(BizRuntimeException.class, () -> awardRuleService.addRule(badCount));

            verify(awardRuleMapper, never()).insert(any(AwardRule.class));
        }

        @Test
        @DisplayName("updateRule - 覆盖限制、清空限制与不传限制保持原配置")
        void updateRuleLimit() {
            lockAcquired();
            stubTx();
            AwardRule existing = rule(RULE_ID, GOODS_CODE, "50.00", 100, "USER", "DAY", 1);
            AwardRule fallback = rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1);
            when(awardRuleMapper.selectById(RULE_ID)).thenReturn(existing);
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE))
                    .thenReturn(Arrays.asList(existing, fallback));

            AwardRuleBO override = new AwardRuleBO();
            override.setId(RULE_ID);
            override.setLimitScope("RULE");
            override.setLimitPeriod("WEEK");
            override.setLimitCount(10);
            awardRuleService.updateRule(override);
            verify(awardRuleMapper).updateRule(eq(BIZ), eq(POOL_CODE), eq(RULE_CODE),
                    any(), any(), any(), eq("RULE"), eq("WEEK"), eq(10), any(), any(), anyInt(), anyInt(), anyInt(), any());

            AwardRuleBO keep = new AwardRuleBO();
            keep.setId(RULE_ID);
            keep.setProbability(new BigDecimal("40.00"));
            awardRuleService.updateRule(keep);
            verify(awardRuleMapper).updateRule(eq(BIZ), eq(POOL_CODE), eq(RULE_CODE),
                    any(), any(), any(), eq("USER"), eq("DAY"), eq(1), any(), any(), anyInt(), anyInt(), anyInt(), any());

            AwardRuleBO clear = new AwardRuleBO();
            clear.setId(RULE_ID);
            clear.setClearLimit(true);
            awardRuleService.updateRule(clear);
            verify(awardRuleMapper).updateRule(eq(BIZ), eq(POOL_CODE), eq(RULE_CODE),
                    any(), any(), any(), isNull(), isNull(), isNull(), any(), any(), anyInt(), anyInt(), anyInt(), any());
        }

        @Test
        @DisplayName("decreaseStock - 无限库存跳过，库存不足返回 false")
        void decreaseStock() {
            AwardRule unlimited = rule(RULE_ID, GOODS_CODE, "50.00", -1);
            when(awardRuleMapper.selectById(RULE_ID)).thenReturn(unlimited);
            assertTrue(awardRuleService.decreaseStock(RULE_ID, 1));
            verify(awardRuleMapper, never()).decreaseStock(anyString(), anyString(), anyString(), anyInt());

            when(awardRuleMapper.selectById(RULE_ID)).thenReturn(rule(RULE_ID, GOODS_CODE, "50.00", 1));
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, RULE_CODE, 1)).thenReturn(0);
            assertFalse(awardRuleService.decreaseStock(RULE_ID, 1));
        }

    }

    /** 概率抽取策略 */
    @Nested
    @DisplayName("概率抽取策略")
    class StrategyTests {

        private final ProbabilityRuleStrategy strategy = new ProbabilityRuleStrategy();

        @Test
        @DisplayName("100%概率规则始终被选中，0%谢谢参与不会被选中")
        void selectFullProbability() {
            AwardRuleVO win = ruleVO(rule(RULE_ID, GOODS_CODE, "100.00", 100));
            AwardRuleVO fallback = ruleVO(rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1));
            for (int i = 0; i < 50; i++) {
                assertEquals(RULE_ID, strategy.select(Arrays.asList(win, fallback)).getId());
            }
        }

        @Test
        @DisplayName("0%概率规则不会被选中")
        void selectZeroProbability() {
            AwardRuleVO zero = ruleVO(rule(RULE_ID, GOODS_CODE, "0.00", 100));
            AwardRuleVO fallback = ruleVO(rule(FALLBACK_RULE_ID, THANKS_CODE, "100.00", -1));
            for (int i = 0; i < 50; i++) {
                assertEquals(FALLBACK_RULE_ID, strategy.select(Arrays.asList(zero, fallback)).getId());
            }
        }
    }

    /** 领取方式与发放状态流转 */
    @Nested
    @DisplayName("领取方式与状态流转")
    class ReceiveTests {

        private AwardRecord record(Long id, Integer status) {
            AwardRecord r = new AwardRecord();
            r.setId(id);
            r.setBusinessCode(BIZ);
            r.setSourceCode(AwardConstants.SOURCE_CODE_AWARD);
            r.setRuleCode(RULE_CODE);
            r.setPoolCode(POOL_CODE);
            r.setGoodsCode(GOODS_CODE);
            r.setUserId(USER);
            r.setPrizeName("10积分");
            r.setPrizeType(GoodsTypeEnum.POINTS);
            r.setPrizeValue(1L);
            r.setSendStatus(status);
            r.setCreateTime(LocalDateTime.now());
            return r;
        }

        private AwardRule needReceiveRule(int needReceive) {
            AwardRule r = rule(RULE_ID, GOODS_CODE, "100.00", 100);
            r.setNeedReceive(needReceive);
            return r;
        }

        @Test
        @DisplayName("addRule/updateRule - 领取方式写入、默认即发与非法值拒绝")
        void configureNeedReceive() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            when(goodsApi.getByCode(BIZ, COUPON_CODE))
                    .thenReturn(goodsVO(200L, COUPON_CODE, GoodsTypeEnum.COUPON));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE))
                    .thenReturn(Collections.singletonList(rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1)));
            AwardRuleBO bo = ruleBO("40.00");
            bo.setGoodsCode(COUPON_CODE);
            bo.setNeedReceive(1);
            assertEquals(1, awardRuleService.addRule(bo).getNeedReceive().intValue());

            bo.setNeedReceive(null);
            assertEquals(0, awardRuleService.addRule(bo).getNeedReceive().intValue());

            bo.setNeedReceive(2);
            assertThrows(BizRuntimeException.class, () -> awardRuleService.addRule(bo));

            AwardRule exist = needReceiveRule(0);
            when(awardRuleMapper.selectById(RULE_ID)).thenReturn(exist);
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE))
                    .thenReturn(Arrays.asList(exist, rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1)));
            doAnswer(invocation -> {
                exist.setNeedReceive(invocation.getArgument(12));
                return 1;
            }).when(awardRuleMapper).updateRule(anyString(), anyString(), anyString(),
                    any(), any(), any(), any(), any(), any(), any(), any(), anyInt(), anyInt(), anyInt(), any());
            AwardRuleBO updateBO = new AwardRuleBO();
            updateBO.setId(RULE_ID);
            updateBO.setNeedReceive(1);
            assertEquals(1, awardRuleService.updateRule(updateBO).getNeedReceive().intValue());

            updateBO.setNeedReceive(null);
            assertEquals(1, awardRuleService.updateRule(updateBO).getNeedReceive().intValue());
        }

        @Test
        @DisplayName("手动领取规则中奖 → 扣库存但仅记已中奖待发放，sendTime 为空")
        void sendPendingWhenNeedReceive() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            List<AwardRule> rules = Arrays.asList(
                    needReceiveRule(1),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(rules);
            when(awardRuleStrategy.select(anyList())).thenReturn(ruleVO(rules.get(0)));
            when(goodsApi.getByCode(BIZ, GOODS_CODE)).thenReturn(goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, RULE_CODE, 1)).thenReturn(1);
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO record = sendAward();

            assertEquals(AwardSendStatusEnum.PENDING.getValue(), record.getSendStatus().intValue());
            assertNull(record.getSendTime());
            verify(awardRuleMapper).decreaseStock(BIZ, POOL_CODE, RULE_CODE, 1);
        }

        @Test
        @DisplayName("中奖即发规则中奖 → 直接记为已发放；谢谢参与兜底始终即发")
        void sendDirectWhenAutoReceive() {
            lockAcquired();
            stubTx();
            when(awardPoolService.getByCode(BIZ, POOL_CODE)).thenReturn(poolVO(1));
            List<AwardRule> rules = Arrays.asList(
                    needReceiveRule(0),
                    rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1));
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE)).thenReturn(rules);
            when(awardRuleStrategy.select(anyList())).thenReturn(ruleVO(rules.get(0)));
            when(goodsApi.getByCode(BIZ, GOODS_CODE)).thenReturn(goodsVO(100L, GOODS_CODE, GoodsTypeEnum.POINTS));
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, RULE_CODE, 1)).thenReturn(1);
            when(awardRecordMapper.insert(any(AwardRecord.class))).thenReturn(1);

            AwardRecordVO direct = sendAward();
            assertEquals(AwardSendStatusEnum.SENT.getValue(), direct.getSendStatus().intValue());
            assertNotNull(direct.getSendTime());

            AwardRule fallback = rule(FALLBACK_RULE_ID, THANKS_CODE, "0.00", -1);
            fallback.setNeedReceive(1);
            when(awardRuleMapper.selectByPoolCode(BIZ, POOL_CODE))
                    .thenReturn(Collections.singletonList(fallback));
            when(awardRuleStrategy.select(anyList())).thenReturn(ruleVO(fallback));
            AwardRecordVO thanks = sendAward();
            assertEquals(AwardSendStatusEnum.SENT.getValue(), thanks.getSendStatus().intValue());
            assertNotNull(thanks.getSendTime());
        }

        @Test
        @DisplayName("receivePrize - 待发放置为已发放，非本人或非待发状态拒绝")
        void receivePrize() {
            lockAcquired();
            stubTx();
            AwardRecord pending = record(1L, AwardSendStatusEnum.PENDING.getValue());
            when(awardRecordMapper.selectById(1L)).thenReturn(pending);
            when(awardRecordMapper.updateSendStatus(eq(1L), eq(AwardSendStatusEnum.PENDING.getValue()),
                    eq(AwardSendStatusEnum.SENT.getValue()), any(), any())).thenReturn(1);

            assertTrue(awardRuleService.receivePrize(BIZ, USER, 1L));
            verify(goodsApi).createRecord(any(GoodsRecordBO.class));
            assertThrows(BizRuntimeException.class, () -> awardRuleService.receivePrize(BIZ, "other-user", 1L));

            pending.setSendStatus(AwardSendStatusEnum.SENT.getValue());
            assertThrows(BizRuntimeException.class, () -> awardRuleService.receivePrize(BIZ, USER, 1L));
        }

        @Test
        @DisplayName("resendPrize - 失败记录补发置已补发并重新扣库存，库存不足或状态非失败拒绝")
        void resendPrize() {
            lockAcquired();
            stubTx();
            AwardRecord failed = record(1L, AwardSendStatusEnum.FAILED.getValue());
            when(awardRecordMapper.selectById(1L)).thenReturn(failed);
            when(awardRuleMapper.selectByRuleCode(BIZ, RULE_CODE))
                    .thenReturn(rule(RULE_ID, GOODS_CODE, "50.00", 100));
            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, RULE_CODE, 1)).thenReturn(0);

            assertThrows(BizRuntimeException.class, () -> awardRuleService.resendPrize(BIZ, 1L));
            assertEquals(AwardSendStatusEnum.FAILED.getValue(), failed.getSendStatus().intValue());

            when(awardRuleMapper.decreaseStock(BIZ, POOL_CODE, RULE_CODE, 1)).thenReturn(1);
            when(awardRecordMapper.updateSendStatus(eq(1L), eq(AwardSendStatusEnum.FAILED.getValue()),
                    eq(AwardSendStatusEnum.RESENT.getValue()), any(), any())).thenReturn(1);
            assertTrue(awardRuleService.resendPrize(BIZ, 1L));
            verify(goodsApi).createRecord(any(GoodsRecordBO.class));

            failed.setSendStatus(AwardSendStatusEnum.RESENT.getValue());
            assertThrows(BizRuntimeException.class, () -> awardRuleService.resendPrize(BIZ, 1L));
        }

        @Test
        @DisplayName("有效中奖状态覆盖待发放、已发放、已补发，不含发放失败")
        void effectiveWinStatuses() {
            assertTrue(AwardSendStatusEnum.isEffectiveWin(AwardSendStatusEnum.PENDING.getValue()));
            assertTrue(AwardSendStatusEnum.isEffectiveWin(AwardSendStatusEnum.SENT.getValue()));
            assertTrue(AwardSendStatusEnum.isEffectiveWin(AwardSendStatusEnum.RESENT.getValue()));
            assertFalse(AwardSendStatusEnum.isEffectiveWin(AwardSendStatusEnum.FAILED.getValue()));
            assertFalse(AwardSendStatusEnum.isEffectiveWin(null));
        }
    }

    @Nested
    @DisplayName("奖池规则远程搜索")
    class SearchRuleOptions {

        @Test
        @DisplayName("关键字去空格并限制最大返回条数")
        void searchTrimsKeywordAndClampsLimit() {
            AwardRuleOptionVO option = new AwardRuleOptionVO();
            option.setRuleCode(RULE_CODE);
            option.setPoolName("必中抽奖");
            option.setGoodsCode(GOODS_CODE);
            option.setGoodsName("10积分");
            when(awardRuleMapper.searchOptions(BIZ, "积分", AwardConstants.RULE_OPTION_MAX_LIMIT))
                    .thenReturn(Collections.singletonList(option));

            List<AwardRuleOptionVO> result = awardRuleService.searchRuleOptions(BIZ, "  积分  ", 999);

            assertEquals(1, result.size());
            assertEquals(RULE_CODE, result.get(0).getRuleCode());
            assertEquals("10积分", result.get(0).getGoodsName());
            verify(awardRuleMapper).searchOptions(BIZ, "积分", AwardConstants.RULE_OPTION_MAX_LIMIT);
        }

        @Test
        @DisplayName("limit 小于 1 时使用默认 10 条，空业务编码拒绝")
        void searchUsesDefaultLimitAndValidatesBusinessCode() {
            when(awardRuleMapper.searchOptions(BIZ, null, AwardConstants.RULE_OPTION_DEFAULT_LIMIT))
                    .thenReturn(Collections.emptyList());

            assertTrue(awardRuleService.searchRuleOptions(BIZ, null, 0).isEmpty());
            verify(awardRuleMapper).searchOptions(BIZ, null, AwardConstants.RULE_OPTION_DEFAULT_LIMIT);
            assertThrows(BizRuntimeException.class, () -> awardRuleService.searchRuleOptions(" ", "积分", 10));
        }
    }

    @Nested
    @DisplayName("管理端发奖记录查询")
    class RecordQueryTests {

        private AwardRecord record(Long id, Integer status) {
            AwardRecord r = new AwardRecord();
            r.setId(id);
            r.setBusinessCode(BIZ);
            r.setSourceCode("L00000001");
            r.setRuleCode(RULE_CODE);
            r.setPoolCode(POOL_CODE);
            r.setGoodsCode(GOODS_CODE);
            r.setUserId(USER);
            r.setPrizeName("10积分");
            r.setPrizeType(GoodsTypeEnum.POINTS);
            r.setPrizeValue(1L);
            r.setSendStatus(status);
            r.setCreateTime(LocalDateTime.now());
            return r;
        }

        @Test
        @DisplayName("pageRecords 使用安全分页参数并转换为 VO")
        void pageRecords() {
            AwardRecordQueryBO query = new AwardRecordQueryBO();
            query.setBusinessCode(BIZ);
            query.setSourceCode("L00000001");
            query.setPageNum(-1L);
            query.setPageSize(999L);
            IPage<AwardRecord> page = new Page<>(1, 100);
            page.setRecords(Collections.singletonList(record(1L, AwardSendStatusEnum.SENT.getValue())));
            page.setTotal(1);
            when(awardRecordMapper.selectPage(any(IPage.class), eq(query))).thenReturn(page);

            PageResult<AwardRecordVO> result = awardRuleService.pageRecords(query);

            assertEquals(1, result.getTotal());
            assertEquals(1, result.getRecords().size());
            assertEquals(1L, result.getPageNum());
            assertEquals(100L, result.getPageSize());
            ArgumentCaptor<IPage> captor = ArgumentCaptor.forClass(IPage.class);
            verify(awardRecordMapper).selectPage(captor.capture(), eq(query));
            assertEquals(1L, captor.getValue().getCurrent());
            assertEquals(100L, captor.getValue().getSize());

            query.setBusinessCode("");
            assertThrows(BizRuntimeException.class, () -> awardRuleService.pageRecords(query));
        }

        @Test
        @DisplayName("getRecordById 查询存在与不存在的记录")
        void getRecordById() {
            when(awardRecordMapper.selectById(1L)).thenReturn(record(1L, AwardSendStatusEnum.FAILED.getValue()));
            assertEquals(AwardSendStatusEnum.FAILED.getValue(),
                    awardRuleService.getRecordById(1L).getSendStatus().intValue());
            assertThrows(BizRuntimeException.class, () -> awardRuleService.getRecordById(2L));
        }
    }
}
