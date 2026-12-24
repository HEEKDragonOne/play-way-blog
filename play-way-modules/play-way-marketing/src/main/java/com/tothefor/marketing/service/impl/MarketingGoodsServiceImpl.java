package com.tothefor.marketing.service.impl;

import com.tothefor.award.api.AwardApi;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.util.Condition;
import com.tothefor.goods.api.GoodsApi;
import com.tothefor.goods.bo.GoodsBO;
import com.tothefor.goods.bo.GoodsRecordBO;
import com.tothefor.goods.bo.GoodsStatusBO;
import com.tothefor.goods.vo.GoodsIssueStatsVO;
import com.tothefor.goods.vo.GoodsRecordVO;
import com.tothefor.goods.vo.GoodsVO;
import com.tothefor.marketing.constant.MarketingConstants;
import com.tothefor.marketing.service.MarketingGoodsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 后台道具管理服务实现，所有对道具组件的调用均固定传入默认业务编码。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
@RequiredArgsConstructor
public class MarketingGoodsServiceImpl implements MarketingGoodsService {

    private final GoodsApi goodsApi;
    private final AwardApi awardApi;

    @Override
    public List<GoodsVO> listGoods() {
        return listGoods(null, null);
    }

    @Override
    public List<GoodsVO> listGoods(String keyword, Integer status) {
        return goodsApi.listGoodsByCondition(MarketingConstants.DEFAULT_BUSINESS_CODE, keyword, status);
    }

    @Override
    public GoodsVO getGoods(Long id) {
        return requireOwnedGoods(id);
    }

    @Override
    public GoodsVO createGoods(GoodsBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        bo.setBusinessCode(MarketingConstants.DEFAULT_BUSINESS_CODE);
        bo.setId(null);
        bo.setGoodsCode(null);
        return goodsApi.createGoods(bo);
    }

    @Override
    public GoodsVO updateGoods(Long id, GoodsBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        requireOwnedGoods(id);
        bo.setId(id);
        bo.setBusinessCode(MarketingConstants.DEFAULT_BUSINESS_CODE);
        bo.setGoodsCode(null);
        return goodsApi.updateGoods(bo);
    }

    @Override
    public GoodsVO changeStatus(Long id, Integer status) {
        Condition.checkNotNull(id, BizErrors.E23000005);
        GoodsStatusBO bo = new GoodsStatusBO();
        bo.setBusinessCode(MarketingConstants.DEFAULT_BUSINESS_CODE);
        bo.setId(id);
        bo.setStatus(status);
        return goodsApi.changeStatus(bo);
    }

    @Override
    public void deleteGoods(Long id) {
        GoodsVO goods = requireOwnedGoods(id);
        long refCount = awardApi.countRulesByGoodsCode(MarketingConstants.DEFAULT_BUSINESS_CODE, goods.getGoodsCode());
        Condition.checkTrue(refCount == 0,
                BizErrors.E23050020.errorCode(), "该道具已被 " + refCount + " 条奖池规则引用，请先移除相关规则");
        goodsApi.deleteByBusinessCodeAndId(MarketingConstants.DEFAULT_BUSINESS_CODE, id);
    }

    /**
     * 校验目标道具属于当前项目，避免跨业务读取或篡改。
     *
     * @param id 道具主键
     * @return 道具信息
     */
    private GoodsVO requireOwnedGoods(Long id) {
        Condition.checkNotNull(id, BizErrors.E23000005);
        GoodsVO vo = goodsApi.getById(id);
        Condition.checkTrue(MarketingConstants.DEFAULT_BUSINESS_CODE.equals(vo.getBusinessCode()),
                BizErrors.E23000007);
        return vo;
    }

    @Override
    public List<GoodsIssueStatsVO> getIssueStats() {
        return goodsApi.getIssueStats(MarketingConstants.DEFAULT_BUSINESS_CODE);
    }

    @Override
    public List<GoodsRecordVO> listRecords(String goodsCode, String userId, String changeType, Integer limit) {
        return goodsApi.listRecords(MarketingConstants.DEFAULT_BUSINESS_CODE, goodsCode, userId, changeType, limit);
    }

    @Override
    public GoodsRecordVO createRecord(GoodsRecordBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        bo.setBusinessCode(MarketingConstants.DEFAULT_BUSINESS_CODE);
        return goodsApi.createRecord(bo);
    }
}
