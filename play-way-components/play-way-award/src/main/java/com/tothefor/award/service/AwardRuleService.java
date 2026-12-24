package com.tothefor.award.service;

import com.tothefor.award.bo.AwardRecordQueryBO;
import com.tothefor.award.bo.AwardRuleBO;
import com.tothefor.award.bo.AwardSendBO;
import com.tothefor.core.entity.PageResult;
import com.tothefor.award.vo.AwardRuleOptionVO;
import com.tothefor.award.vo.AwardRuleVO;
import com.tothefor.award.vo.AwardRecordVO;

import java.util.List;

/**
 * 奖池规则与发奖服务
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface AwardRuleService {

    /**
     * 按 id 查询奖池规则
     *
     * @param ruleId 规则 id
     * @return 规则
     */
    AwardRuleVO getRuleById(Long ruleId);

    /**
     * 按业务编码与规则编码查询奖池规则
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
     * 查询业务下的启用规则
     *
     * @param businessCode 业务编码
     * @return 规则列表
     */
    List<AwardRuleVO> getRuleList(String businessCode);

    /**
     * 查询奖池下的全部规则，兜底规则的 probability 为动态计算的剩余概率
     *
     * @param businessCode 业务编码
     * @param poolCode    奖池编码
     * @return 规则列表（含谢谢参与兜底项），概率总和恒为 100%
     */
    List<AwardRuleVO> getRulesByPoolCode(String businessCode, String poolCode);

    /**
     * 给奖池添加奖品规则，校验奖品存在、非 THANKS 类型、数量限制与保底次数合法且奖池概率总和不超过 100%
     *
     * @param bo 规则信息，businessCode、poolCode、goodsCode、probability 必填，限制与保底字段可选
     * @return 添加后的规则
     */
    AwardRuleVO addRule(AwardRuleBO bo);

    /**
     * 更新用户配置的奖品规则（概率、状态、数量限制、保底抽奖次数），不允许修改系统兜底规则
     *
     * @param bo 规则更新信息，id 必填
     * @return 更新后的规则
     */
    AwardRuleVO updateRule(AwardRuleBO bo);

    /**
     * 删除用户配置的奖品规则，不允许删除系统兜底规则
     *
     * @param ruleId 规则 id
     * @return 是否删除成功
     */
    boolean deleteRule(Long ruleId);

    /**
     * 从奖池按概率抽取一条规则，不扣库存、不发奖
     *
     * @param businessCode 业务编码
     * @param poolCode    奖池编码
     * @return 抽中的规则，奖池无可用规则时抛异常
     */
    AwardRuleVO randomRuleByPoolCode(String businessCode, String poolCode);

    /**
     * 按奖池发奖：校验奖池有效期与状态，按概率抽取；抽中的奖品库存不足或触达限制时由谢谢参与兜底
     *
     * @param bo 发奖参数，businessCode、poolCode、userId 必填；sourceCode 可指定发起发奖的组件编码，未传默认 AWARD
     * @return 发奖记录
     */
    AwardRecordVO sendByPool(AwardSendBO bo);

    /**
     * 扣减规则库存，无限库存（-1）直接视为成功
     *
     * @param ruleId 规则 id
     * @param count  扣减数量，必须大于 0
     * @return 扣减是否成功，库存不足返回 false
     */
    boolean decreaseStock(Long ruleId, int count);

    /**
     * 判断规则库存是否充足，无限库存（-1）视为充足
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
     * 用户手动领取已中奖待发放的奖品（0 → 1），中奖时已扣减库存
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
     * 按关键字远程搜索可作为升级奖励的奖池规则，仅查询启用奖池下的启用用户规则，排除系统兜底
     *
     * @param businessCode 业务编码
     * @param keyword      奖池名 / 道具名 / 规则编码 / 道具编码关键字，可为空
     * @param limit        最多返回条数，小于 1 时使用默认值，超过上限时按上限截断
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
