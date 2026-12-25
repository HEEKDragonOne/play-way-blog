package com.tothefor.award.api;

import com.tothefor.award.bo.AwardRecordQueryBO;
import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.bo.AwardRuleBO;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.award.vo.AwardRuleOptionVO;
import com.tothefor.award.vo.AwardRuleVO;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.core.entity.PageResult;

import java.util.List;

/** 奖池发奖对外接口 */
public interface AwardApi {

    /**
     * 创建奖池，poolCode 为空时由后端生成，并自动加入系统默认的谢谢参与兜底规则
     *
     * @param bo 奖池信息
     */
    AwardPoolVO createPool(AwardPoolBO bo);

    /**
     * 按主键更新奖池配置
     *
     * @param bo 奖池更新信息，id、businessCode、poolCode 必填
     */
    int updatePool(AwardPoolBO bo);

    /**
     * 按 id 查询奖池
     *
     * @param poolId 奖池 id
     */
    AwardPoolVO getPoolById(Long poolId);

    /**
     * 按业务编码、名称/编码关键字与状态筛选奖池
     *
     * @param businessCode 业务编码
     * @param keyword      名称或编码关键字，可为空
     * @param status       状态：1-启用，0-禁用，null-全部
     */
    List<AwardPoolVO> listPoolsByCondition(String businessCode, String keyword, Integer status);

    /**
     * 按主键直接更新奖池状态与更新时间
     *
     * @param id     奖池主键
     * @param status 目标状态：1-启用，0-禁用
     */
    int updateStatus(Long id, Integer status);

    /**
     * 按主键删除奖池，并级联清理该奖池下的全部规则，返回是否成功
     *
     * @param poolId 奖池 id
     */
    boolean deletePool(Long poolId);

    /**
     * 给奖池添加奖品规则，校验概率总和不超过 100%，可同时配置数量限制与保底抽奖次数
     *
     * @param bo 奖品规则信息，引用奖品定义 goodsCode
     */
    AwardRuleVO addRule(AwardRuleBO bo);

    /**
     * 更新用户配置的奖品规则
     *
     * @param bo 规则更新信息，id 必填
     */
    AwardRuleVO updateRule(AwardRuleBO bo);

    /**
     * 删除用户配置的奖品规则，系统兜底规则不可删除，返回是否成功
     *
     * @param ruleId 规则 id
     */
    boolean deleteRule(Long ruleId);

    /**
     * 按业务编码与规则编码查询奖池规则
     *
     * @param businessCode 业务编码
     * @param ruleCode     奖池规则编码
     */
    AwardRuleVO getRuleByCode(String businessCode, String ruleCode);

    /**
     * 统计业务下引用指定奖品编码的启用规则数量
     *
     * @param businessCode 业务编码
     * @param goodsCode    奖品编码
     */
    long countRulesByGoodsCode(String businessCode, String goodsCode);

    /**
     * 查询奖池下的全部规则
     *
     * @param businessCode 业务编码
     * @param poolCode     奖池编码
     */
    List<AwardRuleVO> listRulesByPoolCode(String businessCode, String poolCode);

    /**
     * 从奖池按概率随机抽取一个规则，不扣库存、不发奖
     *
     * @param businessCode 业务编码
     * @param poolCode     奖池编码
     */
    AwardRuleVO randomRuleByPoolCode(String businessCode, String poolCode);

    /**
     * 按奖池发奖，抽中的奖品不可发时由谢谢参与兜底
     *
     * @param businessCode 业务编码
     * @param poolCode     奖池编码
     * @param userId       用户 ID
     * @param sourceCode   来源编码：发起本次发奖的组件/调用方编码，为空时默认 AWARD
     */
    AwardRecordVO sendByPool(String businessCode, String poolCode, String userId, String sourceCode);

    /**
     * 扣减规则库存，库存为 -1 时视为无限、直接成功，返回是否成功
     *
     * @param ruleId 规则 id
     * @param count  扣减数量，必须大于 0
     */
    boolean decreaseStock(Long ruleId, int count);

    /**
     * 查询用户的发奖记录
     *
     * @param businessCode 业务编码
     * @param userId       用户 id
     */
    List<AwardRecordVO> getUserPrizeRecords(String businessCode, String userId);

    /**
     * 用户手动领取已中奖待发放的奖品，返回是否成功
     *
     * @param businessCode 业务编码
     * @param userId       用户 id
     * @param recordId     发奖记录 id
     */
    boolean receivePrize(String businessCode, String userId, Long recordId);

    /**
     * 补发发放失败的记录，重新扣减库存，返回是否成功
     *
     * @param businessCode 业务编码
     * @param recordId     发奖记录 id
     */
    boolean resendPrize(String businessCode, Long recordId);

    /**
     * 按关键字远程搜索可作为升级奖励的奖池规则，仅返回启用奖池下的启用用户规则
     *
     * @param businessCode 业务编码
     * @param keyword      奖池名 / 道具名 / 规则编码 / 道具编码关键字，可为空
     * @param limit        最多返回条数，小于 1 时用默认值，超过上限时按上限截断
     */
    List<AwardRuleOptionVO> searchRuleOptions(String businessCode, String keyword, int limit);

    /**
     * 管理端分页查询发奖记录
     *
     * @param query 查询条件，businessCode 必填
     */
    PageResult<AwardRecordVO> pageRecords(AwardRecordQueryBO query);

    /**
     * 按 id 查询发奖记录
     *
     * @param recordId 发奖记录 id
     */
    AwardRecordVO getRecordById(Long recordId);
}
