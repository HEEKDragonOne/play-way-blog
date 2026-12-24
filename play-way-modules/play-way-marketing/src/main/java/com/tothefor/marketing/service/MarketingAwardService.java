package com.tothefor.marketing.service;

import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.bo.AwardRuleBO;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.award.vo.AwardRuleVO;

import java.util.List;

/**
 * 后台奖池与规则管理服务：统一以默认业务编码调用发奖组件，屏蔽业务编码细节并做归属隔离。
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface MarketingAwardService {

    /**
     * 查询当前项目下的全部奖池（含已禁用）。
     *
     * @return 奖池列表
     */
    List<AwardPoolVO> listPools();

    /**
     * 按名称/编码关键字与状态查询当前项目下的奖池
     *
     * @param keyword 关键字，可为空
     * @param status  状态：1-启用，0-禁用，null-全部
     * @return 奖池列表
     */
    List<AwardPoolVO> listPools(String keyword, Integer status);

    /**
     * 按主键查询当前项目下的奖池。
     *
     * @param poolId 奖池主键
     * @return 奖池信息
     */
    AwardPoolVO getPool(Long poolId);

    /**
     * 新增奖池，业务编码由后端固定为默认项目编码，创建时自动加入谢谢参与兜底规则。
     *
     * @param bo 奖池入参
     * @return 创建后的奖池
     */
    AwardPoolVO createPool(AwardPoolBO bo);

    /**
     * 更新当前项目下的奖池，业务编码与奖池编码不允许被覆盖。
     *
     * @param poolId 奖池主键
     * @param bo     奖池入参
     * @return 更新后的奖池
     */
    AwardPoolVO updatePool(Long poolId, AwardPoolBO bo);

    /**
     * 启用或禁用当前项目下的奖池。
     *
     * @param poolId 奖池主键
     * @param status 目标状态：1-启用，0-禁用
     * @return 状态变更后的奖池
     */
    AwardPoolVO changePoolStatus(Long poolId, Integer status);

    /**
     * 删除当前项目下的奖池，并级联清理该奖池下的全部规则；历史发奖记录保留。
     *
     * @param poolId 奖池主键
     * @return 删除成功返回 true
     */
    boolean deletePool(Long poolId);

    /**
     * 查询当前项目下某奖池的全部规则（含系统默认谢谢参与兜底项与动态概率）。
     *
     * @param poolId 奖池主键
     * @return 规则列表
     */
    List<AwardRuleVO> listRules(Long poolId);

    /**
     * 给当前项目下的奖池添加奖品规则。
     *
     * @param poolId 奖池主键
     * @param bo     规则入参
     * @return 添加后的规则
     */
    AwardRuleVO addRule(Long poolId, AwardRuleBO bo);

    /**
     * 更新当前项目下的奖品规则（概率、状态、数量限制与保底抽奖次数）。
     *
     * @param ruleId 规则主键
     * @param bo     规则入参
     * @return 更新后的规则
     */
    AwardRuleVO updateRule(Long ruleId, AwardRuleBO bo);

    /**
     * 删除当前项目下的奖品规则，系统兜底规则不可删除。
     *
     * @param ruleId 规则主键
     */
    void deleteRule(Long ruleId);

    /**
     * 按奖池概率试抽一条规则，仅预览，不扣库存、不发奖。
     *
     * @param poolId 奖池主键
     * @return 抽中的规则
     */
    AwardRuleVO tryDraw(Long poolId);
}
