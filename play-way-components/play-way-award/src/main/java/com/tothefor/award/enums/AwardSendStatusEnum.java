package com.tothefor.award.enums;

import java.util.Objects;

/**
 * 发奖记录发放状态枚举，对应 pw_award_record.send_status
 *
 * @author DragonOne
 * @since 1.0.0
 */
public enum AwardSendStatusEnum {

    /** 已中奖（待发放）：规则配置为需手动领取，或发放尚未执行 */
    PENDING(0, "已中奖（待发放）"),

    /** 已发放：中奖即发，或手动领取发放成功 */
    SENT(1, "已发放"),

    /** 发放失败：发放异常，库存已补回，可补发 */
    FAILED(2, "发放失败"),

    /** 已补发：发放失败后重新发放成功 */
    RESENT(3, "已补发");

    /** 状态值 */
    private final int value;
    /** 状态描述 */
    private final String desc;

    AwardSendStatusEnum(int value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public int getValue() {
        return value;
    }

    public String getDesc() {
        return desc;
    }

    /**
     * 按状态值解析枚举
     *
     * @param value 状态值
     * @return 匹配的枚举，非法或为 null 时返回 null
     */
    public static AwardSendStatusEnum of(Integer value) {
        if (!Objects.nonNull(value)) {
            return null;
        }
        for (AwardSendStatusEnum e : values()) {
            if (e.value == value) {
                return e;
            }
        }
        return null;
    }

    /**
     * 判断状态值是否属于有效中奖记录（已中奖待发放、已发放、已补发），用于数量限制与保底次数统计
     *
     * @param value 状态值
     * @return 有效中奖记录返回 true
     */
    public static boolean isEffectiveWin(Integer value) {
        AwardSendStatusEnum status = of(value);
        return status == PENDING || status == SENT || status == RESENT;
    }
}
