package com.tothefor.core.util;

import com.tothefor.core.BizError;
import com.tothefor.core.BizRuntimeException;

import java.util.Collection;
import java.util.Map;
import java.util.function.Supplier;

import java.util.Objects;
/** 业务条件检查工具类，校验失败时统一抛出 BizRuntimeException */
public final class Condition {

    private Condition() {
    }

    /**
     * 使用提示消息抛出业务异常。
     *
     * @param msg 错误提示消息
     */
    private static void throwEx(String msg) {
        throw new BizRuntimeException(msg);
    }

    /**
     * 使用错误信息对象抛出业务异常。
     *
     * @param bizError 业务错误信息
     */
    private static void throwEx(BizError bizError) {
        throw new BizRuntimeException(bizError);
    }

    /**
     * 使用错误码与提示消息抛出业务异常。
     *
     * @param code 业务错误码
     * @param msg  错误提示消息
     */
    private static void throwEx(int code, String msg) {
        throw new BizRuntimeException(code, msg);
    }

    /**
     * 校验条件为 true，否则抛出异常。
     *
     * @param condition 待校验条件
     * @param msg       校验失败时的错误提示消息
     * @throws BizRuntimeException 条件为 false 时抛出
     */
    public static void checkTrue(boolean condition, String msg) {
        if (!condition) {
            throwEx(msg);
        }
    }

    /**
     * 校验条件为 true，否则按错误信息对象抛出异常。
     *
     * @param condition 待校验条件
     * @param bizError  校验失败时使用的业务错误信息
     * @throws BizRuntimeException 条件为 false 时抛出
     */
    public static void checkTrue(boolean condition, BizError bizError) {
        if (!condition) {
            throwEx(bizError);
        }
    }

    /**
     * 校验条件为 true，否则使用指定错误码和动态消息抛出异常。
     *
     * @param condition 待校验条件
     * @param code      业务错误码
     * @param msg       校验失败时的错误提示消息，可拼接运行时参数
     * @throws BizRuntimeException 条件为 false 时抛出
     */
    public static void checkTrue(boolean condition, int code, String msg) {
        if (!condition) {
            throwEx(code, msg);
        }
    }

    /**
     * 校验条件为 true，否则使用延迟计算的消息抛出异常。
     *
     * @param condition   待校验条件
     * @param msgSupplier 消息提供者，仅在校验失败时调用
     * @throws BizRuntimeException 条件为 false 时抛出
     */
    public static void checkTrue(boolean condition, Supplier<String> msgSupplier) {
        if (!condition) {
            throwEx(msgSupplier.get());
        }
    }

    /**
     * 校验条件为 false，否则抛出异常。
     *
     * @param condition 待校验条件
     * @param msg       校验失败时的错误提示消息
     * @throws BizRuntimeException 条件为 true 时抛出
     */
    public static void checkFalse(boolean condition, String msg) {
        if (condition) {
            throwEx(msg);
        }
    }

    /**
     * 校验条件为 false，否则按错误信息对象抛出异常。
     *
     * @param condition 待校验条件
     * @param bizError  校验失败时使用的业务错误信息
     * @throws BizRuntimeException 条件为 true 时抛出
     */
    public static void checkFalse(boolean condition, BizError bizError) {
        if (condition) {
            throwEx(bizError);
        }
    }

    /**
     * 校验条件为 false，否则使用指定错误码和消息抛出异常。
     *
     * @param condition 待校验条件
     * @param code      业务错误码
     * @param msg       校验失败时的错误提示消息
     * @throws BizRuntimeException 条件为 true 时抛出
     */
    public static void checkFalse(boolean condition, int code, String msg) {
        if (condition) {
            throwEx(code, msg);
        }
    }

    /**
     * 校验条件为 false，否则使用延迟计算的消息抛出异常。
     *
     * @param condition   待校验条件
     * @param msgSupplier 消息提供者，仅在校验失败时调用
     * @throws BizRuntimeException 条件为 true 时抛出
     */
    public static void checkFalse(boolean condition, Supplier<String> msgSupplier) {
        if (condition) {
            throwEx(msgSupplier.get());
        }
    }

