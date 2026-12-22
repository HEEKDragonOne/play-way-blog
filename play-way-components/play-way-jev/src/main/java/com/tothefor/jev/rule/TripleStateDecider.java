package com.tothefor.jev.rule;

/** 纯模型三态判定器：把模型给出的综合违规概率映射为 PASS / REJECT / MANUAL */
public final class TripleStateDecider {

    private TripleStateDecider() {
    }

    /**
     * 三态判定。
     *
     * @param risk 综合违规概率，取 max(general, ad, fraud)
     * @param rejectThreshold 拒绝阈值
     * @param passThreshold 放行阈值（须小于拒绝阈值）
     * @return 判定结果
     */
    public static Decision decide(double risk, double rejectThreshold, double passThreshold) {
        if (risk >= rejectThreshold) {
            return Decision.REJECT;
        }
        if (risk <= passThreshold) {
            return Decision.PASS;
        }
        return Decision.MANUAL;
    }

    /** 三态枚举 */
    public enum Decision {
        PASS, REJECT, MANUAL
    }
}
