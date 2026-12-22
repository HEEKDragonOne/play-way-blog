package com.tothefor.blog.service;

import com.tothefor.blog.pojo.vo.BlogStatsVO;

/** 站点统计服务 */
public interface BlogStatsService {

    /**
     * 聚合站点统计数据。
     *
     * @return 统计出参
     */
    BlogStatsVO getStats();
}
