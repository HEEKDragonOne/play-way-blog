package com.tothefor.jev.rule;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 纯模型三态判定测试。阈值：risk>=0.60 拒，risk<=0.10 放行，中间人工 */
class TripleStateDeciderTest {

    private static final double REJECT = 0.60;
    private static final double PASS = 0.10;

    @Test
    @DisplayName("拿稳合规：低风险 -> PASS")
    void passWhenSafe() {
        assertEquals(TripleStateDecider.Decision.PASS, TripleStateDecider.decide(0.0, REJECT, PASS));
        assertEquals(TripleStateDecider.Decision.PASS, TripleStateDecider.decide(0.021, REJECT, PASS));
        assertEquals(TripleStateDecider.Decision.PASS, TripleStateDecider.decide(0.10, REJECT, PASS));
    }

    @Test
    @DisplayName("明确违规：高风险 -> REJECT")
    void rejectWhenViolation() {
        assertEquals(TripleStateDecider.Decision.REJECT, TripleStateDecider.decide(0.99, REJECT, PASS));
        assertEquals(TripleStateDecider.Decision.REJECT, TripleStateDecider.decide(0.68, REJECT, PASS));
        assertEquals(TripleStateDecider.Decision.REJECT, TripleStateDecider.decide(0.60, REJECT, PASS));
    }

    @Test
    @DisplayName("拿不稳：灰区 -> MANUAL")
    void manualWhenGrayZone() {
        assertEquals(TripleStateDecider.Decision.MANUAL, TripleStateDecider.decide(0.194, REJECT, PASS));
        assertEquals(TripleStateDecider.Decision.MANUAL, TripleStateDecider.decide(0.250, REJECT, PASS));
        assertEquals(TripleStateDecider.Decision.MANUAL, TripleStateDecider.decide(0.324, REJECT, PASS));
        assertEquals(TripleStateDecider.Decision.MANUAL, TripleStateDecider.decide(0.59, REJECT, PASS));
    }

    @Test
    @DisplayName("边界值精确判定")
    void boundaryValues() {
        // 恰好等于放行阈值 -> PASS
        assertEquals(TripleStateDecider.Decision.PASS, TripleStateDecider.decide(PASS, REJECT, PASS));
        // 恰好等于拒绝阈值 -> REJECT
        assertEquals(TripleStateDecider.Decision.REJECT, TripleStateDecider.decide(REJECT, REJECT, PASS));
        // 放行阈值刚过一点 -> MANUAL
        assertEquals(TripleStateDecider.Decision.MANUAL, TripleStateDecider.decide(PASS + 0.001, REJECT, PASS));
    }
}
