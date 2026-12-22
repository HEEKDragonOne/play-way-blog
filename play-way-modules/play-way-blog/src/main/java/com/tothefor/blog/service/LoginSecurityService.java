package com.tothefor.blog.service;

import java.util.Collection;
import java.util.Map;

/** 登录安全状态服务：统一管理登录失败次数与账号锁定状态（存放 Redis，不落数据库） */
public interface LoginSecurityService {

    /**
     * 记录一次登录失败：失败次数自增，达到阈值时写入锁定状态。
     *
     * @param ltUuid 用户业务 ID
     * @return 累加后的失败次数
     */
    int recordFailure(Long ltUuid);

    /**
     * 剩余锁定秒数。
     *
     * @param ltUuid 用户业务 ID
     * @return 未锁定或已过期返回 0
     */
    long lockRemainingSeconds(Long ltUuid);

    /**
     * 当前失败次数。
     *
     * @param ltUuid 用户业务 ID
     * @return 无记录返回 0
     */
    int failCount(Long ltUuid);

    /**
     * 清除失败次数与锁定状态（登录成功或后台重置时调用）。
     *
     * @param ltUuid 用户业务 ID
     */
    void clear(Long ltUuid);

    /**
     * 批量读取失败次数，一次 MGET 完成，供用户列表使用。
     *
     * @param ltUuids 用户业务ID集合
     * @return 业务ID与失败次数的映射，无记录返回 0
     */
    Map<Long, Integer> failCounts(Collection<Long> ltUuids);

    /**
     * 批量读取剩余锁定秒数，一次 MGET 完成，供用户列表使用。
     *
     * @param ltUuids 用户业务ID集合
     * @return 业务ID与剩余秒数的映射，未锁定返回 0
     */
    Map<Long, Long> lockRemainingSeconds(Collection<Long> ltUuids);
}
