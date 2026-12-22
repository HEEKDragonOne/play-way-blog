package com.tothefor.blog.util;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tothefor.blog.pojo.entity.BlogUser;
import com.tothefor.blog.mapper.BlogUserMapper;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.sensitive.core.SensitiveWordEngine;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/** 昵称校验守卫：在创建/修改昵称前统一做「违规词」+「是否已存在」两项校验 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NicknameGuard {

    /** 布隆过滤器 Redis key：预计 10 万昵称、误判率 0.1%（约 180KB） */
    private static final String BLOOM_KEY = "portal:nickname:bloom";
    private static final long EXPECTED_INSERTIONS = 100_000L;
    private static final double FALSE_PROBABILITY = 0.001;

    private final RedissonClient redissonClient;
    private final SensitiveWordEngine sensitiveWordEngine;
    private final BlogUserMapper blogUserMapper;

    private volatile RBloomFilter<String> bloom;

    /** 启动预热：把已有昵称加入布隆过滤器（唯一一次读库，仅用于初始化） */
    @PostConstruct
    public void warmUp() {
        try {
            RBloomFilter<String> filter = redissonClient.getBloomFilter(BLOOM_KEY);
            filter.tryInit(EXPECTED_INSERTIONS, FALSE_PROBABILITY);
            List<BlogUser> users = blogUserMapper.selectList(
                    Wrappers.<BlogUser>lambdaQuery().select(BlogUser::getNickname));
            for (BlogUser user : users) {
                String key = normalize(user.getNickname());
                if (key != null) {
                    filter.add(key);
                }
            }
            this.bloom = filter;
            log.info("[昵称校验] 布隆过滤器预热完成，已有昵称 {} 个", users.size());
        } catch (Exception e) {
            // Redis 不可用时降级：bloom 保持 null，校验时跳过唯一性
            log.warn("[昵称校验] 布隆过滤器初始化失败，将跳过昵称唯一性校验：{}", e.getMessage());
        }
    }

    /**
     * 校验昵称是否可用（违规词 + 唯一性），不通过直接抛业务异常。
     *
     * @param nickname        待校验昵称（原始输入）
     * @param currentNickname 当前用户已有昵称；修改资料时昵称未变则传入原值，
     *                        用于跳过唯一性校验（自己的旧昵称必然已在布隆中）。新建传 null
     */
    public void validate(String nickname, String currentNickname) {
        String name = nickname == null ? "" : nickname.trim();
        if (name.isEmpty()) {
            throw new BizRuntimeException("昵称不能为空");
        }

        // 1) 违规词：用 components 封装的敏感词引擎，不走 Laya
        String hit = sensitiveWordEngine.findFirst(name);
        if (hit != null) {
            throw new BizRuntimeException("昵称包含不合适的词语，请更换");
        }

        // 2) 唯一性：布隆命中即拒绝，不查数据库兜底
        String key = normalize(name);
        if (key.equals(normalize(currentNickname))) {
            return; // 昵称未变化，跳过唯一性校验
        }
        RBloomFilter<String> filter = this.bloom;
        if (filter == null) {
            log.warn("[昵称校验] 布隆过滤器不可用，跳过昵称唯一性校验");
            return;
        }
        boolean exists;
        try {
            exists = filter.contains(key);
        } catch (Exception e) {
            // Redis 查询异常：不查库兜底，跳过唯一性校验以免阻塞用户操作
            log.warn("[昵称校验] 布隆查询失败，跳过昵称唯一性校验：{}", e.getMessage());
            return;
        }
        if (exists) {
            throw new BizRuntimeException("昵称已存在，请更换");
        }
    }

    /** 昵称写入成功后调用，把新昵称加入布隆过滤器 */
    public void onSaved(String nickname) {
        String key = normalize(nickname);
        if (key == null) {
            return;
        }
        RBloomFilter<String> filter = this.bloom;
        if (filter != null) {
            try {
                filter.add(key);
            } catch (Exception e) {
                log.warn("[昵称校验] 布隆添加失败：{}", e.getMessage());
            }
        }
    }

    /** 归一化：去空格 + 转小写（ Locale.ROOT 避免土耳其语 i 问题），防止大小写绕过 */
    private static String normalize(String nickname) {
        if (nickname == null) {
            return null;
        }
        String trimmed = nickname.trim();
        return trimmed.isEmpty() ? null : trimmed.toLowerCase(Locale.ROOT);
    }
}
