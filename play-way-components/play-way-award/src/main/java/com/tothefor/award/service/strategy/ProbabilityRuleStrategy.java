package com.tothefor.award.service.strategy;

import com.tothefor.award.vo.AwardRuleVO;
import com.tothefor.core.util.RandomUtils;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/** 按概率抽取奖池规则的实现 */
@Component("probabilityRuleStrategy")
@Primary
public class ProbabilityRuleStrategy implements AwardRuleStrategy {

    /** 百分比转万分比的倍数 */
    private static final int PERCENT_SCALE = 100;

    @Override
    public AwardRuleVO select(List<AwardRuleVO> candidates) {
        if (!Objects.nonNull(candidates) || candidates.isEmpty()) {
            return null;
        }
        if (candidates.size() == 1) {
            return candidates.get(0);
        }
        int[] weights = new int[candidates.size()];
        int total = 0;
        for (int i = 0; i < candidates.size(); i++) {
            BigDecimal probability = candidates.get(i).getProbability();
            int weight = (Objects.nonNull(probability) && probability.signum() > 0)
                    ? probability.multiply(BigDecimal.valueOf(PERCENT_SCALE))
                    .setScale(0, RoundingMode.HALF_UP).intValue()
                    : 0;
            weights[i] = Math.max(weight, 0);
            total += weights[i];
        }
        if (total <= 0) {
            return null;
        }
        return candidates.get(RandomUtils.randomByWeight(weights));
    }
}
