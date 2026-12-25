package com.tothefor.marketing.service;

import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.bo.AwardRuleBO;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.award.vo.AwardRuleVO;

import java.util.List;

/** 后台奖池与规则管理服务 */
public interface MarketingAwardService {

    /**
     * 按名称/编码关键字与状态查询当前项目下的奖池
     *
     * @param keyword 关键字，可为空
     * @param status  状态：1-启用，0-禁用，null-全部
     */
    List<AwardPoolVO> listPools(String keyword, Integer status);

    /**
     * 按主键查询当前项目下的奖池
     *
     * @param poolId 奖池主键
     */
    AwardPoolVO getPool(Long poolId);

    /**
     * 新增奖池，业务编码由后端固定为默认项目编码，创建时自动加入谢谢参与兜底规则
     *
     * @param bo 奖池入参
     */
    AwardPoolVO createPool(AwardPoolBO bo);

    /**
     * 按主键更新奖池，业务编码与奖池编码不允许被覆盖
     *
     * @param bo 奖池入参
     */
    int updatePool(AwardPoolBO bo);

    /**
     * 按主键启用或禁用奖池
     *
     * @param poolId 奖池主键
     * @param status 目标状态：1-启用，0-禁用
     */
    int changePoolStatus(Long poolId, Integer status);

    /**
     * 删除当前项目下的奖池，并级联清理该奖池下的全部规则，返回是否成功
     *
     * @param poolId 奖池主键
     */
    boolean deletePool(Long poolId);

    /**
     * 查询当前项目下某奖池的全部规则
     *
     * @param poolId 奖池主键
     */
    List<AwardRuleVO> listRules(Long poolId);

    /**
     * 给当前项目下的奖池添加奖品规则
     *
     * @param poolId 奖池主键
     * @param bo     规则入参
     */
    AwardRuleVO addRule(Long poolId, AwardRuleBO bo);

    /**
     * 更新当前项目下的奖品规则
     *
     * @param bo 规则入参
     */
    AwardRuleVO updateRule(AwardRuleBO bo);

    /**
     * 删除当前项目下的奖品规则，系统兜底规则不可删除
     *
     * @param ruleId 规则主键
     */
    void deleteRule(Long ruleId);

    /**
     * 按奖池概率试抽一条规则，仅预览，不扣库存、不发奖
     *
     * @param poolId 奖池主键
     */
    AwardRuleVO tryDraw(Long poolId);
}
