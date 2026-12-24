package com.tothefor.goods.service;

import com.tothefor.goods.bo.GoodsRecordBO;
import com.tothefor.goods.vo.GoodsIssueStatsVO;
import com.tothefor.goods.vo.GoodsRecordVO;

import java.util.List;

/**
 * 道具获取/消耗记录服务，负责单表流水登记、查询与发放统计。
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface GoodsRecordService {

    /**
     * 登记道具获取/消耗记录，校验奖品编码是否存在。
     *
     * @param bo 记录入参，businessCode、goodsCode、userId、changeType、quantity、source 必填
     * @return 创建后的记录
     */
    GoodsRecordVO createRecord(GoodsRecordBO bo);

    /**
     * 查询道具获取/消耗记录，按创建时间倒序，限制最大返回条数避免大表全量拉取。
     *
     * @param businessCode 业务编码，必填
     * @param goodsCode    奖品编码，可选
     * @param userId       用户ID，可选
     * @param changeType   变动类型 ACQUIRE/CONSUME，可选
     * @param limit        最大条数，允许范围 1~500，为空默认 100
     * @return 记录列表
     */
    List<GoodsRecordVO> listRecords(String businessCode, String goodsCode, String userId,
                                    String changeType, Integer limit);

    /**
     * 按奖品编码汇总发放（获取）与消耗数量，包含当前业务下所有奖品（无记录字段为 0）。
     *
     * @param businessCode 业务编码，必填
     * @return 奖品统计列表
     */
    List<GoodsIssueStatsVO> getIssueStats(String businessCode);
}
