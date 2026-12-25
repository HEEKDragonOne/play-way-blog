package com.tothefor.award.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.constant.AwardConstants;
import com.tothefor.award.entity.AwardPool;
import com.tothefor.award.entity.AwardRule;
import com.tothefor.award.mapper.AwardPoolMapper;
import com.tothefor.award.mapper.AwardRuleMapper;
import com.tothefor.award.service.AwardPoolService;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.util.BizCodeUtils;
import com.tothefor.core.util.Condition;
import com.tothefor.core.util.MapstructUtils;
import com.tothefor.transaction.api.TransactionApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** 奖池服务实现 */
@Service
@RequiredArgsConstructor
public class AwardPoolServiceImpl implements AwardPoolService {

    /** 无限库存哨兵值 */
    private static final int STOCK_UNLIMITED = -1;

    private final AwardPoolMapper awardPoolMapper;
    private final AwardRuleMapper awardRuleMapper;
    private final TransactionApi transactionApi;

    @Override
    public AwardPoolVO createPool(AwardPoolBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        validateTimeRange(bo.getStartTime(), bo.getEndTime());

        String poolCode = BizCodeUtils.poolCode();
        if (Objects.nonNull(awardPoolMapper.selectByCode(bo.getBusinessCode(), poolCode))) {
            throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "奖池编码已存在");
        }

        LocalDateTime now = LocalDateTime.now();
        AwardPool entity = MapstructUtils.convert(bo, AwardPool.class);
        entity.setPoolCode(poolCode);
        entity.setStatus(Objects.nonNull(bo.getStatus()) ? bo.getStatus() : 1);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        transactionApi.execute(status -> {
            if (awardPoolMapper.insert(entity) <= 0) {
                throw new BizRuntimeException(BizErrors.E23000010);
            }
            insertThanksRule(entity.getBusinessCode(), poolCode, now);
            return null;
        });
        return MapstructUtils.convert(entity, AwardPoolVO.class);
    }

    @Override
    public int updatePool(AwardPoolBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotNull(bo.getId(), BizErrors.E23000005);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        Condition.checkNotBlank(bo.getPoolCode(), BizErrors.E23000003.errorCode(), "奖池编码不能为空");
        if (Objects.nonNull(bo.getStatus())) {
            Condition.checkTrue(bo.getStatus() == 0 || bo.getStatus() == 1,
                    BizErrors.E23050015.errorCode(), "奖池状态只能为 0 或 1");
        }
        validateTimeRange(bo.getStartTime(), bo.getEndTime());
        LambdaUpdateWrapper<AwardPool> update = Wrappers.lambdaUpdate(AwardPool.class)
                .set(AwardPool::getPoolName, bo.getPoolName())
                .set(AwardPool::getStartTime, bo.getStartTime())
                .set(AwardPool::getEndTime, bo.getEndTime())
                .set(AwardPool::getUpdateTime, LocalDateTime.now())
                .eq(AwardPool::getId, bo.getId());
        if (Objects.nonNull(bo.getStatus())) {
            update.set(AwardPool::getStatus, bo.getStatus());
        }
        return awardPoolMapper.update(null, update);
    }

    @Override
    public AwardPoolVO getById(Long poolId) {
        return MapstructUtils.convert(getEntityById(poolId), AwardPoolVO.class);
    }

    @Override
    public AwardPoolVO getByCode(String businessCode, String poolCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(poolCode, BizErrors.E23000003);
        AwardPool pool = awardPoolMapper.selectByCode(businessCode, poolCode);
        if (!Objects.nonNull(pool)) {
            throw new BizRuntimeException(BizErrors.E23050014.errorCode(), "奖池不存在: " + poolCode);
        }
        return MapstructUtils.convert(pool, AwardPoolVO.class);
    }

    @Override
    public List<AwardPoolVO> listPoolsByCondition(String businessCode, String keyword, Integer status) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        String safeKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return MapstructUtils.convert(awardPoolMapper.selectPoolsByCondition(businessCode, safeKeyword, status),
                AwardPoolVO.class);
    }

    @Override
    public int updateStatus(Long id, Integer status) {
        Condition.checkNotNull(id, BizErrors.E23000005);
        Condition.checkTrue(Objects.nonNull(status) && (status == 0 || status == 1),
                BizErrors.E23050015.errorCode(), "奖池状态只能为 0 或 1");
        return awardPoolMapper.update(null, Wrappers.lambdaUpdate(AwardPool.class)
                .set(AwardPool::getStatus, status)
                .set(AwardPool::getUpdateTime, LocalDateTime.now())
                .eq(AwardPool::getId, id));
    }

    /**
     * 写入系统内置「谢谢参与」兜底规则：使用保留编码，不依赖 pw_goods 中的任何道具配置
     *
     * @param businessCode 业务编码
     * @param poolCode     奖池编码
     * @param now          当前时间
     */
    private void insertThanksRule(String businessCode, String poolCode, LocalDateTime now) {
        AwardRule rule = new AwardRule();
        rule.setBusinessCode(businessCode);
        rule.setPoolCode(poolCode);
        rule.setRuleCode(BizCodeUtils.ruleCode());
        rule.setGoodsCode(AwardConstants.SYSTEM_THANKS_GOODS_CODE);
        rule.setProbability(BigDecimal.ZERO.setScale(2));
        rule.setStock(STOCK_UNLIMITED);
        rule.setRemainStock(STOCK_UNLIMITED);
        rule.setStatus(1);
        rule.setCreateTime(now);
        rule.setUpdateTime(now);
        awardRuleMapper.insert(rule);
    }

    @Override
    public boolean deletePool(Long poolId) {
        AwardPool exist = getEntityById(poolId);
        return transactionApi.execute(status -> {
            awardRuleMapper.deleteByPoolCode(exist.getBusinessCode(), exist.getPoolCode());
            return awardPoolMapper.deleteById(exist.getId()) > 0;
        });
    }

    /** 校验奖池有效期：两端都有值时开始时间必须早于结束时间 */
    private void validateTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if (Objects.nonNull(startTime) && Objects.nonNull(endTime) && !startTime.isBefore(endTime)) {
            throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "结束时间必须晚于开始时间");
        }
    }

    /**
     * 按 id 取奖池实体
     *
     * @param poolId 奖池 id
     */
    private AwardPool getEntityById(Long poolId) {
        Condition.checkNotNull(poolId, BizErrors.E23000005);
        AwardPool pool = awardPoolMapper.selectById(poolId);
        if (!Objects.nonNull(pool)) {
            throw new BizRuntimeException(BizErrors.E23050014.errorCode(), "奖池不存在: " + poolId);
        }
        return pool;
    }
}
