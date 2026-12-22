package com.tothefor.core.util;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import java.util.Objects;
/** 日期工具类，提供常用时间边界计算、日期比较与格式化解析方法 */
public final class DateUtils {

    private DateUtils() {
    }

    /** 默认日期时间格式：yyyy-MM-dd HH:mm:ss */
    public static final String DEFAULT_FORMAT = "yyyy-MM-dd HH:mm:ss";
    /** 日期格式：yyyy-MM-dd */
    public static final String DATE_FORMAT = "yyyy-MM-dd";
    /** 时间格式：HH:mm:ss */
    public static final String TIME_FORMAT = "HH:mm:ss";
    /** 紧凑日期时间格式：yyyyMMddHHmmss */
    public static final String COMPACT_FORMAT = "yyyyMMddHHmmss";

    /** 默认日期时间格式器，对应 DEFAULT_FORMAT */
    public static final DateTimeFormatter DEFAULT_FORMATTER = DateTimeFormatter.ofPattern(DEFAULT_FORMAT);
    /** 日期格式器，对应 DATE_FORMAT */
    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern(DATE_FORMAT);
    /** 时间格式器，对应 TIME_FORMAT */
    public static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern(TIME_FORMAT);
    /** 紧凑日期时间格式器，对应 COMPACT_FORMAT */
    public static final DateTimeFormatter COMPACT_FORMATTER = DateTimeFormatter.ofPattern(COMPACT_FORMAT);

    /**
     * 获取今天的起始时间（00:00:00）。
     *
     * @return 今天 00:00:00
     */
    public static LocalDateTime todayStart() {
        return LocalDate.now().atStartOfDay();
    }

    /**
     * 获取今天的结束时间（23:59:59.999999999）。
     *
     * @return 今天最后一纳秒
     */
    public static LocalDateTime todayEnd() {
        return LocalDate.now().atTime(23, 59, 59, 999999999);
    }

    /**
     * 获取指定日期的起始时间。
     *
     * @param date 指定日期
     * @return 该日期的 00:00:00
     */
    public static LocalDateTime dayStart(LocalDate date) {
        return date.atStartOfDay();
    }

    /**
     * 获取指定日期的结束时间。
     *
     * @param date 指定日期
     * @return 该日期的 23:59:59.999999999
     */
    public static LocalDateTime dayEnd(LocalDate date) {
        return date.atTime(23, 59, 59, 999999999);
    }

    /**
     * 获取昨天的起始时间。
     *
     * @return 昨天 00:00:00
     */
    public static LocalDateTime yesterdayStart() {
        return LocalDate.now().minusDays(1).atStartOfDay();
    }

    /**
     * 获取昨天的结束时间。
     *
     * @return 昨天 23:59:59.999999999
     */
    public static LocalDateTime yesterdayEnd() {
        return LocalDate.now().minusDays(1).atTime(23, 59, 59, 999999999);
    }

    /**
     * 获取本周一的起始时间，以周一为一周第一天。
     *
     * @return 本周一 00:00:00
     */
    public static LocalDateTime weekStart() {
        LocalDate today = LocalDate.now();
        LocalDate monday = today.minusDays(today.getDayOfWeek().getValue() - 1L);
        return monday.atStartOfDay();
    }

    /**
     * 获取本月一号的起始时间。
     *
     * @return 本月 1 日 00:00:00
     */
    public static LocalDateTime monthStart() {
        return LocalDate.now().withDayOfMonth(1).atStartOfDay();
    }

    /**
     * 计算两个时间点相差的天数，向下取整。
     *
     * @param start 起始时间
     * @param end   结束时间
     * @return 相差天数；end 早于 start 时返回负数
     */
    public static long daysBetween(LocalDateTime start, LocalDateTime end) {
        return Duration.between(start, end).toDays();
    }

