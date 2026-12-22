package com.tothefor.blog.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import com.tothefor.blog.service.SiteVisitService;
import com.tothefor.core.service.RedisService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 站点访问统计服务实现 */
@Service
@RequiredArgsConstructor
public class SiteVisitServiceImpl implements SiteVisitService {

    private static final String PV_KEY = "blog:site:pv";
    private static final String UV_KEY = "blog:site:uv";
    private static final String VISITOR_SALT = "playway-site-visitor:";

    private final RedisService redisService;

    @Override
    public void record(String ip) {
        try {
            redisService.increment(PV_KEY);
        } catch (Exception ignored) {
            // 统计失败不影响页面访问
        }
        String visitor = VISITOR_SALT + (StrUtil.isBlank(ip) ? "unknown" : ip.trim());
        try {
            redisService.pfAdd(UV_KEY, SecureUtil.md5(visitor));
        } catch (Exception ignored) {
            // 统计失败不影响页面访问
        }
    }

    @Override
    public long visitCount() {
        try {
            String value = redisService.getRaw(PV_KEY);
            return value == null ? 0L : Long.parseLong(value);
        } catch (Exception e) {
            return 0L;
        }
    }

    @Override
    public long visitorCount() {
        try {
            Long count = redisService.pfCount(UV_KEY);
            return count == null ? 0L : count;
        } catch (Exception e) {
            return 0L;
        }
    }
}
