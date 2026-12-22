package com.tothefor.blog.service;

/** 站点访问统计服务 */
public interface SiteVisitService {

    /**
     * 记录一次站点访问。
     *
     * @param ip 访问者 IP
     */
    void record(String ip);

    /**
     * 访问量。
     */
    long visitCount();

    /**
     * 访问人数。
     */
    long visitorCount();
}
