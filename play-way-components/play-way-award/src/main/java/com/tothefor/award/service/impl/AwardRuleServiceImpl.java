package com.tothefor.award.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tothefor.award.bo.AwardRecordQueryBO;
import com.tothefor.award.bo.AwardRuleBO;
import com.tothefor.award.bo.AwardSendBO;
import com.tothefor.award.constant.AwardConstants;
import com.tothefor.award.entity.AwardRecord;
import com.tothefor.award.entity.AwardRule;
import com.tothefor.award.enums.AwardSendStatusEnum;
import com.tothefor.award.enums.GuaranteeScopeEnum;
import com.tothefor.award.enums.LimitPeriodEnum;
import com.tothefor.award.enums.LimitScopeEnum;
import com.tothefor.award.mapper.AwardRecordMapper;
import com.tothefor.award.mapper.AwardRuleMapper;
import com.tothefor.award.service.AwardPoolService;
import com.tothefor.award.service.AwardRuleService;
import com.tothefor.award.service.strategy.AwardRuleStrategy;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.award.vo.AwardRuleOptionVO;
import com.tothefor.award.vo.AwardRuleVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.entity.PageResult;
import com.tothefor.core.service.LockService;
import com.tothefor.core.util.BizCodeUtils;
import com.tothefor.core.util.Condition;
import com.tothefor.core.util.LockKeyUtils;
import com.tothefor.core.util.MapstructUtils;
import com.tothefor.goods.api.GoodsApi;
import com.tothefor.goods.enums.GoodsTypeEnum;
import com.tothefor.goods.vo.GoodsVO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 奖池规则与发奖服务实现：统一按奖池概率发放，用户配置概率总和不超过 100%，
 * 剩余概率自动归系统默认的谢谢参与规则；抽中的奖品不可用（库存不足/触达限制）时回退到谢谢参与。
 * 奖品通过 goodsCode 引用 goods 组件，数量限制与保底抽奖次数直接挂在规则上。
 * 所有查询与变更均带 business_code / pool_code / rule_code / source_code，确保不同业务与组件数据隔离。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
@RequiredArgsConstructor
public class AwardRuleServiceImpl implements AwardRuleService {

    /** 分布式锁等待时间（秒） */
    private static final long LOCK_WAIT_SECONDS = 3L;

    /** 分布式锁持有时间（秒） */
    private static final long LOCK_LEASE_SECONDS = 30L;

    /** 日志 */
    private static final Logger log = LoggerFactory.getLogger(AwardRuleServiceImpl.class);

    /** 概率上限（百分比） */
    private static final BigDecimal HUNDRED = new BigDecimal("100.00");

    /** 库存不限的哨兵值 */
    private static final int STOCK_UNLIMITED = -1;
    /** 单次发奖默认发放数量（goods_value 未配置时兜底） */
    private static final int DEFAULT_SEND_QUANTITY = 1;

    /** 奖池规则 Mapper */
    private final AwardRuleMapper awardRuleMapper;
    /** 发奖记录 Mapper */
    private final AwardRecordMapper awardRecordMapper;
    /** 奖池服务 */
    private final AwardPoolService awardPoolService;
    /** 概率抽取策略 */
    private final AwardRuleStrategy awardRuleStrategy;
    /** 分布式锁服务，保证同一用户发奖与同一奖池配置串行 */
    private final LockService lockService;
    /** 事务模板，在分布式锁内执行发奖与配置变更 */
    private final TransactionTemplate transactionTemplate;
    /** 奖品定义查询服务 */
    private final GoodsApi goodsApi;

    @Override
    public AwardRuleVO getRuleById(Long ruleId) {
        Condition.checkNotNull(ruleId, BizErrors.E23050006);
        return MapstructUtils.convert(awardRuleMapper.selectById(ruleId), AwardRuleVO.class);
    }

    @Override
    public AwardRuleVO getRuleByCode(String businessCode, String ruleCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(ruleCode, BizErrors.E23050006.errorCode(), "奖池规则编码不能为空");
        return MapstructUtils.convert(awardRuleMapper.selectByRuleCode(businessCode, ruleCode), AwardRuleVO.class);
    }

    @Override
    public long countRulesByGoodsCode(String businessCode, String goodsCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(goodsCode, BizErrors.E23050018.errorCode(), "奖品编码不能为空");
        return awardRuleMapper.countByGoodsCode(businessCode, goodsCode);
    }

    @Override
    public List<AwardRuleVO> getRuleList(String businessCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        return MapstructUtils.convert(awardRuleMapper.selectByBusinessCode(businessCode), AwardRuleVO.class);
    }

    @Override
    public List<AwardRuleVO> getRulesByPoolCode(String businessCode, String poolCode) {
        List<AwardRule> rules = getRules(businessCode, poolCode);
        return toVOWithFallbackProbability(rules, loadGoodsMap(businessCode));
    }

