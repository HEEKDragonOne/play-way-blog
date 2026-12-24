package com.tothefor.marketing.service.impl;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.bo.AwardPoolBO;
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
 * 后台奖池与规则管理服务实现，创建时缺省业务编码回填默认值，更新与操作按实际业务编码执行。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
@RequiredArgsConstructor
public class MarketingAwardServiceImpl implements MarketingAwardService {

    private final AwardApi awardApi;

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
        bo.setBusinessCode(MarketingConstants.defaultBusinessCodeIfBlank(bo.getBusinessCode()));
        return awardApi.createPool(bo);
    }

    @Override
    public AwardPoolVO updatePool(AwardPoolBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        return awardApi.updatePool(bo);
    }

    @Override
    public int changePoolStatus(Long poolId, Integer status) {
        return awardApi.updateStatus(poolId, status);
    }

    @Override
    public boolean deletePool(Long poolId) {
        return awardApi.deletePool(MarketingConstants.DEFAULT_BUSINESS_CODE, poolId);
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
        bo.setBusinessCode(MarketingConstants.defaultBusinessCodeIfBlank(bo.getBusinessCode()));
        bo.setPoolCode(pool.getPoolCode());
        return awardApi.addRule(bo);
    }

    @Override
    public AwardRuleVO updateRule(AwardRuleBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        return awardApi.updateRule(bo);
    }

    @Override
    public void deleteRule(Long ruleId) {
        awardApi.deleteRule(MarketingConstants.DEFAULT_BUSINESS_CODE, ruleId);
    }

    @Override
    public AwardRuleVO tryDraw(Long poolId) {
        AwardPoolVO pool = requireOwnedPool(poolId);
        return awardApi.randomRuleByPoolCode(MarketingConstants.DEFAULT_BUSINESS_CODE, pool.getPoolCode());
    }

    /**
     * 查询奖池并校验其属于当前项目，用于需要 poolCode 的下游调用。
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
}
