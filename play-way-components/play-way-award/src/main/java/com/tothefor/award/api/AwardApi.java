package com.tothefor.award.api;

import com.tothefor.award.bo.AwardRecordQueryBO;
import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.bo.AwardPoolStatusBO;
import com.tothefor.award.bo.AwardRuleBO;
import com.tothefor.award.bo.AwardSendBO;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.award.vo.AwardRuleOptionVO;
import com.tothefor.award.vo.AwardRuleVO;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.core.entity.PageResult;

import java.util.List;

/**
 * 奖池发奖对外接口：统一按奖池概率发放，不提供指定奖品发放
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface AwardApi {

    /**
     * 创建奖池，poolCode 为空时由后端生成，并自动加入系统默认的谢谢参与兜底规则
     *
     * @param bo 奖池信息
     * @return 创建后的奖池，默认启用
     */
    AwardPoolVO createPool(AwardPoolBO bo);

    /**
     * 更新奖池
     *
     * @param bo 奖池更新信息，id 必填
     * @return 更新后的奖池
     */
    AwardPoolVO updatePool(AwardPoolBO bo);

    /**
     * 按 id 查询奖池
     *
     * @param poolId 奖池 id
     * @return 奖池，不存在时抛异常
     */
    AwardPoolVO getPoolById(Long poolId);

    /**
     * 按编码查询奖池
     *
     * @param businessCode 业务编码
     * @param poolCode    奖池编码
     * @return 奖池，不存在时抛异常
     */
    AwardPoolVO getPoolByCode(String businessCode, String poolCode);

    /**
     * 查询业务下的全部启用奖池
     *
     * @param businessCode 业务编码
     * @return 奖池列表
     */
    List<AwardPoolVO> listPools(String businessCode);

    /**
     * 查询业务下的全部奖池（含已禁用），供后台管理使用
     *
     * @param businessCode 业务编码
     * @return 奖池列表
     */
    List<AwardPoolVO> listAllPools(String businessCode);

    /**
     * 按业务编码、名称/编码关键字与状态筛选奖池
     *
     * @param businessCode 业务编码
     * @param keyword      名称或编码关键字，可为空
     * @param status       状态：1-启用，0-禁用，null-全部
     * @return 奖池列表
     */
    List<AwardPoolVO> listPoolsByCondition(String businessCode, String keyword, Integer status);

    /**
     * 启用或禁用奖池
     *
     * @param bo 状态变更信息
     * @return 状态变更后的奖池
     */
    AwardPoolVO changePoolStatus(AwardPoolStatusBO bo);

    /**
     * 删除奖池，并级联清理该奖池下的全部规则；历史发奖记录保留
     *
     * @param poolId 奖池 id
     * @return 删除成功返回 true
     */
    boolean deletePool(Long poolId);

    /**
     * 给奖池添加奖品规则，校验概率总和不超过 100%，可同时配置数量限制与保底抽奖次数
     *
     * @param bo 奖品规则信息，引用奖品定义 goodsCode
     * @return 添加后的规则
     */
    AwardRuleVO addRule(AwardRuleBO bo);

    /**
     * 更新用户配置的奖品规则
     *
     * @param bo 规则更新信息，id 必填
     * @return 更新后的规则（带动态兜底概率）
     */
    AwardRuleVO updateRule(AwardRuleBO bo);

    /**
     * 删除用户配置的奖品规则，系统兜底规则不可删除
     *
     * @param ruleId 规则 id
     * @return 是否删除成功
     */
    boolean deleteRule(Long ruleId);

    /**
     * 按 id 查询奖池规则
     *
     * @param ruleId 规则 id
     * @return 规则
     */
    AwardRuleVO getRuleById(Long ruleId);

    /**
     * 按业务编码与规则编码查询奖池规则（区分不同业务与奖池规则）
     *
     * @param businessCode 业务编码
     * @param ruleCode     奖池规则编码
     * @return 规则，不存在时返回 null
     */
    AwardRuleVO getRuleByCode(String businessCode, String ruleCode);

    /**
     * 统计业务下引用指定奖品编码的启用规则数量
     *
     * @param businessCode 业务编码
     * @param goodsCode    奖品编码
     * @return 引用数量
     */
    long countRulesByGoodsCode(String businessCode, String goodsCode);

    /**
     * 查询奖池下的全部规则（含谢谢参与兜底项，概率总和恒为 100%）
     *
     * @param businessCode 业务编码
     * @param poolCode    奖池编码
     * @return 规则列表
     */
    List<AwardRuleVO> listRulesByPoolCode(String businessCode, String poolCode);

    /**
     * 从奖池按概率随机抽取一个规则，不扣库存、不发奖
     *
     * @param businessCode 业务编码
     * @param poolCode    奖池编码
     * @return 抽中的规则
     */
    AwardRuleVO randomRuleByPoolCode(String businessCode, String poolCode);

    /**
     * 按奖池发奖，抽中的奖品不可发时由谢谢参与兜底
     *
     * @param bo 发奖参数，poolCode 指定奖池；sourceCode 可指定发起发奖的组件编码，未传默认 AWARD
     * @return 发奖记录
     */
    AwardRecordVO sendByPool(AwardSendBO bo);

    /**
     * 扣减规则库存，库存为 -1 时视为无限、直接成功
     *
     * @param ruleId 规则 id
     * @param count  扣减数量，必须大于 0
     * @return 扣减是否成功，库存不足时返回 false
     */
    boolean decreaseStock(Long ruleId, int count);

    /**
     * 判断规则库存是否充足
     *
     * @param ruleId 规则 id
     * @param count  需要的数量，必须大于 0
     * @return 库存充足返回 true
     */
    boolean isStockAvailable(Long ruleId, int count);

    /**
     * 查询用户的发奖记录
     *
     * @param businessCode 业务编码
     * @param userId      用户 id
     * @return 发奖记录列表
     */
    List<AwardRecordVO> getUserPrizeRecords(String businessCode, String userId);

    /**
     * 回滚发奖记录，恢复库存并更新记录状态为发放失败
     *
     * @param recordId 发奖记录 id
     * @param reason   回滚原因
     * @return 回滚是否成功，记录不存在时抛异常
     */
    boolean rollbackSendPrize(Long recordId, String reason);

    /**
     * 用户手动领取已中奖待发放的奖品（0 → 1）
     *
     * @param businessCode 业务编码
     * @param userId       用户 id
     * @param recordId     发奖记录 id
     * @return 更新后的发奖记录
     */
    AwardRecordVO receivePrize(String businessCode, String userId, Long recordId);

    /**
     * 补发发放失败的记录（2 → 3），重新扣减库存
     *
     * @param businessCode 业务编码
     * @param recordId     发奖记录 id
     * @return 更新后的发奖记录
     */
    AwardRecordVO resendPrize(String businessCode, Long recordId);

    /**
     * 按关键字远程搜索可作为升级奖励的奖池规则，仅返回启用奖池下的启用用户规则（排除系统兜底）
     *
     * @param businessCode 业务编码
     * @param keyword      奖池名 / 道具名 / 规则编码 / 道具编码关键字，可为空
     * @param limit        最多返回条数，小于 1 时用默认值（10），超过上限时按上限截断
     * @return 规则候选项列表
     */
    List<AwardRuleOptionVO> searchRuleOptions(String businessCode, String keyword, int limit);

    /**
     * 管理端分页查询发奖记录
     *
     * @param query 查询条件，businessCode 必填
     * @return 发奖记录分页结果
     */
    PageResult<AwardRecordVO> pageRecords(AwardRecordQueryBO query);

    /**
     * 按 id 查询发奖记录
     *
     * @param recordId 发奖记录 id
     * @return 发奖记录，不存在时抛异常
     */
    AwardRecordVO getRecordById(Long recordId);
}
