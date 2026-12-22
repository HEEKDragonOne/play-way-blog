package com.tothefor.blog.util;

import com.tothefor.jev.service.ModerationResult;

/** Laya 三态判定 + 敏感词命中的合成决策器（纯逻辑，无外部依赖） */
public final class ModerationDecisionResolver {

    private ModerationDecisionResolver() {
    }

    /**
     * 合成最终判定。
     *
     * @param layaDecision Laya 模型给出的三态判定
     * @param sensitiveHit 是否命中敏感词（仅当 layaDecision 非 REJECT 时才有意义）
     * @return 最终判定
     */
    public static ModerationResult.Decision resolve(ModerationResult.Decision layaDecision, boolean sensitiveHit) {
        if (layaDecision == null) {
            return ModerationResult.Decision.MANUAL;
        }
        // REJECT 短路：模型明确违规，不再看敏感词
        if (layaDecision == ModerationResult.Decision.REJECT) {
            return ModerationResult.Decision.REJECT;
        }
        // 非 REJECT：命中敏感词转人工，未命中放行
        return sensitiveHit ? ModerationResult.Decision.MANUAL : ModerationResult.Decision.PASS;
    }

    /**
     * 降级场景合成判定：Laya 未启动 / 调用失败 / 服务不可用时，模型未给出任何判定，
     * 此时敏感词是唯一可用的判定依据——命中则直接拒绝，未命中则转人工，绝不自动放行。
     *
     * @param sensitiveHit 是否命中敏感词黑名单
     * @return 命中 -> REJECT；未命中 -> MANUAL
     */
    public static ModerationResult.Decision resolveDegraded(boolean sensitiveHit) {
        return sensitiveHit ? ModerationResult.Decision.REJECT : ModerationResult.Decision.MANUAL;
    }
}