    @Override
    public AwardRuleVO addRule(AwardRuleBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        Condition.checkNotBlank(bo.getPoolCode(), BizErrors.E23000003);
        Condition.checkNotBlank(bo.getGoodsCode(), BizErrors.E23050018.errorCode(), "奖品编码不能为空");
        Condition.checkTrue(!isFallbackByCode(bo.getGoodsCode(), java.util.Collections.emptyMap()),
                BizErrors.E23050020.errorCode(), "谢谢参与为系统内置兜底奖品，无需且不允许单独配置");
        BigDecimal probability = normalizeProbability(bo.getProbability());
        validateLimit(bo.getLimitScope(), bo.getLimitPeriod(), bo.getLimitCount());
        validateGuarantee(bo.getGuaranteeScope(), bo.getGuaranteeCount());
        int needReceive = normalizeNeedReceive(bo.getNeedReceive());
        awardPoolService.getByCode(bo.getBusinessCode(), bo.getPoolCode());
        GoodsVO goods = goodsApi.getByCode(bo.getBusinessCode(), bo.getGoodsCode());
        Condition.checkNotNull(goods, BizErrors.E23050018);
        Condition.checkTrue(GoodsTypeEnum.THANKS != goods.getGoodsType(),
                BizErrors.E23050020.errorCode(), "谢谢参与道具为系统默认兜底奖品，无需单独配置");
        Condition.checkTrue(Objects.nonNull(goods.getStatus()) && goods.getStatus() == 1,
                BizErrors.E23050004.errorCode(), "奖品定义已禁用: " + bo.getGoodsCode());

        String lockKey = LockKeyUtils.build("awardrule", bo.getBusinessCode(), bo.getPoolCode());
        Condition.checkTrue(tryLock(lockKey), BizErrors.E23000006);
        try {
            return transactionTemplate.execute(status -> {
                List<AwardRule> existing = getRules(bo.getBusinessCode(), bo.getPoolCode());
                Map<String, GoodsVO> goodsMap = loadGoodsMap(bo.getBusinessCode());
                for (AwardRule rule : existing) {
                    Condition.checkTrue(!bo.getGoodsCode().equals(rule.getGoodsCode()),
                            BizErrors.E23050020.errorCode(), "该奖品已配置在当前奖池中");
                }
                BigDecimal remaining = HUNDRED.subtract(sumUserProbability(existing, goodsMap));
                Condition.checkTrue(remaining.compareTo(probability) >= 0,
                        BizErrors.E23050020.errorCode(),
                        "奖池内奖品概率总和不能超过100%，当前剩余 " + remaining.stripTrailingZeros().toPlainString() + "%");

                int finalStock = Objects.nonNull(bo.getStock()) ? bo.getStock() : STOCK_UNLIMITED;
                Condition.checkTrue(finalStock == STOCK_UNLIMITED || finalStock >= 0,
                        BizErrors.E23050020.errorCode(), "库存必须为 -1（不限）或非负数");
                String ruleCode = bo.getRuleCode();
                if (!StringUtils.hasText(ruleCode)) {
                    ruleCode = BizCodeUtils.ruleCode();
                } else {
                    ruleCode = ruleCode.trim();
                    Condition.checkTrue(Objects.isNull(awardRuleMapper.selectByRuleCode(bo.getBusinessCode(), ruleCode)),
                            BizErrors.E23050020.errorCode(), "奖池规则编码已存在: " + ruleCode);
                }
                LocalDateTime now = LocalDateTime.now();
                AwardRule entity = MapstructUtils.convert(bo, AwardRule.class);
                entity.setRuleCode(ruleCode);
                entity.setProbability(probability);
                entity.setStock(finalStock);
                entity.setRemainStock(finalStock);
                entity.setLimitScope(normalizeCode(bo.getLimitScope()));
                entity.setLimitPeriod(normalizeCode(bo.getLimitPeriod()));
                entity.setLimitCount(bo.getLimitCount());
                entity.setGuaranteeScope(normalizeCode(bo.getGuaranteeScope()));
                entity.setGuaranteeCount(bo.getGuaranteeCount());
                entity.setNeedReceive(needReceive);
                entity.setStatus(Objects.nonNull(bo.getStatus()) ? bo.getStatus() : 1);
                entity.setCreateTime(now);
                entity.setUpdateTime(now);
                awardRuleMapper.insert(entity);
                return MapstructUtils.convert(entity, AwardRuleVO.class);
            });
        } finally {
            lockService.unlock(lockKey);
        }
    }

    /**
     * 更新用户配置的奖品规则（概率、库存、状态、数量限制、保底抽奖次数、领取方式）。
     * <p>限制与保底字段不传时保持原值；clearLimit/clearGuarantee 仅在未重新填写对应字段时生效，
     * 避免「先清空再重填」时新值被静默丢弃。</p>
     *
     * @param bo 规则更新信息，id 必填
     * @return 更新后的规则视图（含动态兜底概率）
     */
    @Override
    public AwardRuleVO updateRule(AwardRuleBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotNull(bo.getId(), BizErrors.E23050006);
        AwardRule exist = awardRuleMapper.selectById(bo.getId());
        Condition.checkNotNull(exist, BizErrors.E23050001);
        Map<String, GoodsVO> goodsMap = loadGoodsMap(exist.getBusinessCode());
        Condition.checkTrue(!isFallback(exist, goodsMap),
                BizErrors.E23050020.errorCode(), "系统默认谢谢参与规则不允许修改");
        BigDecimal newProbability = Objects.nonNull(bo.getProbability())
                ? normalizeProbability(bo.getProbability()) : exist.getProbability();
        if (Objects.nonNull(bo.getStatus())) {
            Condition.checkTrue(bo.getStatus() == 0 || bo.getStatus() == 1,
                    BizErrors.E23050010.errorCode(), "规则状态只能为 0 或 1");
        }

        boolean limitSpecified = Objects.nonNull(bo.getLimitScope())
                || Objects.nonNull(bo.getLimitPeriod())
                || Objects.nonNull(bo.getLimitCount());
        boolean clearLimit = Objects.equals(Boolean.TRUE, bo.getClearLimit()) && !limitSpecified;
        if (limitSpecified) {
            validateLimit(bo.getLimitScope(), bo.getLimitPeriod(), bo.getLimitCount());
        }
        String limitScope = clearLimit ? null : (limitSpecified ? normalizeCode(bo.getLimitScope()) : exist.getLimitScope());
        String limitPeriod = clearLimit ? null : (limitSpecified ? normalizeCode(bo.getLimitPeriod()) : exist.getLimitPeriod());
        Integer limitCount = clearLimit ? null : (limitSpecified ? bo.getLimitCount() : exist.getLimitCount());

        boolean guaranteeSpecified = Objects.nonNull(bo.getGuaranteeScope())
                || Objects.nonNull(bo.getGuaranteeCount());
        boolean clearGuarantee = Objects.equals(Boolean.TRUE, bo.getClearGuarantee()) && !guaranteeSpecified;
        if (guaranteeSpecified) {
            validateGuarantee(bo.getGuaranteeScope(), bo.getGuaranteeCount());
        }
        String guaranteeScope = clearGuarantee ? null
                : (guaranteeSpecified ? normalizeCode(bo.getGuaranteeScope()) : exist.getGuaranteeScope());
        Integer guaranteeCount = clearGuarantee ? null
                : (guaranteeSpecified ? bo.getGuaranteeCount() : exist.getGuaranteeCount());

        int newNeedReceive = Objects.nonNull(bo.getNeedReceive())
                ? normalizeNeedReceive(bo.getNeedReceive())
                : Objects.requireNonNullElse(exist.getNeedReceive(), 0);
        int newStatus = Objects.nonNull(bo.getStatus()) ? bo.getStatus() : Objects.requireNonNullElse(exist.getStatus(), 1);

        // 库存编辑：总量变化时同步调整剩余库存，避免「可改但不生效」
        int newStock = Objects.nonNull(bo.getStock()) ? bo.getStock() : Objects.requireNonNullElse(exist.getStock(), STOCK_UNLIMITED);
        int newRemainStock = resolveUpdatedRemainStock(exist, newStock);

        String lockKey = LockKeyUtils.build("awardrule", exist.getBusinessCode(), exist.getPoolCode());
        Condition.checkTrue(tryLock(lockKey), BizErrors.E23000006);
        try {
            return transactionTemplate.execute(status -> {
                List<AwardRule> rules = getRules(exist.getBusinessCode(), exist.getPoolCode());
                BigDecimal others = BigDecimal.ZERO;
                for (AwardRule rule : rules) {
                    if (isFallback(rule, goodsMap) || !isEnabled(rule) || exist.getId().equals(rule.getId())) {
                        continue;
                    }
                    others = others.add(nonNullProbability(rule.getProbability()));
                }
                Condition.checkTrue(others.add(newProbability).compareTo(HUNDRED) <= 0,
                        BizErrors.E23050020.errorCode(), "奖池内奖品概率总和不能超过100%");
                awardRuleMapper.updateRule(exist.getBusinessCode(), exist.getPoolCode(), exist.getRuleCode(),
                        exist.getId(), newProbability, newStock, newRemainStock,
                        limitScope, limitPeriod, limitCount, guaranteeScope, guaranteeCount,
                        newNeedReceive, newStatus, LocalDateTime.now());
                List<AwardRule> refreshed = getRules(exist.getBusinessCode(), exist.getPoolCode());
                for (AwardRuleVO vo : toVOWithFallbackProbability(refreshed, goodsMap)) {
                    if (exist.getId().equals(vo.getId())) {
                        return vo;
                    }
                }
                throw new BizRuntimeException(BizErrors.E23050001);
            });
        } finally {
            lockService.unlock(lockKey);
        }
    }

