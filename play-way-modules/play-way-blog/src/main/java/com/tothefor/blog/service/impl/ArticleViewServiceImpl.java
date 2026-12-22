package com.tothefor.blog.service.impl;

import com.tothefor.blog.service.ArticleViewService;
import com.tothefor.core.service.RedisService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/** 文章阅读量服务实现 */
@Service
@RequiredArgsConstructor
public class ArticleViewServiceImpl implements ArticleViewService {

    /** 真实阅读量 Redis 键前缀，完整键为 prefix + ltUuid */
    private static final String KEY_PREFIX = "blog:article:views:";

    private final RedisService redisService;

    @Override
    public long getRealViews(String ltUuid) {
        try {
            Long value = redisService.get(KEY_PREFIX + ltUuid, Long.class);
            return value == null ? 0L : value;
        } catch (Exception e) {
            // Redis 配置了但连接失败时静默降级，不影响前台展示基础阅读量
            return 0L;
        }
    }

    @Override
    public long increment(String ltUuid) {
        try {
            Long value = redisService.increment(KEY_PREFIX + ltUuid);
            return value == null ? 0L : value;
        } catch (Exception e) {
            // Redis 不可用时不阻断阅读流程
            return 0L;
        }
    }

    @Override
    public long displayViews(String ltUuid, Integer baseViews) {
        long base = baseViews == null ? 0L : baseViews;
        return base + getRealViews(ltUuid);
    }

    @Override
    public List<Long> displayViewsBatch(List<String> ltUuids, List<Integer> baseViews) {
        List<Long> result = new ArrayList<>(ltUuids.size());
        try {
            List<String> keys = ltUuids.stream().map(uuid -> KEY_PREFIX + uuid).toList();
            List<String> values = redisService.mget(keys);
            for (int i = 0; i < ltUuids.size(); i++) {
                long base = baseViews.get(i) == null ? 0L : baseViews.get(i);
                long real = 0L;
                if (i < values.size() && values.get(i) != null) {
                    try {
                        real = Long.parseLong(values.get(i));
                    } catch (NumberFormatException ignored) {
                        // 脏数据按 0 处理
                    }
                }
                result.add(base + real);
            }
        } catch (Exception e) {
            // Redis 不可用时退回基础阅读量
            for (Integer base : baseViews) {
                result.add(base == null ? 0L : base);
            }
        }
        return result;
    }
}
