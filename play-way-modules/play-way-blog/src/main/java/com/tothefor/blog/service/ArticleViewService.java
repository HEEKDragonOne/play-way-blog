package com.tothefor.blog.service;

import java.util.List;

/** 文章阅读量服务 */
public interface ArticleViewService {

    /**
     * 读取某篇文章的 Redis 真实阅读量。
     *
     * @param ltUuid 文章业务ID
     * @return 真实阅读量，Redis 不可用或未记录时返回 0
     */
    long getRealViews(String ltUuid);

    /**
     * 文章阅读量 +1，返回累加后的真实阅读量。
     *
     * @param ltUuid 文章业务ID
     * @return 累加后的真实阅读量；Redis 不可用时返回 0（不参与展示增长）
     */
    long increment(String ltUuid);

    /**
     * 计算对外展示的阅读量：基础阅读量 + Redis 真实阅读量。
     *
     * @param ltUuid     文章业务ID
     * @param baseViews  后台配置的基础阅读量
     * @return 展示阅读量
     */
    long displayViews(String ltUuid, Integer baseViews);

    /**
     * 批量计算展示阅读量：一次 MGET 读取全部真实阅读量，减少网络往返。
     *
     * @param ltUuids   文章业务ID列表
     * @param baseViews 基础阅读量列表，与 ltUuids 下标一一对应
     * @return 展示阅读量列表，与 ltUuids 下标一一对应
     */
    List<Long> displayViewsBatch(List<String> ltUuids, List<Integer> baseViews);
}
