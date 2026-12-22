package com.tothefor.core.util;

import java.util.Objects;
/** 分布式锁 Key 构建工具类 */
public final class LockKeyUtils {

    /**
     * 统一前缀
     */
    public static final String PREFIX = "pw:lock:";

    private LockKeyUtils() {
    }

    /**
     * 构建锁 Key。
     *
     * @param module 模块名（如 invite / checkin / team），不能为空
     * @param parts 锁维度片段，不允许为空值或空字符串
     * @return 锁 Key
     */
    public static String build(String module, Object... parts) {
        if (!Objects.nonNull(module) || module.trim().isEmpty()) {
            throw new IllegalArgumentException("锁 Key 模块名不能为空");
        }
        StringBuilder sb = new StringBuilder(PREFIX).append(module);
        if (Objects.nonNull(parts)) {
            for (int i = 0; i < parts.length; i++) {
                Object part = parts[i];
                if (!Objects.nonNull(part) || part.toString().trim().isEmpty()) {
                    throw new IllegalArgumentException(
                            "锁 Key 片段不能为空: module=" + module + ", index=" + i);
                }
                sb.append(':').append(part);
            }
        }
        return sb.toString();
    }
}
