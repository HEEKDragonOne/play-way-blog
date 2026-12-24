package com.tothefor.award.enums;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

import java.util.Objects;
/**
 * 发奖限制周期枚举，与限制维度组合统计发放数量，周期边界按服务器本地时区、周从周一起算
 *
 * @author DragonOne
 * @since 1.0.0
 */
public enum LimitPeriodEnum {

    /** 总计：不按周期重置 */
    TOTAL("TOTAL", "总计"),

    /** 每天 */
    DAY("DAY", "每天"),

    /** 每周，周一 00:00 起 */
    WEEK("WEEK", "每周"),

    /** 每月，1 号 00:00 起 */
    MONTH("MONTH", "每月");

    /** 限制周期编码 */
    private final String code;
    /** 限制周期描述 */
    private final String desc;

    LimitPeriodEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 获取限制周期编码
     *
     * @return 限制周期编码，TOTAL/DAY/WEEK/MONTH 之一
     */
    public String getCode() {
        return code;
    }

    /**
     * 获取限制周期描述
     *
     * @return 限制周期描述
     */
    public String getDesc() {
        return desc;
    }

    /**
     * 按编码解析限制周期，忽略大小写与首尾空格
     *
     * @param code 周期编码
     * @return 匹配的枚举，编码非法或为 null 时返回 null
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
     * @return 合法返回 true，否则返回 false
     */
    public static boolean isValid(String code) {
        return Objects.nonNull(of(code));
    }

    /**
     * 计算给定时刻所在周期的起始时间（含）
     *
     * @param now 参考时刻
     * @return 周期起始时间，TOTAL 不限时间时返回 null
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
     * 计算给定时刻所在周期的结束时间（不含）
     *
     * @param now 参考时刻
     * @return 周期结束时间（开区间），TOTAL 不限时间时返回 null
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
