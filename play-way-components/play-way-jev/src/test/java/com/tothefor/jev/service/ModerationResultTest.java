package com.tothefor.jev.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tothefor.jev.service.ModerationResult.Decision.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ModerationResult 降级判定测试 */
class ModerationResultTest {

    @Test
    @DisplayName("manual() 降级结果 -> isDegraded=true")
    void manualFactoryIsDegraded() {
        assertTrue(ModerationResult.manual("审核调用失败").isDegraded());
    }

    @Test
    @DisplayName("模型真实灰区 MANUAL（confidence 有值）-> isDegraded=false")
    void modelGrayZoneIsNotDegraded() {
        assertFalse(new ModerationResult(MANUAL, 0.7, 0.3, "灰区").isDegraded());
    }

    @Test
    @DisplayName("PASS / REJECT 即使 confidence 为 null 也不算降级")
    void passAndRejectAreNotDegraded() {
        assertFalse(new ModerationResult(PASS, null, null, "").isDegraded());
        assertFalse(new ModerationResult(REJECT, null, null, "").isDegraded());
    }
}
