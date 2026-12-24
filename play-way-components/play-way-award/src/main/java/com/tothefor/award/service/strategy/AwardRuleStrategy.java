package com.tothefor.award.service.strategy;

import com.tothefor.award.vo.AwardRuleVO;

import java.util.List;

/**
 * 奖池规则抽取策略接口，候选项携带各自的中奖概率（百分比）
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface AwardRuleStrategy {

    /**
     * 按概率从候选规则中抽取一条，不扣库存、不发奖
     *
     * @param candidates 候选规则（VO 列表，含谢谢参与兜底项）
     * @return 抽中的规则，候选为空或概率全为 0 时返回 null
     */
    AwardRuleVO select(List<AwardRuleVO> candidates);
}
