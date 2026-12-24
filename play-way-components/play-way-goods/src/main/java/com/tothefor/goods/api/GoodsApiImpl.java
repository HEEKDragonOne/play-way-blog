package com.tothefor.goods.api;

import com.tothefor.goods.bo.GoodsBO;
import com.tothefor.goods.bo.GoodsRecordBO;
import com.tothefor.goods.bo.GoodsStatusBO;
import com.tothefor.goods.service.GoodsRecordService;
import com.tothefor.goods.service.GoodsService;
import com.tothefor.goods.vo.GoodsIssueStatsVO;
import com.tothefor.goods.vo.GoodsRecordVO;
import com.tothefor.goods.vo.GoodsVO;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.List;

/**
 * 奖品对外 API 默认实现，将接口调用委托给奖品服务。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
public class GoodsApiImpl implements GoodsApi {

    /** 奖品定义服务 */
    @Resource
    private GoodsService goodsService;

    /** 道具获取/消耗记录服务 */
    @Resource
    private GoodsRecordService goodsRecordService;

    /**
     * 创建奖品定义。
     *
     * @param bo 奖品定义信息，businessCode 必填，goodsCode 由后端生成
     * @return 创建后的奖品定义，含自增 id（发奖组件通过该 id 引用）
     */
    @Override
    public GoodsVO createGoods(GoodsBO bo) {
        return goodsService.createGoods(bo);
    }

    /**
     * 按表主键 pw_goods.id 查询奖品定义。
     *
     * @param goodsId 奖品定义主键（pw_goods.id），不是奖品编码，不能为空
     * @return 奖品定义，不存在时抛异常
     */
    @Override
    public GoodsVO getById(Long goodsId) {
        return goodsService.getById(goodsId);
    }

    /**
     * 按 id 更新奖品定义。
     *
     * @param bo 奖品更新信息，businessCode 指定所属业务，id 指定要更新的奖品主键
     * @return 更新后的奖品定义
     */
    @Override
    public GoodsVO updateGoods(GoodsBO bo) {
        return goodsService.updateGoods(bo);
    }


    /**
     * 查询指定业务下的启用奖品。
     *
     * @param businessCode 业务编码，必填
     * @return 奖品定义列表，无数据时返回空列表
     */
    @Override
    public List<GoodsVO> listByBusinessCode(String businessCode) {
        return goodsService.listByBusinessCode(businessCode);
    }

    /**
     * 按业务编码与奖品编码查询奖品定义，仅匹配当前业务；编码为 goods_code，不是表主键 id。
     *
     * @param businessCode 业务编码，必填
     * @param goodsCode  奖品编码（goods_code），不是奖品主键
     * @return 奖品定义，不存在时返回 null
     */
    @Override
    public GoodsVO getByCode(String businessCode, String goodsCode) {
        return goodsService.getByCode(businessCode, goodsCode);
    }

    /**
     * 查询指定业务下的全部奖品定义（含已禁用），供后台管理使用。
     *
     * @param businessCode 业务编码，必填，不能为空
     * @return 奖品定义列表，无数据时返回空列表
     */
    @Override
    public List<GoodsVO> listAllByBusinessCode(String businessCode) {
        return goodsService.listAllByBusinessCode(businessCode);
    }

    @Override
    public List<GoodsVO> listGoodsByCondition(String businessCode, String keyword, Integer status) {
        return goodsService.listGoodsByCondition(businessCode, keyword, status);
    }

    /**
     * 启用或禁用奖品定义。
     *
     * @param bo 状态变更信息，含 id 与目标状态（1-启用，0-禁用），可传 businessCode 限定业务归属
     * @return 状态变更后的奖品定义
     */
    @Override
    public GoodsVO changeStatus(GoodsStatusBO bo) {
        return goodsService.changeStatus(bo);
    }

    /**
     * 按业务编码与主键删除奖品定义，避免跨业务误删。
     *
     * @param businessCode 业务编码，必填，不能为空
     * @param goodsId     奖品定义主键（pw_goods.id）
     */
    @Override
    public void deleteByBusinessCodeAndId(String businessCode, Long goodsId) {
        goodsService.deleteByBusinessCodeAndId(businessCode, goodsId);
    }

    @Override
    public GoodsRecordVO createRecord(GoodsRecordBO bo) {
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
