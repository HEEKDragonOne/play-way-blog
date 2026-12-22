package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tothefor.blog.pojo.bo.SettingItemBO;
import com.tothefor.blog.pojo.entity.BlogSetting;
import com.tothefor.blog.mapper.BlogSettingMapper;
import com.tothefor.blog.service.BlogSettingService;
import com.tothefor.blog.pojo.vo.SettingVO;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 站点配置服务实现 */
@Service
public class BlogSettingServiceImpl extends ServiceImpl<BlogSettingMapper, BlogSetting>
        implements BlogSettingService {

    @Override
    public List<SettingVO> listSettings() {
        return list(Wrappers.<BlogSetting>lambdaQuery()
                .select(BlogSetting::getId, BlogSetting::getConfigKey, BlogSetting::getConfigValue,
                        BlogSetting::getRemark, BlogSetting::getCreateTime, BlogSetting::getUpdateTime)
                .orderByAsc(BlogSetting::getId))
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveItems(List<SettingItemBO> items) {
        if (CollectionUtils.isEmpty(items)) {
            return;
        }
        List<String> keys = items.stream()
                .map(item -> item.getConfigKey() == null ? null : item.getConfigKey().trim())
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        if (keys.isEmpty()) {
            return;
        }
        Map<String, BlogSetting> existing = list(Wrappers.<BlogSetting>lambdaQuery()
                        .in(BlogSetting::getConfigKey, keys)
                        .select(BlogSetting::getId, BlogSetting::getConfigKey,
                                BlogSetting::getConfigValue, BlogSetting::getRemark))
                .stream()
                .collect(Collectors.toMap(BlogSetting::getConfigKey, Function.identity(), (a, b) -> a));
        for (SettingItemBO item : items) {
            if (!StringUtils.hasText(item.getConfigKey())) {
                continue;
            }
            String key = item.getConfigKey().trim();
            BlogSetting setting = existing.get(key);
            if (setting == null) {
                setting = new BlogSetting();
                setting.setConfigKey(key);
                setting.setConfigValue(item.getConfigValue());
                setting.setRemark(item.getRemark());
                save(setting);
                existing.put(key, setting);
            } else {
                BlogSetting update = new BlogSetting();
                update.setId(setting.getId());
                update.setConfigValue(item.getConfigValue());
                if (StringUtils.hasText(item.getRemark())) {
                    update.setRemark(item.getRemark());
                }
                updateById(update);
                setting.setConfigValue(item.getConfigValue());
            }
        }
    }

    @Override
    public String getConfigValue(String key, String defaultValue) {
        if (!StringUtils.hasText(key)) {
            return defaultValue;
        }
        BlogSetting setting = getOne(Wrappers.<BlogSetting>lambdaQuery()
                .eq(BlogSetting::getConfigKey, key.trim())
                .select(BlogSetting::getConfigValue), false);
        return setting == null || !StringUtils.hasText(setting.getConfigValue())
                ? defaultValue : setting.getConfigValue();
    }

    @Override
    public boolean getBoolean(String key, boolean defaultValue) {
        return BlogSettingService.parseBoolean(getConfigValue(key, null), defaultValue);
    }

    @Override
    public Map<String, String> getConfigValues(Collection<String> keys) {
        if (CollectionUtils.isEmpty(keys)) {
            return Collections.emptyMap();
        }
        List<String> validKeys = keys.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .toList();
        if (validKeys.isEmpty()) {
            return Collections.emptyMap();
        }
        return list(Wrappers.<BlogSetting>lambdaQuery()
                        .in(BlogSetting::getConfigKey, validKeys)
                        .select(BlogSetting::getConfigKey, BlogSetting::getConfigValue))
                .stream()
                .collect(Collectors.toMap(BlogSetting::getConfigKey,
                        setting -> setting.getConfigValue() == null ? "" : setting.getConfigValue(),
                        (a, b) -> a));
    }

    @Override
    public Map<String, Boolean> getBooleans(Collection<String> keys, boolean defaultValue) {
        Map<String, String> values = getConfigValues(keys);
        Map<String, Boolean> result = new java.util.HashMap<>();
        for (String key : keys) {
            String normalized = key == null ? null : key.trim();
            result.put(key, BlogSettingService.parseBoolean(values.get(normalized), defaultValue));
        }
        return result;
    }

    /**
     * 配置实体转出参。
     *
     * @param setting 配置实体
     * @return 配置出参
     */
    private SettingVO toVO(BlogSetting setting) {
        SettingVO vo = new SettingVO();
        BeanUtils.copyProperties(setting, vo);
        return vo;
    }
}
