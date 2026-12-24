package com.tothefor.marketing.service;

import com.tothefor.goods.bo.GoodsBO;
import com.tothefor.goods.bo.GoodsRecordBO;
import com.tothefor.goods.vo.GoodsIssueStatsVO;
import com.tothefor.goods.vo.GoodsRecordVO;
import com.tothefor.goods.vo.GoodsVO;

import java.util.List;

/**
 * 后台道具管理服务：统一以默认业务编码调用道具组件，屏蔽业务编码细节并做归属隔离。
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface MarketingGoodsService {

    /**
     * 查询当前项目下的全部道具（含已禁用）。
     *
     * @return 道具列表
     */
    List<GoodsVO> listGoods();

    /**
     * 按名称/编码/描述关键字与状态查询当前项目下的道具
     *
     * @param keyword 关键字，可为空
     * @param status  状态：1-启用，0-禁用，null-全部
     * @return 道具列表
     */
    List<GoodsVO> listGoods(String keyword, Integer status);

    /**
     * 按主键查询当前项目下的道具。
     *
     * @param id 道具主键
     * @return 道具信息
     */
    GoodsVO getGoods(Long id);

    /**
     * 新增道具，业务编码由后端固定为默认业务编码。
     *
     * @param bo 道具入参
     * @return 创建后的道具
     */
    GoodsVO createGoods(GoodsBO bo);

    /**
     * 更新当前项目下的道具，业务编码与道具编码不允许被覆盖。
     *
     * @param id 道具主键
     * @param bo 道具入参
     * @return 更新后的道具
     */
    GoodsVO updateGoods(Long id, GoodsBO bo);

    /**
     * 启用或禁用当前项目下的道具。
     *
     * @param id     道具主键
     * @param status 目标状态：1-启用，0-禁用
     * @return 状态变更后的道具
     */
    GoodsVO changeStatus(Long id, Integer status);

    /**
     * 删除当前项目下的道具。
     *
     * @param id 道具主键
     */
    void deleteGoods(Long id);

    /**
     * 查询当前项目下各道具的发放与消耗统计。
     *
     * @return 道具统计列表
     */
    List<GoodsIssueStatsVO> getIssueStats();

    /**
     * 查询当前项目下的道具获取/消耗记录。
     *
     * @param goodsCode  奖品编码，可选
     * @param userId     用户ID，可选
     * @param changeType 变动类型 ACQUIRE/CONSUME，可选
     * @param limit      最大条数，可选
     * @return 记录列表
     */
    List<GoodsRecordVO> listRecords(String goodsCode, String userId, String changeType, Integer limit);

    /**
     * 登记当前项目的道具获取/消耗记录。
     *
     * @param bo 记录入参，业务编码由服务端固定
     * @return 创建后的记录
     */
    GoodsRecordVO createRecord(GoodsRecordBO bo);
}
