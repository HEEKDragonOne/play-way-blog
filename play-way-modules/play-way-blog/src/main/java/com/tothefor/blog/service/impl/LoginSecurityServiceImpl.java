package com.tothefor.blog.service.impl;

import com.tothefor.blog.constant.LoginSecurityConstants;
import com.tothefor.blog.service.LoginSecurityService;
import com.tothefor.core.config.SecurityProperties;
import com.tothefor.core.service.RedisService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 登录安全状态服务实现，状态全部存放 Redis */
@Service
@RequiredArgsConstructor
public class LoginSecurityServiceImpl implements LoginSecurityService {

    private final RedisService redisService;
    private final SecurityProperties securityProperties;

    @Override
    public int recordFailure(Long ltUuid) {
        if (ltUuid == null) {
            return 0;
        }
        String failKey = LoginSecurityConstants.LOGIN_FAIL_KEY + ltUuid;
        Long count = redisService.increment(failKey);
        // 首次失败时设置过期时间，避免长期不登录的账号永久累积
        if (count != null && count == 1L) {
            redisService.expire(failKey, Duration.ofMinutes(securityProperties.getLockMinutes()));
        }
        if (count != null && count >= securityProperties.getLoginFailMax()) {
            long unlockAt = System.currentTimeMillis() + securityProperties.getLockMinutes() * 60L * 1000;
            redisService.setRaw(LoginSecurityConstants.LOGIN_LOCK_KEY + ltUuid,
                    String.valueOf(unlockAt), Duration.ofMinutes(securityProperties.getLockMinutes()));
        }
        return count == null ? 0 : count.intValue();
    }

    @Override
    public long lockRemainingSeconds(Long ltUuid) {
        if (ltUuid == null) {
            return 0;
        }
        String raw = redisService.getRaw(LoginSecurityConstants.LOGIN_LOCK_KEY + ltUuid);
        if (!StringUtils.hasText(raw)) {
            return 0;
        }
        long remain;
        try {
            remain = (Long.parseLong(raw) - System.currentTimeMillis()) / 1000;
        } catch (NumberFormatException e) {
            return 0;
        }
        if (remain <= 0) {
            redisService.delete(LoginSecurityConstants.LOGIN_LOCK_KEY + ltUuid);
            return 0;
        }
        return remain;
    }

    @Override
    public int failCount(Long ltUuid) {
        if (ltUuid == null) {
            return 0;
        }
        Long count = redisService.get(LoginSecurityConstants.LOGIN_FAIL_KEY + ltUuid, Long.class);
        return count == null ? 0 : count.intValue();
    }

    @Override
    public void clear(Long ltUuid) {
        if (ltUuid == null) {
            return;
        }
        redisService.delete(LoginSecurityConstants.LOGIN_FAIL_KEY + ltUuid);
        redisService.delete(LoginSecurityConstants.LOGIN_LOCK_KEY + ltUuid);
    }

    @Override
    public Map<Long, Integer> failCounts(Collection<Long> ltUuids) {
        Map<Long, Integer> result = new HashMap<>();
        if (ltUuids == null || ltUuids.isEmpty()) {
            return result;
        }
        List<Long> ids = new ArrayList<>(ltUuids);
        List<String> keys = ids.stream()
                .map(id -> LoginSecurityConstants.LOGIN_FAIL_KEY + id)
                .toList();
        List<String> values = redisService.mget(keys);
        for (int i = 0; i < ids.size(); i++) {
            int count = 0;
            if (i < values.size() && values.get(i) != null) {
                try {
                    count = Integer.parseInt(values.get(i));
                } catch (NumberFormatException ignored) {
                    // 脏数据按 0 处理
                }
            }
            result.put(ids.get(i), count);
        }
        return result;
    }

    @Override
    public Map<Long, Long> lockRemainingSeconds(Collection<Long> ltUuids) {
        Map<Long, Long> result = new HashMap<>();
        if (ltUuids == null || ltUuids.isEmpty()) {
            return result;
        }
        List<Long> ids = new ArrayList<>(ltUuids);
        List<String> keys = ids.stream()
                .map(id -> LoginSecurityConstants.LOGIN_LOCK_KEY + id)
                .toList();
        List<String> values = redisService.mget(keys);
        List<String> expiredKeys = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (int i = 0; i < ids.size(); i++) {
            long remain = 0;
            if (i < values.size() && values.get(i) != null) {
                try {
                    remain = (Long.parseLong(values.get(i)) - now) / 1000;
                } catch (NumberFormatException ignored) {
                    // 脏数据按未锁定处理
                }
            }
            if (remain <= 0) {
                expiredKeys.add(keys.get(i));
            }
            result.put(ids.get(i), Math.max(0, remain));
        }
        if (!expiredKeys.isEmpty()) {
            redisService.delete(expiredKeys);
        }
        return result;
    }
}
