package com.tothefor.jev.service;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 内容合规审核结果 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ModerationResult {

    /** 审核判定 */
    private Decision decision;

    /** JEV 给出的 P(安全)，0~1；JEV 不可用时为 null */
    private Double safeProbability;

    /** JEV 给出的置信度，0~1；Noul 问题下与 safeProbability 一致 */
    private Double confidence;

    /** 判定说明（用于日志留痕） */
    private String reason;

    /** 审核判定枚举 */
    public enum Decision {
        /** 合规，直接放行 */
        PASS,
        /** 不合规，拒绝 */
        REJECT,
        /** 需人工复核（JEV 不可用/失败/置信度不足） */
        MANUAL
    }

    /** 快速构造"需人工复核"结果 */
    public static ModerationResult manual(String reason) {
        return new ModerationResult(Decision.MANUAL, null, null, reason);
    }

    /** 是否为降级结果：模型未实际参与判定（未启用、调用失败、服务未启动、返回为空、空内容等） */
    public boolean isDegraded() {
        return decision == Decision.MANUAL && confidence == null;
    }
}
