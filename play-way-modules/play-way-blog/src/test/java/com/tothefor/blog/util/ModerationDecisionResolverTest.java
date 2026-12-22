package com.tothefor.blog.util;

import com.tothefor.jev.service.ModerationResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tothefor.jev.service.ModerationResult.Decision.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Laya + 敏感词合成判定真值表测试 */
class ModerationDecisionResolverTest {

    @Test
    @DisplayName("REJECT 短路：无论是否命中敏感词都保持 REJECT")
    void rejectStaysReject() {
        assertEquals(REJECT, ModerationDecisionResolver.resolve(REJECT, false));
        assertEquals(REJECT, ModerationDecisionResolver.resolve(REJECT, true));
    }

    @Test
    @DisplayName("PASS + 命中敏感词 -> MANUAL（交人工）")
    void passWithHitBecomesManual() {
        assertEquals(MANUAL, ModerationDecisionResolver.resolve(PASS, true));
    }

    @Test
    @DisplayName("PASS + 未命中 -> 保持 PASS")
    void passWithoutHitStaysPass() {
        assertEquals(PASS, ModerationDecisionResolver.resolve(PASS, false));
    }

    @Test
    @DisplayName("MANUAL + 命中敏感词 -> 保持 MANUAL")
    void manualWithHitStaysManual() {
        assertEquals(MANUAL, ModerationDecisionResolver.resolve(MANUAL, true));
    }

    @Test
    @DisplayName("MANUAL + 未命中敏感词 -> 直接 PASS（不再交人工）")
    void manualWithoutHitBecomesPass() {
        assertEquals(PASS, ModerationDecisionResolver.resolve(MANUAL, false));
    }

    @Test
    @DisplayName("null 判定防御性转 MANUAL")
    void nullDecisionGoesManual() {
        assertEquals(MANUAL, ModerationDecisionResolver.resolve(null, false));
    }

    @Test
    @DisplayName("降级 + 命中敏感词 -> REJECT（直接拒绝）")
    void degradedWithHitBecomesReject() {
        assertEquals(REJECT, ModerationDecisionResolver.resolveDegraded(true));
    }

    @Test
    @DisplayName("降级 + 未命中敏感词 -> MANUAL（转人工，绝不自动放行）")
    void degradedWithoutHitBecomesManual() {
        assertEquals(MANUAL, ModerationDecisionResolver.resolveDegraded(false));
    }
}