    /**
     * 计算编辑库存后的剩余库存；禁止从不限库存回退为有限库存，避免已发放数量未知
     */
    private int resolveUpdatedRemainStock(AwardRule exist, int newStock) {
        Condition.checkTrue(newStock == STOCK_UNLIMITED || newStock >= 0,
                BizErrors.E23050020.errorCode(), "库存必须为 -1（不限）或非负数");
        int oldStock = Objects.requireNonNullElse(exist.getStock(), STOCK_UNLIMITED);
        int oldRemain = Objects.requireNonNullElse(exist.getRemainStock(), STOCK_UNLIMITED);
        if (newStock == oldStock) {
            return oldRemain;
        }
        if (newStock == STOCK_UNLIMITED) {
            return STOCK_UNLIMITED;
        }
        Condition.checkTrue(oldStock != STOCK_UNLIMITED && oldRemain != STOCK_UNLIMITED,
                BizErrors.E23050020.errorCode(), "不限库存不能改为有限库存");
        return Math.max(0, oldRemain + (newStock - oldStock));
    }

    @Override
    public boolean deleteRule(Long ruleId) {
        Condition.checkNotNull(ruleId, BizErrors.E23050006);
        AwardRule exist = awardRuleMapper.selectById(ruleId);
        Condition.checkNotNull(exist, BizErrors.E23050001);
        Map<String, GoodsVO> goodsMap = loadGoodsMap(exist.getBusinessCode());
        Condition.checkTrue(!isFallback(exist, goodsMap),
                BizErrors.E23050020.errorCode(), "系统默认谢谢参与规则不允许删除");
        return awardRuleMapper.deleteByCode(exist.getBusinessCode(), exist.getPoolCode(),
                exist.getRuleCode(), exist.getId()) > 0;
    }

    @Override
    public AwardRuleVO randomRuleByPoolCode(String businessCode, String poolCode) {
        Map<String, GoodsVO> goodsMap = loadGoodsMap(businessCode);
        ensureFallbackRule(businessCode, poolCode, getRules(businessCode, poolCode), goodsMap);
        List<AwardRule> rules = getRules(businessCode, poolCode);
        List<AwardRuleVO> candidates = buildCandidates(rules, goodsMap, businessCode, poolCode, null);
        AwardRuleVO selected = awardRuleStrategy.select(candidates);
        log.info("奖池概率抽取: businessCode={}, poolCode={}, ruleId={}", businessCode, poolCode,
                Objects.nonNull(selected) ? selected.getId() : null);
        return selected;
    }

    @Override
    public AwardRecordVO sendByPool(AwardSendBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        Condition.checkNotBlank(bo.getPoolCode(), BizErrors.E23000003);
        Condition.checkNotBlank(bo.getUserId(), BizErrors.E23000009);

        AwardPoolVO pool = awardPoolService.getByCode(bo.getBusinessCode(), bo.getPoolCode());
        Condition.checkTrue(Objects.nonNull(pool.getStatus()) && pool.getStatus() == 1,
                BizErrors.E23050015.errorCode(), "奖池已禁用: " + bo.getPoolCode());
        LocalDateTime now = LocalDateTime.now();
        if (Objects.nonNull(pool.getStartTime()) && now.isBefore(pool.getStartTime())) {
            throw new BizRuntimeException(BizErrors.E23050011.errorCode(), "奖池尚未生效");
        }
        if (Objects.nonNull(pool.getEndTime()) && now.isAfter(pool.getEndTime())) {
            throw new BizRuntimeException(BizErrors.E23050012.errorCode(), "奖池已过期");
        }

        Map<String, GoodsVO> goodsMap = loadGoodsMap(bo.getBusinessCode());
        // 锁 Key 带业务编码 + 奖池编码 + 用户编码，不同组件/奖池互不干扰
        String lockKey = LockKeyUtils.build("sendaward", bo.getBusinessCode(), bo.getPoolCode(), bo.getUserId());
        Condition.checkTrue(tryLock(lockKey), BizErrors.E23000006);
        String sourceCode = resolveSourceCode(bo.getSourceCode());
        try {
            LocalDateTime sendTime = LocalDateTime.now();
            return transactionTemplate.execute(status -> doSend(bo.getBusinessCode(), sourceCode,
                    bo.getPoolCode(), bo.getUserId(), sendTime, goodsMap));
        } finally {
            lockService.unlock(lockKey);
        }
    }

    @Override
    public boolean decreaseStock(Long ruleId, int count) {
        Condition.checkNotNull(ruleId, BizErrors.E23050006);
        Condition.checkPositive(count, BizErrors.E23050007);

        AwardRule rule = awardRuleMapper.selectById(ruleId);
        Condition.checkNotNull(rule, BizErrors.E23050001);

        return decreaseStock(rule, count);
    }

    /**
     * 按已加载的规则实体扣减库存，带业务/奖池/规则编码，无限库存（-1）直接视为成功
     */
    private boolean decreaseStock(AwardRule rule, int count) {
        if (Objects.nonNull(rule.getRemainStock()) && rule.getRemainStock() == STOCK_UNLIMITED) {
            log.debug("无限库存，跳过扣减: businessCode={}, poolCode={}, ruleCode={}",
                    rule.getBusinessCode(), rule.getPoolCode(), rule.getRuleCode());
            return true;
        }
        int affected = awardRuleMapper.decreaseStock(rule.getBusinessCode(), rule.getPoolCode(),
                rule.getRuleCode(), rule.getId(), count);
        if (affected == 0) {
            log.warn("扣减库存失败（库存不足）: businessCode={}, poolCode={}, ruleCode={}, count={}",
                    rule.getBusinessCode(), rule.getPoolCode(), rule.getRuleCode(), count);
            return false;
        }
        return true;
    }

