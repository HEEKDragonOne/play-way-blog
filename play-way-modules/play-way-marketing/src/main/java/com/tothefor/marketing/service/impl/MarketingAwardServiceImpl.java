package com.tothefor.marketing.service.impl;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.bo.AwardPoolStatusBO;
import com.tothefor.award.bo.AwardRuleBO;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.award.vo.AwardRuleVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.util.Condition;
import com.tothefor.marketing.constant.MarketingConstants;
import com.tothefor.marketing.service.MarketingAwardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 后台奖池与规则管理服务实现，所有对发奖组件的调用均固定传入默认业务编码。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
@RequiredArgsConstructor
public class MarketingAwardServiceImpl implements MarketingAwardService {

    private final AwardApi awardApi;

    @Override
    public List<AwardPoolVO> listPools() {
        return listPools(null, null);
    }

    @Override
    public List<AwardPoolVO> listPools(String keyword, Integer status) {
        return awardApi.listPoolsByCondition(MarketingConstants.DEFAULT_BUSINESS_CODE, keyword, status);
    }

    @Override
    public AwardPoolVO getPool(Long poolId) {
        return requireOwnedPool(poolId);
    }

    @Override
    public AwardPoolVO createPool(AwardPoolBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        bo.setId(null);
        bo.setBusinessCode(MarketingConstants.DEFAULT_BUSINESS_CODE);
        bo.setPoolCode(null);
        return awardApi.createPool(bo);
    }

    @Override
    public AwardPoolVO updatePool(Long poolId, AwardPoolBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        requireOwnedPool(poolId);
        bo.setId(poolId);
        bo.setBusinessCode(MarketingConstants.DEFAULT_BUSINESS_CODE);
        bo.setPoolCode(null);
        return awardApi.updatePool(bo);
    }

    @Override
    public AwardPoolVO changePoolStatus(Long poolId, Integer status) {
        requireOwnedPool(poolId);
        AwardPoolStatusBO bo = new AwardPoolStatusBO();
        bo.setPoolId(poolId);
        bo.setStatus(status);
        return awardApi.changePoolStatus(bo);
    }

    @Override
    public boolean deletePool(Long poolId) {
        requireOwnedPool(poolId);
        return awardApi.deletePool(poolId);
    }

    @Override
    public List<AwardRuleVO> listRules(Long poolId) {
        AwardPoolVO pool = requireOwnedPool(poolId);
        return awardApi.listRulesByPoolCode(MarketingConstants.DEFAULT_BUSINESS_CODE, pool.getPoolCode());
    }

    @Override
    public AwardRuleVO addRule(Long poolId, AwardRuleBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        AwardPoolVO pool = requireOwnedPool(poolId);
        bo.setId(null);
        bo.setBusinessCode(MarketingConstants.DEFAULT_BUSINESS_CODE);
        bo.setPoolCode(pool.getPoolCode());
        bo.setRuleCode(null);
        return awardApi.addRule(bo);
    }

    @Override
    public AwardRuleVO updateRule(Long ruleId, AwardRuleBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        requireOwnedRule(ruleId);
        bo.setId(ruleId);
        bo.setBusinessCode(MarketingConstants.DEFAULT_BUSINESS_CODE);
        bo.setPoolCode(null);
        return awardApi.updateRule(bo);
    }

    @Override
    public void deleteRule(Long ruleId) {
        requireOwnedRule(ruleId);
        awardApi.deleteRule(ruleId);
    }

    @Override
    public AwardRuleVO tryDraw(Long poolId) {
        AwardPoolVO pool = requireOwnedPool(poolId);
        return awardApi.randomRuleByPoolCode(MarketingConstants.DEFAULT_BUSINESS_CODE, pool.getPoolCode());
    }

    /**
     * 校验目标奖池属于当前项目，避免跨业务读取或篡改。
     *
     * @param poolId 奖池主键
     * @return 奖池信息
     */
    private AwardPoolVO requireOwnedPool(Long poolId) {
        Condition.checkNotNull(poolId, BizErrors.E23000005);
        AwardPoolVO vo = awardApi.getPoolById(poolId);
        Condition.checkTrue(Objects.nonNull(vo)
                        && MarketingConstants.DEFAULT_BUSINESS_CODE.equals(vo.getBusinessCode()),
                BizErrors.E23000007);
        return vo;
    }

    /**
     * 校验目标规则属于当前项目下的奖池，避免跨业务读取或篡改。
     *
     * @param ruleId 规则主键
     * @return 规则信息
     */
    private AwardRuleVO requireOwnedRule(Long ruleId) {
        Condition.checkNotNull(ruleId, BizErrors.E23050006);
        AwardRuleVO vo = awardApi.getRuleById(ruleId);
        Condition.checkTrue(Objects.nonNull(vo)
                        && MarketingConstants.DEFAULT_BUSINESS_CODE.equals(vo.getBusinessCode()),
                BizErrors.E23000007);
        requireOwnedPoolByCode(vo.getPoolCode());
        return vo;
    }

    private void requireOwnedPoolByCode(String poolCode) {
        AwardPoolVO pool = awardApi.getPoolByCode(MarketingConstants.DEFAULT_BUSINESS_CODE, poolCode);
        Condition.checkTrue(Objects.nonNull(pool)
                        && MarketingConstants.DEFAULT_BUSINESS_CODE.equals(pool.getBusinessCode()),
                BizErrors.E23000007);
    }
}
