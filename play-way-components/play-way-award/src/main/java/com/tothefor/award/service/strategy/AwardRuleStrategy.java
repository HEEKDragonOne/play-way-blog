package com.tothefor.award.service.strategy;

import com.tothefor.award.vo.AwardRuleVO;

import java.util.List;

/** 奖池规则抽取策略接口 */
public interface AwardRuleStrategy {

    /**
     * 按概率从候选规则中抽取一条，不扣库存、不发奖
     *
     * @param candidates 候选规则
     */
    AwardRuleVO select(List<AwardRuleVO> candidates);
}
