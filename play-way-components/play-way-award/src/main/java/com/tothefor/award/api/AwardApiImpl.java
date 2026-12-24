package com.tothefor.award.api;

import com.tothefor.award.bo.AwardRecordQueryBO;
import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.bo.AwardPoolStatusBO;
import com.tothefor.award.bo.AwardRuleBO;
import com.tothefor.award.bo.AwardSendBO;
import com.tothefor.core.entity.PageResult;
import com.tothefor.award.service.AwardPoolService;
import com.tothefor.award.service.AwardRuleService;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.award.vo.AwardRuleOptionVO;
import com.tothefor.award.vo.AwardRuleVO;
import com.tothefor.award.vo.AwardRecordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 奖池发奖模块对外统一入口实现，将各操作委派给对应的 Service
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
@RequiredArgsConstructor
public class AwardApiImpl implements AwardApi {

    /** 奖池服务 */
    private final AwardPoolService awardPoolService;
    /** 奖池规则与发奖服务 */
    private final AwardRuleService awardRuleService;

    @Override
    public AwardPoolVO createPool(AwardPoolBO bo) {
        return awardPoolService.createPool(bo);
    }

    @Override
    public AwardPoolVO updatePool(AwardPoolBO bo) {
        return awardPoolService.updatePool(bo);
    }

    @Override
    public AwardPoolVO getPoolById(Long poolId) {
        return awardPoolService.getById(poolId);
    }

    @Override
    public AwardPoolVO getPoolByCode(String businessCode, String poolCode) {
        return awardPoolService.getByCode(businessCode, poolCode);
    }

    @Override
    public List<AwardPoolVO> listPools(String businessCode) {
        return awardPoolService.listByBusinessCode(businessCode);
    }

    @Override
    public List<AwardPoolVO> listAllPools(String businessCode) {
        return awardPoolService.listAllByBusinessCode(businessCode);
    }

    @Override
    public List<AwardPoolVO> listPoolsByCondition(String businessCode, String keyword, Integer status) {
        return awardPoolService.listPoolsByCondition(businessCode, keyword, status);
    }

    @Override
    public AwardPoolVO changePoolStatus(AwardPoolStatusBO bo) {
        return awardPoolService.changeStatus(bo);
    }

    @Override
    public boolean deletePool(Long poolId) {
        return awardPoolService.deletePool(poolId);
    }

    @Override
    public AwardRuleVO addRule(AwardRuleBO bo) {
        return awardRuleService.addRule(bo);
    }

    @Override
    public AwardRuleVO updateRule(AwardRuleBO bo) {
        return awardRuleService.updateRule(bo);
    }

    @Override
    public boolean deleteRule(Long ruleId) {
        return awardRuleService.deleteRule(ruleId);
    }

    @Override
    public AwardRuleVO getRuleById(Long ruleId) {
        return awardRuleService.getRuleById(ruleId);
    }

    @Override
    public AwardRuleVO getRuleByCode(String businessCode, String ruleCode) {
        return awardRuleService.getRuleByCode(businessCode, ruleCode);
    }

    @Override
    public long countRulesByGoodsCode(String businessCode, String goodsCode) {
        return awardRuleService.countRulesByGoodsCode(businessCode, goodsCode);
    }

    @Override
    public List<AwardRuleVO> listRulesByPoolCode(String businessCode, String poolCode) {
        return awardRuleService.getRulesByPoolCode(businessCode, poolCode);
    }

    @Override
    public AwardRuleVO randomRuleByPoolCode(String businessCode, String poolCode) {
        return awardRuleService.randomRuleByPoolCode(businessCode, poolCode);
    }

    @Override
    public AwardRecordVO sendByPool(AwardSendBO bo) {
        return awardRuleService.sendByPool(bo);
    }

    @Override
    public boolean decreaseStock(Long ruleId, int count) {
        return awardRuleService.decreaseStock(ruleId, count);
    }

    @Override
    public boolean isStockAvailable(Long ruleId, int count) {
        return awardRuleService.isStockAvailable(ruleId, count);
    }

    @Override
    public List<AwardRecordVO> getUserPrizeRecords(String businessCode, String userId) {
        return awardRuleService.getUserPrizeRecords(businessCode, userId);
    }

    @Override
    public boolean rollbackSendPrize(Long recordId, String reason) {
        return awardRuleService.rollbackSendPrize(recordId, reason);
    }

    @Override
    public AwardRecordVO receivePrize(String businessCode, String userId, Long recordId) {
        return awardRuleService.receivePrize(businessCode, userId, recordId);
    }

    @Override
    public AwardRecordVO resendPrize(String businessCode, Long recordId) {
        return awardRuleService.resendPrize(businessCode, recordId);
    }

    @Override
    public List<AwardRuleOptionVO> searchRuleOptions(String businessCode, String keyword, int limit) {
        return awardRuleService.searchRuleOptions(businessCode, keyword, limit);
    }

    @Override
    public PageResult<AwardRecordVO> pageRecords(AwardRecordQueryBO query) {
        return awardRuleService.pageRecords(query);
    }

    @Override
    public AwardRecordVO getRecordById(Long recordId) {
        return awardRuleService.getRecordById(recordId);
    }
}