    /**
     * 校验对象非 null，否则抛出异常。
     *
     * @param object 待校验对象
     * @param msg    校验失败时的错误提示消息
     * @throws BizRuntimeException 对象为 null 时抛出
     */
    public static void checkNotNull(Object object, String msg) {
        if (!Objects.nonNull(object)) {
            throwEx(msg);
        }
    }

    /**
     * 校验对象非 null，否则按错误信息对象抛出异常。
     *
     * @param object   待校验对象
     * @param bizError 校验失败时使用的业务错误信息
     * @throws BizRuntimeException 对象为 null 时抛出
     */
    public static void checkNotNull(Object object, BizError bizError) {
        if (!Objects.nonNull(object)) {
            throwEx(bizError);
        }
    }

    /**
     * 校验对象非 null，否则使用指定错误码和消息抛出异常。
     *
     * @param object 待校验对象
     * @param code   业务错误码
     * @param msg    校验失败时的错误提示消息
     * @throws BizRuntimeException 对象为 null 时抛出
     */
    public static void checkNotNull(Object object, int code, String msg) {
        if (!Objects.nonNull(object)) {
            throwEx(code, msg);
        }
    }

    /**
     * 校验对象为 null，否则抛出异常。
     *
     * @param object 待校验对象
     * @param msg    校验失败时的错误提示消息
     * @throws BizRuntimeException 对象非 null 时抛出
     */
    public static void checkNull(Object object, String msg) {
        if (Objects.nonNull(object)) {
            throwEx(msg);
        }
    }

    /**
     * 校验对象为 null，否则按错误信息对象抛出异常。
     *
     * @param object   待校验对象
     * @param bizError 校验失败时使用的业务错误信息
     * @throws BizRuntimeException 对象非 null 时抛出
     */
    public static void checkNull(Object object, BizError bizError) {
        if (Objects.nonNull(object)) {
            throwEx(bizError);
        }
    }

    /**
     * 校验字符串非空白（不为 null、不为空串且 trim 后非空），否则抛出异常。
     *
     * @param str 待校验字符串
     * @param msg 校验失败时的错误提示消息
     * @throws BizRuntimeException 字符串为空白时抛出
     */
    public static void checkNotBlank(String str, String msg) {
        if (!Objects.nonNull(str) || str.trim().isEmpty()) {
            throwEx(msg);
        }
    }

    /**
     * 校验字符串非空白，否则按错误信息对象抛出异常。
     *
     * @param str      待校验字符串
     * @param bizError 校验失败时使用的业务错误信息
     * @throws BizRuntimeException 字符串为空白时抛出
     */
    public static void checkNotBlank(String str, BizError bizError) {
        if (!Objects.nonNull(str) || str.trim().isEmpty()) {
            throwEx(bizError);
        }
    }

    /**
     * 校验字符串非空白，否则使用指定错误码和消息抛出异常。
     *
     * @param str  待校验字符串
     * @param code 业务错误码
     * @param msg  校验失败时的错误提示消息
     * @throws BizRuntimeException 字符串为空白时抛出
     */
    public static void checkNotBlank(String str, int code, String msg) {
        if (!Objects.nonNull(str) || str.trim().isEmpty()) {
            throwEx(code, msg);
        }
    }

    /**
     * 校验字符串非空（不为 null 且不为空串），否则抛出异常。
     *
     * @param str 待校验字符串
     * @param msg 校验失败时的错误提示消息
     * @throws BizRuntimeException 字符串为 null 或空串时抛出
     */
    public static void checkNotEmpty(String str, String msg) {
        if (!Objects.nonNull(str) || str.isEmpty()) {
            throwEx(msg);
        }
    }

    /**
     * 校验字符串非空，否则按错误信息对象抛出异常。
     *
     * @param str      待校验字符串
     * @param bizError 校验失败时使用的业务错误信息
     * @throws BizRuntimeException 字符串为 null 或空串时抛出
     */
    public static void checkNotEmpty(String str, BizError bizError) {
        if (!Objects.nonNull(str) || str.isEmpty()) {
            throwEx(bizError);
        }
    }

