package com.tothefor.award.enums;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

import java.util.Objects;
/** 发奖限制周期枚举 */
public enum LimitPeriodEnum {

    /** 总计：不按周期重置 */
    TOTAL("TOTAL", "总计"),

    /** 每天 */
    DAY("DAY", "每天"),

    /** 每周 */
    WEEK("WEEK", "每周"),

    /** 每月 */
    MONTH("MONTH", "每月");

    /** 限制周期编码 */
    private final String code;
    /** 限制周期描述 */
    private final String desc;

    LimitPeriodEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /** 获取限制周期编码 */
    public String getCode() {
        return code;
    }

    /** 获取限制周期描述 */
    public String getDesc() {
        return desc;
    }

    /**
     * 按编码解析限制周期
     *
     * @param code 周期编码
     */
    public static LimitPeriodEnum of(String code) {
        if (!Objects.nonNull(code)) {
            return null;
        }
        for (LimitPeriodEnum e : values()) {
            if (e.code.equalsIgnoreCase(code.trim())) {
                return e;
            }
        }
        return null;
    }

    /**
     * 判断编码是否为合法的限制周期
     *
     * @param code 周期编码
     */
    public static boolean isValid(String code) {
        return Objects.nonNull(of(code));
    }

    /**
     * 计算给定时刻所在周期的起始时间
     *
     * @param now 参考时刻
     */
    public LocalDateTime startTime(LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        switch (this) {
            case DAY:
                return today.atStartOfDay();
            case WEEK:
                return today.with(DayOfWeek.MONDAY).atStartOfDay();
            case MONTH:
                return today.withDayOfMonth(1).atStartOfDay();
            case TOTAL:
            default:
                return null;
        }
    }

    /**
     * 计算给定时刻所在周期的结束时间
     *
     * @param now 参考时刻
     */
    public LocalDateTime endTime(LocalDateTime now) {
        LocalDateTime start = startTime(now);
        if (!Objects.nonNull(start)) {
            return null;
        }
        switch (this) {
            case DAY:
                return start.plusDays(1);
            case WEEK:
                return start.plusWeeks(1);
            case MONTH:
                return start.plusMonths(1);
            default:
                return null;
        }
    }
}
