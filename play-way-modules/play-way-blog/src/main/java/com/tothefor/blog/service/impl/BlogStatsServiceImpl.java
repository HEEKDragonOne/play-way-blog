package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tothefor.blog.mapper.BlogArticleCategoryMapper;
import com.tothefor.blog.mapper.BlogArticleMapper;
import com.tothefor.blog.mapper.BlogArticleTagMapper;
import com.tothefor.blog.mapper.BlogSettingMapper;
import com.tothefor.blog.pojo.entity.BlogArticle;
import com.tothefor.blog.pojo.entity.BlogSetting;
import com.tothefor.blog.pojo.vo.BlogStatsVO;
import com.tothefor.blog.service.ArticleViewService;
import com.tothefor.blog.service.BlogStatsService;
import com.tothefor.blog.service.SiteVisitService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/** 站点统计服务实现 */
@Service
@RequiredArgsConstructor
public class BlogStatsServiceImpl implements BlogStatsService {

    /** 文章状态：已发布 */
    private static final int STATUS_PUBLISHED = 2;

    private static final String KEY_SINCE = "since";
    private static final String KEY_HOME_SIDEBAR = "home_sidebar";

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final BlogArticleMapper articleMapper;
    private final BlogArticleTagMapper articleTagMapper;
    private final BlogArticleCategoryMapper articleCategoryMapper;
    private final ArticleViewService articleViewService;
    private final SiteVisitService siteVisitService;
    private final BlogSettingMapper settingMapper;
    private final ObjectMapper objectMapper;

    @Override
    public BlogStatsVO getStats() {
        BlogStatsVO vo = new BlogStatsVO();

        // 只取统计用到的字段：浏览量与时间，不拉正文、摘要、封面等无关列
        List<BlogArticle> articles = articleMapper.selectList(
                new LambdaQueryWrapper<BlogArticle>()
                        .eq(BlogArticle::getStatus, STATUS_PUBLISHED)
                        .select(BlogArticle::getId, BlogArticle::getLtUuid,
                                BlogArticle::getBaseViews, BlogArticle::getUpdateTime,
                                BlogArticle::getPublishTime));

        vo.setArticleCount(articles.size());
        vo.setTagCount((int) articleTagMapper.countDistinctOfPublished());
        vo.setCategoryCount((int) articleCategoryMapper.countDistinctOfPublished());
        vo.setTotalWords(0L);
        vo.setTotalViews(sumViews(articles));
        vo.setLastUpdate(findLastUpdate(articles));

        // 两个配置键一次查询，避免为运行天数与访客基数分别查配置表
        Map<String, String> settings = settingMap();
        vo.setRunningDays(calcRunningDays(settings.get(KEY_SINCE)));
        // 展示值 = 真实统计值 + 后台配置的访客基数；后台配置保持不变
        long baseVisitors = readVisitors(settings.get(KEY_HOME_SIDEBAR));
        vo.setVisitors(siteVisitService.visitorCount() + baseVisitors);
        vo.setVisits(siteVisitService.visitCount() + baseVisitors * 2);
        return vo;
    }

    /** 一次读取统计所需的全部配置 */
    private Map<String, String> settingMap() {
        List<BlogSetting> settings = settingMapper.selectList(
                new LambdaQueryWrapper<BlogSetting>()
                        .in(BlogSetting::getConfigKey, List.of(KEY_SINCE, KEY_HOME_SIDEBAR))
                        .select(BlogSetting::getConfigKey, BlogSetting::getConfigValue));
        return settings.stream().collect(java.util.stream.Collectors.toMap(
                BlogSetting::getConfigKey,
                setting -> setting.getConfigValue() == null ? "" : setting.getConfigValue(),
                (a, b) -> a));
    }

    /** 总浏览量：每篇基础阅读量 + Redis 真实阅读量，一次 MGET 批量读取 */
    private long sumViews(List<BlogArticle> articles) {
        if (articles.isEmpty()) {
            return 0L;
        }
        List<String> ltUuids = articles.stream()
                .map(article -> String.valueOf(article.getLtUuid()))
                .toList();
        List<Integer> baseViews = articles.stream().map(BlogArticle::getBaseViews).toList();
        return articleViewService.displayViewsBatch(ltUuids, baseViews)
                .stream().mapToLong(Long::longValue).sum();
    }

    /** 运行天数：当前时间 - 建站时间；兼容历史纯年份值 */
    private long calcRunningDays(String since) {
        if (!StringUtils.hasText(since)) {
            return 0;
        }
        String value = since.trim();
        LocalDateTime start;
        try {
            if (value.matches("\\d{4}")) {
                start = LocalDate.of(Integer.parseInt(value), 1, 1).atStartOfDay();
            } else {
                start = LocalDateTime.parse(value, DATE_TIME_FORMATTER);
            }
        } catch (DateTimeException | NumberFormatException e) {
            return 0;
        }
        long days = Duration.between(start, LocalDateTime.now()).toDays();
        return Math.max(0, days);
    }

    /** 最后更新时间：已发布文章最新的 update_time / publish_time */
    private String findLastUpdate(List<BlogArticle> articles) {
        LocalDateTime latest = null;
        for (BlogArticle article : articles) {
            LocalDateTime time = article.getUpdateTime() != null
                    ? article.getUpdateTime()
                    : article.getPublishTime();
            if (time != null && (latest == null || time.isAfter(latest))) {
                latest = time;
            }
        }
        return latest == null ? "—" : latest.format(DATE_TIME_FORMATTER);
    }

    /** 访客数：home_sidebar 配置中的 visitors，未配置为 0 */
    private long readVisitors(String json) {
        if (!StringUtils.hasText(json)) {
            return 0;
        }
        try {
            Map<String, Object> config = objectMapper.readValue(json, new TypeReference<>() {
            });
            Object visitors = config.get("visitors");
            if (visitors == null) {
                return 0;
            }
            return Long.parseLong(String.valueOf(visitors));
        } catch (Exception e) {
            return 0;
        }
    }
}
