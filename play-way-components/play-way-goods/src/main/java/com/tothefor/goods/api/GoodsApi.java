package com.tothefor.goods.api;

import com.tothefor.goods.bo.GoodsBO;
import com.tothefor.goods.bo.GoodsRecordBO;
import com.tothefor.goods.bo.GoodsStatusBO;
import com.tothefor.goods.vo.GoodsIssueStatsVO;
import com.tothefor.goods.vo.GoodsRecordVO;
import com.tothefor.goods.vo.GoodsVO;

import java.util.List;

/**
 * 奖品定义对外 API，提供奖品定义的创建、更新、查询与启用/禁用能力。
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface GoodsApi {

    /**
     * 创建奖品定义。
     *
     * @param bo 奖品定义信息，businessCode 必填，goodsCode 由后端生成
     * @return 创建后的奖品定义，含自增 id（发奖组件通过该 id 引用）
     */
    GoodsVO createGoods(GoodsBO bo);

    /**
     * 按表主键 pw_goods.id 查询奖品定义。
     *
     * @param goodsId 奖品定义主键（pw_goods.id），不是奖品编码，不能为空
     * @return 奖品定义，不存在时抛异常
     */
    GoodsVO getById(Long goodsId);

    /**
     * 按 id 更新奖品定义。
     *
     * @param bo 奖品更新信息，businessCode 指定所属业务，id 指定要更新的奖品主键
     * @return 更新后的奖品定义
     */
    GoodsVO updateGoods(GoodsBO bo);

    /**
     * 查询指定业务下的启用奖品。
     *
     * @param businessCode 业务编码，必填
     * @return 奖品定义列表，无数据时返回空列表
     */
    List<GoodsVO> listByBusinessCode(String businessCode);

    /**
     * 按业务编码与奖品编码查询奖品定义，仅匹配当前业务；编码为 goods_code，不是表主键 id。
     *
     * @param businessCode 业务编码，必填
     * @param goodsCode  奖品编码（goods_code），不是奖品主键
     * @return 奖品定义，不存在时返回 null
     */
    GoodsVO getByCode(String businessCode, String goodsCode);

    /**
     * 查询指定业务下的全部奖品定义（含已禁用），供后台管理使用。
     *
     * @param businessCode 业务编码，必填，不能为空
     * @return 奖品定义列表，无数据时返回空列表
     */
    List<GoodsVO> listAllByBusinessCode(String businessCode);

    /**
     * 按业务编码、名称/编码/描述关键字与状态筛选奖品定义，供后台管理使用。
     *
     * @param businessCode 业务编码，必填
     * @param keyword      名称/编码/描述关键字，可为空
     * @param status       状态：1-启用，0-禁用，null-全部
     * @return 奖品定义列表
     */
    List<GoodsVO> listGoodsByCondition(String businessCode, String keyword, Integer status);

    /**
     * 启用或禁用奖品定义。
     *
     * @param bo 状态变更信息，含 id 与目标状态（1-启用，0-禁用），可传 businessCode 限定业务归属
     * @return 状态变更后的奖品定义
     */
    GoodsVO changeStatus(GoodsStatusBO bo);

    /**
     * 按业务编码与主键删除奖品定义，避免跨业务误删。
     *
     * @param businessCode 业务编码，必填，不能为空
     * @param goodsId     奖品定义主键（pw_goods.id）
     */
    void deleteByBusinessCodeAndId(String businessCode, Long goodsId);

    /**
     * 登记道具获取/消耗记录。
     *
     * @param bo 记录入参，businessCode、goodsCode、userId、changeType、quantity、source 必填
     * @return 创建后的记录
     */
    GoodsRecordVO createRecord(GoodsRecordBO bo);

    /**
     * 查询道具获取/消耗记录。
     *
     * @param businessCode 业务编码
     * @param goodsCode    奖品编码，可选
     * @param userId       用户ID，可选
     * @param changeType   变动类型 ACQUIRE/CONSUME，可选
     * @param limit        最大条数，可选
     * @return 记录列表
     */
    List<GoodsRecordVO> listRecords(String businessCode, String goodsCode, String userId,
                                    String changeType, Integer limit);

    /**
     * 按奖品编码汇总发放（获取）与消耗数量。
     *
     * @param businessCode 业务编码
     * @return 统计列表
     */
    List<GoodsIssueStatsVO> getIssueStats(String businessCode);
}
