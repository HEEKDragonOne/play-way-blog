package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tothefor.blog.mapper.BlogUserMapper;
import com.tothefor.blog.pojo.entity.BlogUser;
import com.tothefor.core.service.UserNicknameProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 基于 blog_user.lt_uuid 的用户昵称提供者 */
@Component
@RequiredArgsConstructor
public class PortalUserNicknameProvider implements UserNicknameProvider {

    private final BlogUserMapper blogUserMapper;

    @Override
    public Map<String, String> findNicknames(Collection<String> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        Set<Long> ids = userIds.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .map(PortalUserNicknameProvider::parseId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        List<BlogUser> users = blogUserMapper.selectList(Wrappers.<BlogUser>lambdaQuery()
                .select(BlogUser::getLtUuid, BlogUser::getNickname)
                .in(BlogUser::getLtUuid, ids));
        Map<String, String> nicknames = new HashMap<>();
        for (BlogUser user : users) {
            if (Objects.nonNull(user.getLtUuid())) {
                nicknames.put(String.valueOf(user.getLtUuid()), user.getNickname());
            }
        }
        return nicknames;
    }

    private static Long parseId(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