    /**
     * 计算两个日期相差的天数。
     *
     * @param start 起始日期
     * @param end   结束日期
     * @return 相差天数；end 早于 start 时返回负数
     */
    public static long daysBetween(LocalDate start, LocalDate end) {
        return Duration.between(start.atStartOfDay(), end.atStartOfDay()).toDays();
    }

    /**
     * 计算自指定时间到现在经过的天数。
     *
     * @param from 起始时间
     * @return 经过的天数；from 在未来时为负数
     */
    public static long daysSince(LocalDateTime from) {
        return daysBetween(from, LocalDateTime.now());
    }

    /**
     * 判断两个时间点是否属于同一天。
     *
     * @param time1 第一个时间点
     * @param time2 第二个时间点
     * @return 日期相同返回 true，否则返回 false
     */
    public static boolean isSameDay(LocalDateTime time1, LocalDateTime time2) {
        return time1.toLocalDate().equals(time2.toLocalDate());
    }

    /**
     * 判断指定时间是否为今天。
     *
     * @param time 待判断时间
     * @return 是今天返回 true，否则返回 false
     */
    public static boolean isToday(LocalDateTime time) {
        return time.toLocalDate().equals(LocalDate.now());
    }

    /**
     * 判断指定时间是否已过期，即早于当前时间。
     *
     * @param expireTime 过期时间
     * @return 当前时间晚于该时间返回 true，否则返回 false
     */
    public static boolean isExpired(LocalDateTime expireTime) {
        return LocalDateTime.now().isAfter(expireTime);
    }

    /**
     * 判断指定时间是否尚未开始，即晚于当前时间。
     *
     * @param startTime 开始时间
     * @return 当前时间早于该时间返回 true，否则返回 false
     */
    public static boolean isNotStarted(LocalDateTime startTime) {
        return LocalDateTime.now().isBefore(startTime);
    }

    /**
     * 判断当前时间是否位于闭区间 [startTime, endTime] 内。
     *
     * @param startTime 区间起始时间（包含）
     * @param endTime   区间结束时间（包含）
     * @return 在区间内返回 true，否则返回 false
     */
    public static boolean isInRange(LocalDateTime startTime, LocalDateTime endTime) {
        LocalDateTime now = LocalDateTime.now();
        return !now.isBefore(startTime) && !now.isAfter(endTime);
    }

    /**
     * 将时间转换为系统默认时区的毫秒时间戳。
     *
     * @param time 待转换时间
     * @return Unix 毫秒时间戳
     */
    public static long toEpochMilli(LocalDateTime time) {
        return time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    /**
     * 将毫秒时间戳按系统默认时区转换为本地时间。
     *
     * @param epochMilli Unix 毫秒时间戳
     * @return 对应的本地日期时间
     */
    public static LocalDateTime fromEpochMilli(long epochMilli) {
        return LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(epochMilli), ZoneId.systemDefault());
    }

    /**
     * 按 DEFAULT_FORMAT 格式化日期时间。
     *
     * @param time 待格式化时间
     * @return 格式化字符串；入参为 null 时返回 null
     */
    public static String format(LocalDateTime time) {
        if (!Objects.nonNull(time)) {
            return null;
        }
        return time.format(DEFAULT_FORMATTER);
    }

    /**
     * 按 DATE_FORMAT 格式化日期，只保留年月日。
     *
     * @param time 待格式化时间
     * @return yyyy-MM-dd 字符串；入参为 null 时返回 null
     */
    public static String formatDate(LocalDateTime time) {
        if (!Objects.nonNull(time)) {
            return null;
        }
        return time.format(DATE_FORMATTER);
    }

    /**
     * 按 DEFAULT_FORMAT 解析日期时间字符串。
     *
     * @param text 形如 yyyy-MM-dd HH:mm:ss 的字符串
     * @return 解析出的日期时间；入参为 null 或空串时返回 null，格式非法时抛出异常
     */
    public static LocalDateTime parse(String text) {
        if (!Objects.nonNull(text) || text.isEmpty()) {
            return null;
        }
        return LocalDateTime.parse(text, DEFAULT_FORMATTER);
    }
}