    @Override
    public boolean isStockAvailable(Long ruleId, int count) {
        Condition.checkNotNull(ruleId, BizErrors.E23050006);
        Condition.checkPositive(count, BizErrors.E23050007);

        AwardRule rule = awardRuleMapper.selectById(ruleId);
        if (!Objects.nonNull(rule)) {
            return false;
        }
        if (Objects.nonNull(rule.getRemainStock()) && rule.getRemainStock() == STOCK_UNLIMITED) {
            return true;
        }
        Integer remainStock = rule.getRemainStock();
        return Objects.nonNull(remainStock) && remainStock >= count;
    }

    @Override
    public List<AwardRecordVO> getUserPrizeRecords(String businessCode, String userId) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        return MapstructUtils.convert(awardRecordMapper.selectByUser(businessCode, userId), AwardRecordVO.class);
    }

    /**
     * 回滚发奖记录：仅允许对「已中奖待发放(0)」记录回滚，置为失败并补回库存；
     * 已发放(1)/已补发(3)代表权益已下发不可回滚，谢谢参与兜底记录不允许回滚。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rollbackSendPrize(Long recordId, String reason) {
        Condition.checkNotNull(recordId, BizErrors.E23050008);
        Condition.checkNotBlank(reason, BizErrors.E23050009);

        AwardRecord record = awardRecordMapper.selectById(recordId);
        Condition.checkNotNull(record, BizErrors.E23050013.errorCode(), "发奖记录不存在: " + recordId);
        Map<String, GoodsVO> goodsMap = loadGoodsMap(record.getBusinessCode());
        Condition.checkTrue(!isFallbackByCode(record.getGoodsCode(), goodsMap)
                        && GoodsTypeEnum.THANKS != record.getPrizeType(),
                BizErrors.E23050020.errorCode(), "谢谢参与记录不支持回滚");
        if (AwardSendStatusEnum.FAILED.getValue() == statusValue(record.getSendStatus())) {
            log.warn("发奖记录已为发放失败，跳过重复补回库存: recordId={}, reason={}", recordId, reason);
            return true;
        }
        Condition.checkTrue(AwardSendStatusEnum.PENDING.getValue() == statusValue(record.getSendStatus()),
                BizErrors.E23050020.errorCode(), "仅待发放的记录支持回滚，已发放权益不可回滚");

        AwardRule rule = awardRuleMapper.selectByRuleCode(record.getBusinessCode(), record.getRuleCode());
        int affected = awardRecordMapper.updateSendStatus(record.getBusinessCode(), record.getSourceCode(),
                record.getPoolCode(), record.getRuleCode(), recordId,
                AwardSendStatusEnum.FAILED.getValue(), null, LocalDateTime.now());
        Condition.checkTrue(affected > 0, BizErrors.E23050013.errorCode(), "发奖记录状态已变更，回滚失败");

        if (Objects.nonNull(rule)) {
            int returned = awardRuleMapper.returnStock(rule.getBusinessCode(), rule.getPoolCode(),
                    rule.getRuleCode(), rule.getId(), resolveSendQuantity(record.getPrizeValue()));
            if (returned > 0) {
                log.info("发奖失败，已补回库存: businessCode={}, sourceCode={}, poolCode={}, ruleCode={}",
                        record.getBusinessCode(), record.getSourceCode(), record.getPoolCode(), record.getRuleCode());
            } else if (Objects.nonNull(rule.getRemainStock()) && rule.getRemainStock() == STOCK_UNLIMITED) {
                log.info("补回库存跳过：无限库存: ruleCode={}", record.getRuleCode());
            } else {
                log.warn("补回库存跳过：库存状态异常: ruleCode={}, remainStock={}",
                        record.getRuleCode(), rule.getRemainStock());
            }
        } else {
            log.warn("补回库存跳过：规则已不存在: ruleCode={}", record.getRuleCode());
        }
        log.warn("发奖回滚: recordId={}, businessCode={}, sourceCode={}, reason={}",
                recordId, record.getBusinessCode(), record.getSourceCode(), reason);
        return true;
    }

    @Override
    public AwardRecordVO receivePrize(String businessCode, String userId, Long recordId) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        Condition.checkNotNull(recordId, BizErrors.E23050008);
        AwardRecord record = awardRecordMapper.selectById(recordId);
        Condition.checkNotNull(record, BizErrors.E23050013);
        Condition.checkTrue(businessCode.equals(record.getBusinessCode()) && userId.equals(record.getUserId()),
                BizErrors.E23000007.errorCode(), "发奖记录不属于当前用户");
        Condition.checkTrue(AwardSendStatusEnum.PENDING.getValue() == statusValue(record.getSendStatus()),
                BizErrors.E23050003.errorCode(), "该奖品无需领取或已领取");

        String lockKey = LockKeyUtils.build("receiveaward", businessCode, record.getSourceCode(),
                userId, String.valueOf(recordId));
        Condition.checkTrue(tryLock(lockKey), BizErrors.E23000006);
        try {
            return transactionTemplate.execute(status -> {
                AwardRecord latest = awardRecordMapper.selectById(recordId);
                Condition.checkNotNull(latest, BizErrors.E23050013);
                Condition.checkTrue(AwardSendStatusEnum.PENDING.getValue() == statusValue(latest.getSendStatus()),
                        BizErrors.E23050003.errorCode(), "该奖品无需领取或已领取");
                LocalDateTime now = LocalDateTime.now();
                int affected = awardRecordMapper.updateSendStatus(latest.getBusinessCode(), latest.getSourceCode(),
                        latest.getPoolCode(), latest.getRuleCode(), latest.getId(),
                        AwardSendStatusEnum.SENT.getValue(), now, now);
                Condition.checkTrue(affected > 0, BizErrors.E23050013.errorCode(), "发奖记录状态已变更，领取失败");
                latest.setSendStatus(AwardSendStatusEnum.SENT.getValue());
                latest.setSendTime(now);
                latest.setUpdateTime(now);
                log.info("用户领取奖品成功: recordId={}, businessCode={}, sourceCode={}, userId={}",
                        recordId, businessCode, latest.getSourceCode(), userId);
                return MapstructUtils.convert(latest, AwardRecordVO.class);
            });
        } finally {
            lockService.unlock(lockKey);
        }
    }

    @Override
    public AwardRecordVO resendPrize(String businessCode, Long recordId) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotNull(recordId, BizErrors.E23050008);
        AwardRecord record = awardRecordMapper.selectById(recordId);
        Condition.checkNotNull(record, BizErrors.E23050013);
        Condition.checkTrue(businessCode.equals(record.getBusinessCode()),
                BizErrors.E23000007.errorCode(), "发奖记录不属于当前业务");
        Condition.checkTrue(AwardSendStatusEnum.FAILED.getValue() == statusValue(record.getSendStatus()),
                BizErrors.E23050003.errorCode(), "仅发放失败的记录支持补发");
        Condition.checkTrue(!isFallbackByCode(record.getGoodsCode(), loadGoodsMap(businessCode))
                        && GoodsTypeEnum.THANKS != record.getPrizeType(),
                BizErrors.E23050020.errorCode(), "谢谢参与记录不支持补发");

        String lockKey = LockKeyUtils.build("resendaward", businessCode, record.getSourceCode(),
                String.valueOf(recordId));
        Condition.checkTrue(tryLock(lockKey), BizErrors.E23000006);
        try {
            return transactionTemplate.execute(status -> {
                AwardRecord latest = awardRecordMapper.selectById(recordId);
                Condition.checkNotNull(latest, BizErrors.E23050013);
                Condition.checkTrue(AwardSendStatusEnum.FAILED.getValue() == statusValue(latest.getSendStatus()),
                        BizErrors.E23050003.errorCode(), "仅发放失败的记录支持补发");
                AwardRule rule = awardRuleMapper.selectByRuleCode(businessCode, latest.getRuleCode());
                if (Objects.nonNull(rule)) {
                    Condition.checkTrue(decreaseStock(rule, resolveSendQuantity(latest.getPrizeValue())),
                            BizErrors.E23050002.errorCode(), "奖品库存不足，无法补发");
                }
                LocalDateTime now = LocalDateTime.now();
                int affected = awardRecordMapper.updateSendStatus(latest.getBusinessCode(), latest.getSourceCode(),
                        latest.getPoolCode(), latest.getRuleCode(), latest.getId(),
                        AwardSendStatusEnum.RESENT.getValue(), now, now);
                Condition.checkTrue(affected > 0, BizErrors.E23050013.errorCode(), "发奖记录状态已变更，补发失败");
                latest.setSendStatus(AwardSendStatusEnum.RESENT.getValue());
                latest.setSendTime(now);
                latest.setUpdateTime(now);
                log.info("发奖补发成功: recordId={}, businessCode={}, sourceCode={}, ruleCode={}",
                        recordId, businessCode, latest.getSourceCode(), latest.getRuleCode());
                return MapstructUtils.convert(latest, AwardRecordVO.class);
            });
        } finally {
            lockService.unlock(lockKey);
        }
    }

    @Override
    public List<AwardRuleOptionVO> searchRuleOptions(String businessCode, String keyword, int limit) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        int safeLimit = limit < 1 ? AwardConstants.RULE_OPTION_DEFAULT_LIMIT
                : Math.min(limit, AwardConstants.RULE_OPTION_MAX_LIMIT);
        String safeKeyword = Objects.nonNull(keyword) ? keyword.trim() : null;
        return awardRuleMapper.searchOptions(businessCode, safeKeyword, safeLimit);
    }

    @Override
    public PageResult<AwardRecordVO> pageRecords(AwardRecordQueryBO query) {
        Condition.checkNotNull(query, BizErrors.E23000004);
        Condition.checkNotBlank(query.getBusinessCode(), BizErrors.E23000008);
        Page<AwardRecord> page = new Page<>(query.getSafePageNum(), query.getSafePageSize());
        IPage<AwardRecord> result = awardRecordMapper.selectPage(page, query);
        return PageResult.of(MapstructUtils.convert(result.getRecords(), AwardRecordVO.class),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public AwardRecordVO getRecordById(Long recordId) {
        Condition.checkNotNull(recordId, BizErrors.E23050008);
        AwardRecord record = awardRecordMapper.selectById(recordId);
        Condition.checkNotNull(record, BizErrors.E23050013.errorCode(), "发奖记录不存在: " + recordId);
        return MapstructUtils.convert(record, AwardRecordVO.class);
    }

    /**
     * 在事务内执行一次奖池发奖
     */
    private AwardRecordVO doSend(String businessCode, String sourceCode, String poolCode,
                                 String userId, LocalDateTime now, Map<String, GoodsVO> goodsMap) {
        ensureFallbackRule(businessCode, poolCode, getRules(businessCode, poolCode), goodsMap);
        List<AwardRule> rules = getRules(businessCode, poolCode);
        List<AwardRuleVO> candidates = buildCandidates(rules, goodsMap, businessCode, poolCode, userId);
        AwardRuleVO selectedVO = awardRuleStrategy.select(candidates);
        Condition.checkNotNull(selectedVO, BizErrors.E23050017);
        AwardRule selected = findRuleById(rules, selectedVO.getId());
        Condition.checkNotNull(selected, BizErrors.E23050017);
        boolean usingFallback = isFallback(selected, goodsMap);
        GoodsVO goods = resolveSendGoods(businessCode, selected, usingFallback);
        int sendQuantity = resolveSendQuantity(Objects.nonNull(goods) ? goods.getGoodsValue() : null);

        // 抽中的道具定义已禁用/删除或触达数量限制时，统一转谢谢参与兜底，避免发奖流程中断
        if (!usingFallback && (Objects.isNull(goods) || isLimitReached(businessCode, poolCode, selected, userId, now))) {
            log.info("抽中奖品不可发放（定义缺失或触发数量限制），使用谢谢参与兜底: businessCode={}, poolCode={}, ruleCode={}",
                    businessCode, poolCode, selected.getRuleCode());
            selected = findFallbackRule(rules, goodsMap);
            usingFallback = true;
            goods = systemThanksGoods();
            sendQuantity = resolveSendQuantity(goods.getGoodsValue());
        }
        if (!decreaseStock(selected, sendQuantity)) {
            if (usingFallback) {
                throw new BizRuntimeException(BizErrors.E23050002.errorCode(), "奖池谢谢参与兜底奖品库存不足");
            }
            log.info("抽中奖品库存不足，使用谢谢参与兜底: businessCode={}, poolCode={}, ruleCode={}",
                    businessCode, poolCode, selected.getRuleCode());
            selected = findFallbackRule(rules, goodsMap);
            usingFallback = true;
            goods = systemThanksGoods();
            sendQuantity = resolveSendQuantity(goods.getGoodsValue());
            if (!decreaseStock(selected, sendQuantity)) {
                throw new BizRuntimeException(BizErrors.E23050002.errorCode(), "奖池谢谢参与兜底奖品库存不足");
            }
        }

        AwardRecord record = new AwardRecord();
        record.setBusinessCode(businessCode);
        record.setSourceCode(sourceCode);
        record.setRuleCode(selected.getRuleCode());
        record.setPoolCode(poolCode);
        record.setGoodsCode(selected.getGoodsCode());
        record.setUserId(userId);
        boolean needReceive = isNeedReceive(selected, goodsMap);
        int sendStatus = needReceive
                ? AwardSendStatusEnum.PENDING.getValue()
                : AwardSendStatusEnum.SENT.getValue();
        record.setSendStatus(sendStatus);
        record.setSendTime(needReceive ? null : now);
        record.setCreateTime(now);
        record.setUpdateTime(now);
        record.setPrizeName(goods.getGoodsName());
        record.setPrizeType(goods.getGoodsType());
        record.setPrizeValue((long) sendQuantity);
        awardRecordMapper.insert(record);

        log.info("奖池发奖成功: recordId={}, businessCode={}, sourceCode={}, poolCode={}, ruleCode={}, fallback={}, needReceive={}, userId={}",
                record.getId(), businessCode, sourceCode, poolCode, selected.getRuleCode(), usingFallback, needReceive, userId);
        return MapstructUtils.convert(record, AwardRecordVO.class);
    }

    /**
     * 构建发奖候选列表：启用、可用道具、有足够库存且已达到保底抽奖次数的用户规则 + 谢谢参与规则；
     * 谢谢参与概率 = 100 - 候选用户规则概率之和，保证候选概率总和恒为 100%。
     * 库存按 goods_value（每次发放数量）判断，避免 remain_stock=1 但发放数量=5 时误入候选。
     * userId 为 null 时（如仅预览概率），USER 保底范围的用户规则不进入候选
     */
    private List<AwardRuleVO> buildCandidates(List<AwardRule> rules, Map<String, GoodsVO> goodsMap,
                                              String businessCode, String poolCode, String userId) {
        AwardRule fallback = findFallbackRule(rules, goodsMap);
        List<AwardRule> usable = new ArrayList<>();
        BigDecimal used = BigDecimal.ZERO;
        // 同一奖池多条规则可能共用相同保底统计范围，缓存统计结果避免重复查询
        Long[] allDraws = new Long[1];
        Long[] userDraws = new Long[1];
        for (AwardRule rule : rules) {
            if (isFallback(rule, goodsMap) || !isEnabled(rule)) {
                continue;
            }
            GoodsVO goods = goodsMap.get(rule.getGoodsCode());
            if (Objects.isNull(goods) || !Objects.nonNull(goods.getStatus()) || goods.getStatus() != 1
                    || GoodsTypeEnum.THANKS == goods.getGoodsType()) {
                continue;
            }
            int sendQuantity = resolveSendQuantity(goods.getGoodsValue());
            if (!hasStock(rule, sendQuantity)) {
                continue;
            }
            if (!isGuaranteeReached(rule, businessCode, poolCode, userId, allDraws, userDraws)) {
                continue;
            }
            usable.add(rule);
            used = used.add(nonNullProbability(rule.getProbability()));
        }
        BigDecimal fallbackProbability = HUNDRED.subtract(used).setScale(2, RoundingMode.HALF_UP);
        if (fallbackProbability.signum() < 0) {
            fallbackProbability = BigDecimal.ZERO.setScale(2);
        }
        List<AwardRuleVO> candidates = new ArrayList<>(MapstructUtils.convert(usable, AwardRuleVO.class));
        for (AwardRuleVO vo : candidates) {
            vo.setFallback(false);
            GoodsVO goods = Objects.nonNull(vo.getGoodsCode()) ? goodsMap.get(vo.getGoodsCode()) : null;
            if (Objects.nonNull(goods) && Objects.nonNull(goods.getGoodsType())) {
                vo.setGoodsType(goods.getGoodsType().name());
            }
        }
        AwardRuleVO fallbackVO = MapstructUtils.convert(fallback, AwardRuleVO.class);
        fallbackVO.setProbability(fallbackProbability);
        fallbackVO.setFallback(true);
        fallbackVO.setGoodsType(GoodsTypeEnum.THANKS.name());
        candidates.add(fallbackVO);
        return candidates;
    }

    /**
     * 查询奖池全部规则
     */
    private List<AwardRule> getRules(String businessCode, String poolCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(poolCode, BizErrors.E23000003);
        return awardRuleMapper.selectByPoolCode(businessCode, poolCode);
    }

    /**
     * 加载业务下全部道具并建立编码到道具的映射，用于按道具类型识别谢谢参与兜底规则
     */
    private Map<String, GoodsVO> loadGoodsMap(String businessCode) {
        Map<String, GoodsVO> map = new HashMap<>();
        List<GoodsVO> goodsList = goodsApi.listAllByBusinessCode(businessCode);
        if (Objects.nonNull(goodsList)) {
            for (GoodsVO goods : goodsList) {
                if (Objects.nonNull(goods) && Objects.nonNull(goods.getGoodsCode())) {
                    map.put(goods.getGoodsCode(), goods);
                }
            }
        }
        return map;
    }

    /**
     * 确保奖池存在系统默认谢谢参与规则：历史数据或道具编码变更导致缺失时自动补建一条，
     * 避免试抽与发奖因缺少兜底而中断；补建加锁并幂等校验。
     */
    private void ensureFallbackRule(String businessCode, String poolCode,
                                    List<AwardRule> rules, Map<String, GoodsVO> goodsMap) {
        if (Objects.nonNull(findFallbackRuleOrNull(rules, goodsMap))) {
            return;
        }
        String lockKey = LockKeyUtils.build("awardrule", businessCode, poolCode);
        Condition.checkTrue(tryLock(lockKey), BizErrors.E23000006);
        try {
            transactionTemplate.executeWithoutResult(status -> {
                if (Objects.nonNull(findFallbackRuleOrNull(getRules(businessCode, poolCode), goodsMap))) {
                    return;
                }
                LocalDateTime now = LocalDateTime.now();
                AwardRule rule = new AwardRule();
                rule.setBusinessCode(businessCode);
                rule.setPoolCode(poolCode);
                rule.setRuleCode(BizCodeUtils.ruleCode());
                rule.setGoodsCode(AwardConstants.SYSTEM_THANKS_GOODS_CODE);
                rule.setProbability(BigDecimal.ZERO.setScale(2));
                rule.setStock(STOCK_UNLIMITED);
                rule.setRemainStock(STOCK_UNLIMITED);
                rule.setNeedReceive(0);
                rule.setStatus(1);
                rule.setCreateTime(now);
                rule.setUpdateTime(now);
                awardRuleMapper.insert(rule);
                log.info("奖池缺少系统内置谢谢参与兜底规则，已自动补建: businessCode={}, poolCode={}",
                        businessCode, poolCode);
            });
        } finally {
            lockService.unlock(lockKey);
        }
    }

    /**
     * 查找奖池中的系统默认谢谢参与规则，不存在时返回 null
     */
    private AwardRule findFallbackRuleOrNull(List<AwardRule> rules, Map<String, GoodsVO> goodsMap) {
        if (Objects.nonNull(rules)) {
            for (AwardRule rule : rules) {
                if (isFallback(rule, goodsMap)) {
                    return rule;
                }
            }
        }
        return null;
    }

    /**
     * 查找奖池中的系统默认谢谢参与规则
     */
    private AwardRule findFallbackRule(List<AwardRule> rules, Map<String, GoodsVO> goodsMap) {
        AwardRule fallback = findFallbackRuleOrNull(rules, goodsMap);
        Condition.checkNotNull(fallback, BizErrors.E23050017.errorCode(), "奖池缺少启用的谢谢参与规则");
        return fallback;
    }

    /**
     * 按 id 从规则列表中查找实体
     */
    private AwardRule findRuleById(List<AwardRule> rules, Long id) {
        if (!Objects.nonNull(rules) || !Objects.nonNull(id)) {
            return null;
        }
        for (AwardRule rule : rules) {
            if (id.equals(rule.getId())) {
                return rule;
            }
        }
        return null;
    }

    /**
     * 转换为 VO 并给谢谢参与规则填充动态剩余概率
     */
    private List<AwardRuleVO> toVOWithFallbackProbability(List<AwardRule> rules, Map<String, GoodsVO> goodsMap) {
        BigDecimal fallbackProbability = HUNDRED.subtract(sumUserProbability(rules, goodsMap))
                .setScale(2, RoundingMode.HALF_UP);
        if (fallbackProbability.signum() < 0) {
            fallbackProbability = BigDecimal.ZERO.setScale(2);
        }
        List<AwardRuleVO> vos = MapstructUtils.convert(rules, AwardRuleVO.class);
        for (AwardRuleVO vo : vos) {
            GoodsVO goods = Objects.nonNull(vo.getGoodsCode()) ? goodsMap.get(vo.getGoodsCode()) : null;
            boolean fallback = isFallbackByCode(vo.getGoodsCode(), goodsMap);
            vo.setFallback(fallback);
            vo.setGoodsType(Objects.nonNull(goods) && Objects.nonNull(goods.getGoodsType())
                    ? goods.getGoodsType().name() : (fallback ? GoodsTypeEnum.THANKS.name() : null));
            if (fallback) {
                vo.setProbability(fallbackProbability);
                vo.setNeedReceive(0);
                vo.setStatus(1);
            }
        }
        return vos;
    }

    /**
     * 统计奖池内所有启用用户规则的概率之和
     */
    private BigDecimal sumUserProbability(List<AwardRule> rules, Map<String, GoodsVO> goodsMap) {
        BigDecimal sum = BigDecimal.ZERO;
        if (!Objects.nonNull(rules)) {
            return sum;
        }
        for (AwardRule rule : rules) {
            if (isFallback(rule, goodsMap) || !isEnabled(rule)) {
                continue;
            }
            sum = sum.add(nonNullProbability(rule.getProbability()));
        }
        return sum;
    }

    /**
     * 校验并返回规范化的概率（百分比，最多两位小数，大于 0 且不超过 100）
     */
    private BigDecimal normalizeProbability(BigDecimal probability) {
        Condition.checkNotNull(probability, BizErrors.E23050020.errorCode(), "中奖概率不能为空");
        Condition.checkTrue(probability.compareTo(BigDecimal.ZERO) > 0
                        && probability.compareTo(HUNDRED) <= 0,
                BizErrors.E23050020.errorCode(), "中奖概率必须大于0且不超过100");
        Condition.checkTrue(probability.stripTrailingZeros().scale() <= 2,
                BizErrors.E23050020.errorCode(), "中奖概率最多保留2位小数");
        return probability.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 校验规则自带的数量限制配置：维度、周期、数量要么全空表示不限制，要么全有值且合法
     */
    private void validateLimit(String limitScope, String limitPeriod, Integer limitCount) {
        boolean any = Objects.nonNull(limitScope) || Objects.nonNull(limitPeriod) || Objects.nonNull(limitCount);
        if (!any) {
            return;
        }
        Condition.checkTrue(Objects.nonNull(limitScope) && Objects.nonNull(limitPeriod)
                        && Objects.nonNull(limitCount),
                BizErrors.E23050020.errorCode(), "数量限制需同时配置维度、周期与数量，或全部留空表示不限制");
        Condition.checkNotNull(LimitScopeEnum.of(limitScope),
                BizErrors.E23050020.errorCode(), "限制维度必须为 USER/RULE/GOODS");
        Condition.checkNotNull(LimitPeriodEnum.of(limitPeriod),
                BizErrors.E23050020.errorCode(), "限制周期必须为 TOTAL/DAY/WEEK/MONTH");
        Condition.checkTrue(limitCount > 0,
                BizErrors.E23050020.errorCode(), "限制数量必须大于0");
    }

    /**
     * 校验规则自带的保底抽奖次数配置：范围与次数要么全空（无保底），要么全有值且合法
     */
    private void validateGuarantee(String guaranteeScope, Integer guaranteeCount) {
        boolean any = Objects.nonNull(guaranteeScope) || Objects.nonNull(guaranteeCount);
        if (!any) {
            return;
        }
        Condition.checkTrue(Objects.nonNull(guaranteeScope) && Objects.nonNull(guaranteeCount),
                BizErrors.E23050020.errorCode(), "保底抽奖次数需同时配置统计范围与次数，或全部留空表示无保底");
        Condition.checkNotNull(GuaranteeScopeEnum.of(guaranteeScope),
                BizErrors.E23050020.errorCode(), "保底统计范围必须为 ALL/USER");
        Condition.checkTrue(guaranteeCount > 0,
                BizErrors.E23050020.errorCode(), "保底抽奖次数必须大于0");
    }

    /**
     * 校验并规范化领取方式：0-中奖即发，1-需手动领取；未传默认 0
     */
    private int normalizeNeedReceive(Integer needReceive) {
        if (Objects.isNull(needReceive)) {
            return 0;
        }
        Condition.checkTrue(needReceive == 0 || needReceive == 1,
                BizErrors.E23050020.errorCode(), "领取方式只能为 0（中奖即发）或 1（手动领取）");
        return needReceive;
    }

    /**
     * 安全读取发放状态值，null 返回 -1
     */
    private int statusValue(Integer status) {
        return Objects.nonNull(status) ? status : -1;
    }

    /**
     * 判断抽中规则是否需要用户手动领取；系统内置谢谢参与兜底规则固定为中奖即发
     */
    private boolean isNeedReceive(AwardRule rule, Map<String, GoodsVO> goodsMap) {
        return Objects.nonNull(rule) && !isFallback(rule, goodsMap)
                && Objects.nonNull(rule.getNeedReceive()) && rule.getNeedReceive() == 1;
    }

    /**
     * 规范化枚举编码为大写，null 原样返回
     */
    private String normalizeCode(String code) {
        return Objects.nonNull(code) ? code.trim().toUpperCase(Locale.ROOT) : null;
    }

    /**
     * 解析发奖来源编码，未传时默认直接奖池发奖；超长拒绝避免数据库写入失败
     */
    private String resolveSourceCode(String sourceCode) {
        if (!StringUtils.hasText(sourceCode)) {
            return AwardConstants.SOURCE_CODE_AWARD;
        }
        String trimmed = sourceCode.trim();
        Condition.checkTrue(trimmed.length() <= AwardConstants.SOURCE_CODE_MAX_LENGTH,
                BizErrors.E23050020.errorCode(), "发奖来源编码长度不能超过 " + AwardConstants.SOURCE_CODE_MAX_LENGTH);
        return trimmed;
    }

    /**
     * 判断规则是否已达到保底抽奖次数；未配置保底时直接返回 true
     */
    private boolean isGuaranteeReached(AwardRule rule, String businessCode, String poolCode, String userId,
                                       Long[] allDraws, Long[] userDraws) {
        GuaranteeScopeEnum scope = GuaranteeScopeEnum.of(rule.getGuaranteeScope());
        Integer guaranteeCount = rule.getGuaranteeCount();
        if (!Objects.nonNull(scope) || !Objects.nonNull(guaranteeCount) || guaranteeCount <= 0) {
            return true;
        }
        long draws;
        if (scope == GuaranteeScopeEnum.ALL) {
            if (!Objects.nonNull(allDraws[0])) {
                allDraws[0] = awardRecordMapper.countDraws(businessCode, poolCode, null, scope.getCode());
            }
            draws = allDraws[0];
        } else {
            if (!Objects.nonNull(userId)) {
                return false;
            }
            if (!Objects.nonNull(userDraws[0])) {
                userDraws[0] = awardRecordMapper.countDraws(businessCode, poolCode, userId, scope.getCode());
            }
            draws = userDraws[0];
        }
        return draws >= guaranteeCount;
    }

    private BigDecimal nonNullProbability(BigDecimal probability) {
        return Objects.nonNull(probability) ? probability : BigDecimal.ZERO;
    }

    /**
     * 解析发奖对应的奖品定义：系统内置「谢谢参与」直接返回固定定义，不查询 pw_goods；
     * 用户道具已禁用或删除时返回 null，由调用方转谢谢参与兜底
     */
    private GoodsVO resolveSendGoods(String businessCode, AwardRule rule, boolean fallback) {
        if (fallback) {
            return systemThanksGoods();
        }
        GoodsVO goods = goodsApi.getByCode(businessCode, rule.getGoodsCode());
        if (Objects.isNull(goods) || !Objects.nonNull(goods.getStatus()) || goods.getStatus() != 1) {
            return null;
        }
        return goods;
    }

    /**
     * 构造系统内置「谢谢参与」兜底奖品定义
     */
    private GoodsVO systemThanksGoods() {
        GoodsVO goods = new GoodsVO();
        goods.setGoodsCode(AwardConstants.SYSTEM_THANKS_GOODS_CODE);
        goods.setGoodsName(AwardConstants.SYSTEM_THANKS_PRIZE_NAME);
        goods.setGoodsType(AwardConstants.SYSTEM_THANKS_GOODS_TYPE);
        goods.setGoodsValue(AwardConstants.SYSTEM_THANKS_SEND_QUANTITY);
        goods.setStatus(1);
        return goods;
    }

    private int resolveSendQuantity(Long goodsValue) {
        if (Objects.isNull(goodsValue) || goodsValue <= 0) {
            return DEFAULT_SEND_QUANTITY;
        }
        return goodsValue > Integer.MAX_VALUE ? Integer.MAX_VALUE : goodsValue.intValue();
    }

    /**
     * 判断规则是否为系统默认的谢谢参与规则（按保留编码或道具类型识别）
     */
    private boolean isFallback(AwardRule rule, Map<String, GoodsVO> goodsMap) {
        return Objects.nonNull(rule) && isFallbackByCode(rule.getGoodsCode(), goodsMap);
    }

    private boolean isFallbackByCode(String goodsCode, Map<String, GoodsVO> goodsMap) {
        // 系统内置兜底规则使用保留编码，不依赖任何道具配置；小写兼容历史示例数据
        if (AwardConstants.SYSTEM_THANKS_GOODS_CODE.equalsIgnoreCase(
                Objects.nonNull(goodsCode) ? goodsCode.trim() : null)) {
            return true;
        }
        GoodsVO goods = Objects.nonNull(goodsCode) ? goodsMap.get(goodsCode) : null;
        return Objects.nonNull(goods) && GoodsTypeEnum.THANKS == goods.getGoodsType();
    }

    private boolean isEnabled(AwardRule rule) {
        return Objects.nonNull(rule.getStatus()) && rule.getStatus() == 1;
    }

    /**
     * 判断规则库存是否足够发放一次（按 goods_value 计算发放数量）
     */
    private boolean hasStock(AwardRule rule, int sendQuantity) {
        return Objects.nonNull(rule.getRemainStock())
                && (rule.getRemainStock() == STOCK_UNLIMITED || rule.getRemainStock() >= sendQuantity);
    }

    /**
     * 尝试获取分布式锁
     */
    private boolean tryLock(String lockKey) {
        return lockService.tryLock(lockKey, LOCK_WAIT_SECONDS, LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * 判断规则在当前用户、当前时间下是否已触达自身配置的数量限制
     */
    private boolean isLimitReached(String businessCode, String poolCode, AwardRule rule,
                                   String userId, LocalDateTime now) {
        LimitScopeEnum scope = LimitScopeEnum.of(rule.getLimitScope());
        LimitPeriodEnum period = LimitPeriodEnum.of(rule.getLimitPeriod());
        Integer limitCount = rule.getLimitCount();
        if (!Objects.nonNull(scope) || !Objects.nonNull(period)
                || !Objects.nonNull(limitCount) || limitCount <= 0) {
            return false;
        }
        long count = awardRecordMapper.countForLimit(businessCode, poolCode, rule.getRuleCode(),
                rule.getGoodsCode(), userId, scope.getCode(), period.startTime(now), period.endTime(now));
        return count >= limitCount;
    }
}
