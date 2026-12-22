package com.tothefor.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;

/** 博客站点统计出参 */
@Data
public class BlogStatsVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 已发布文章数 */
    private Integer articleCount;

    /** 已发布文章涉及的标签数 */
    private Integer tagCount;

    /** 已发布文章涉及的分类数 */
    private Integer categoryCount;

    /** 文章总字数（去除 Markdown 标记后的字符数） */
    private Long totalWords;

    /** 总浏览量（基础阅读量 + Redis 真实阅读量） */
    private Long totalViews;

    /** 站点运行天数（当前时间 - 建站时间） */
    private Long runningDays;

    /** 最后更新时间（已发布文章最新更新/发布时间，格式 yyyy-MM-dd HH:mm:ss） */
    private String lastUpdate;

    /** 访问人数，按访问者 IP 去重统计 */
    private Long visitors;

    /** 访问量，每次页面访问累计 1 */
    private Long visits;
}
