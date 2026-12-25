package com.tothefor.goods.api;

import com.tothefor.goods.bo.GoodsBO;
import com.tothefor.goods.bo.GoodsRecordBO;
import com.tothefor.goods.service.GoodsRecordService;
import com.tothefor.goods.service.GoodsService;
import com.tothefor.goods.vo.GoodsIssueStatsVO;
import com.tothefor.goods.vo.GoodsRecordVO;
import com.tothefor.goods.vo.GoodsVO;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;

/** 奖品对外 API 默认实现 */
@Service
public class GoodsApiImpl implements GoodsApi {

    @Resource
    private GoodsService goodsService;

    @Resource
    private GoodsRecordService goodsRecordService;

    @Override
    public GoodsVO createGoods(GoodsBO bo) {
        return goodsService.createGoods(bo);
    }

    @Override
    public GoodsVO getById(Long goodsId) {
        return goodsService.getById(goodsId);
    }

    @Override
    public int updateGoods(GoodsBO bo) {
        return goodsService.updateGoods(bo);
    }

    @Override
    public GoodsVO getByCode(String businessCode, String goodsCode) {
        return goodsService.getByCode(businessCode, goodsCode);
    }

    @Override
    public List<GoodsVO> listAllByBusinessCode(String businessCode) {
        return goodsService.listAllByBusinessCode(businessCode);
    }

    @Override
    public List<GoodsVO> listGoodsByCondition(String businessCode, String keyword, Integer status) {
        return goodsService.listGoodsByCondition(businessCode, keyword, status);
    }

    @Override
    public int updateStatus(Long id, Integer status) {
        return goodsService.updateStatus(id, status);
    }

    @Override
    public void deleteById(Long goodsId) {
        goodsService.deleteById(goodsId);
    }

    @Override
    public int createRecord(GoodsRecordBO bo) {
        return goodsRecordService.createRecord(bo);
    }

    @Override
    public List<GoodsRecordVO> listRecords(String businessCode, String goodsCode, String userId,
                                           String changeType, Integer limit) {
        return goodsRecordService.listRecords(businessCode, goodsCode, userId, changeType, limit);
    }

    @Override
    public List<GoodsIssueStatsVO> getIssueStats(String businessCode) {
        return goodsRecordService.getIssueStats(businessCode);
    }
}