    /**
     * 校验集合非空（不为 null 且含元素），否则抛出异常。
     *
     * @param collection 待校验集合
     * @param msg        校验失败时的错误提示消息
     * @throws BizRuntimeException 集合为 null 或空集合时抛出
     */
    public static void checkNotEmpty(Collection<?> collection, String msg) {
        if (!Objects.nonNull(collection) || collection.isEmpty()) {
            throwEx(msg);
        }
    }

    /**
     * 校验集合非空，否则按错误信息对象抛出异常。
     *
     * @param collection 待校验集合
     * @param bizError   校验失败时使用的业务错误信息
     * @throws BizRuntimeException 集合为 null 或空集合时抛出
     */
    public static void checkNotEmpty(Collection<?> collection, BizError bizError) {
        if (!Objects.nonNull(collection) || collection.isEmpty()) {
            throwEx(bizError);
        }
    }

    /**
     * 校验 Map 非空（不为 null 且含条目），否则抛出异常。
     *
     * @param map 待校验 Map
     * @param msg 校验失败时的错误提示消息
     * @throws BizRuntimeException Map 为 null 或空 Map 时抛出
     */
    public static void checkNotEmpty(Map<?, ?> map, String msg) {
        if (!Objects.nonNull(map) || map.isEmpty()) {
            throwEx(msg);
        }
    }

    /**
     * 校验 Map 非空，否则按错误信息对象抛出异常。
     *
     * @param map      待校验 Map
     * @param bizError 校验失败时使用的业务错误信息
     * @throws BizRuntimeException Map 为 null 或空 Map 时抛出
     */
    public static void checkNotEmpty(Map<?, ?> map, BizError bizError) {
        if (!Objects.nonNull(map) || map.isEmpty()) {
            throwEx(bizError);
        }
    }

    /**
     * 校验数值大于 0，否则抛出异常。
     *
     * @param value 待校验数值
     * @param msg   校验失败时的错误提示消息
     * @throws BizRuntimeException 数值小于等于 0 时抛出
     */
    public static void checkPositive(long value, String msg) {
        if (value <= 0) {
            throwEx(msg);
        }
    }

    /**
     * 校验数值大于 0，否则按错误信息对象抛出异常。
     *
     * @param value    待校验数值
     * @param bizError 校验失败时使用的业务错误信息
     * @throws BizRuntimeException 数值小于等于 0 时抛出
     */
    public static void checkPositive(long value, BizError bizError) {
        if (value <= 0) {
            throwEx(bizError);
        }
    }

    /**
     * 校验数值大于等于 0，否则抛出异常。
     *
     * @param value 待校验数值
     * @param msg   校验失败时的错误提示消息
     * @throws BizRuntimeException 数值小于 0 时抛出
     */
    public static void checkNonNegative(long value, String msg) {
        if (value < 0) {
            throwEx(msg);
        }
    }

    /**
     * 校验数值大于等于 0，否则按错误信息对象抛出异常。
     *
     * @param value    待校验数值
     * @param bizError 校验失败时使用的业务错误信息
     * @throws BizRuntimeException 数值小于 0 时抛出
     */
    public static void checkNonNegative(long value, BizError bizError) {
        if (value < 0) {
            throwEx(bizError);
        }
    }

    /**
     * 校验数值位于闭区间 [min, max] 内，否则抛出异常。
     *
     * @param value 待校验数值
     * @param min   区间下界（包含）
     * @param max   区间上界（包含）
     * @param msg   校验失败时的错误提示消息
     * @throws BizRuntimeException 数值超出区间时抛出
     */
    public static void checkRange(int value, int min, int max, String msg) {
        if (value < min || value > max) {
            throwEx(msg);
        }
    }

    /**
     * 校验数值位于闭区间 [min, max] 内，否则按错误信息对象抛出异常。
     *
     * @param value    待校验数值
     * @param min      区间下界（包含）
     * @param max      区间上界（包含）
     * @param bizError 校验失败时使用的业务错误信息
     * @throws BizRuntimeException 数值超出区间时抛出
     */
    public static void checkRange(int value, int min, int max, BizError bizError) {
        if (value < min || value > max) {
            throwEx(bizError);
        }
    }
}
