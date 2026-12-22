package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.blog.pojo.bo.PetConfigBO;
import com.tothefor.blog.pojo.bo.SettingItemBO;
import com.tothefor.blog.pojo.entity.BlogSetting;
import com.tothefor.blog.service.BlogSettingService;
import com.tothefor.blog.service.PetConfigService;
import com.tothefor.blog.pojo.vo.PetConfigVO;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** 看门狗配置服务实现 */
@Service
@Slf4j
@RequiredArgsConstructor
public class PetConfigServiceImpl implements PetConfigService {

    /** 展示开关配置键 */
    private static final String KEY_ENABLED = "pet_enabled";

    /** 完整配置配置键 */
    private static final String KEY_CONFIG = "pet_config";

    /** 默认配置资源 */
    private static final String DEFAULT_RESOURCE = "pet-config-default.json";

    /** 默认展示状态：与改造前行为一致，升级后宠物仍然在岗 */
    private static final boolean DEFAULT_ENABLED = true;

    private final BlogSettingService settingService;
    private final ObjectMapper objectMapper;

    /** 系统默认配置，服务启动时从 classpath 读取一次 */
    private Map<String, Object> defaultConfig;

    @PostConstruct
    public void loadDefaultConfig() {
        try (InputStream input = new ClassPathResource(DEFAULT_RESOURCE).getInputStream()) {
            defaultConfig = objectMapper.readValue(input, new TypeReference<Map<String, Object>>() {
            });
        } catch (IOException e) {
            throw new IllegalStateException("读取看门狗默认配置失败：" + DEFAULT_RESOURCE, e);
        }
        ensurePersisted();
    }

    /** 启动时把默认配置写入数据库（仅补齐缺失项，不覆盖已有配置） */
    private void ensurePersisted() {
        try {
            if (findSetting(KEY_ENABLED) == null) {
                SettingItemBO item = new SettingItemBO();
                item.setConfigKey(KEY_ENABLED);
                item.setConfigValue(String.valueOf(DEFAULT_ENABLED));
                item.setRemark("是否在前台展示看门狗");
                settingService.saveItems(List.of(item));
            }
            if (findSetting(KEY_CONFIG) == null) {
                SettingItemBO item = new SettingItemBO();
                item.setConfigKey(KEY_CONFIG);
                item.setConfigValue(objectMapper.writeValueAsString(defaultConfig));
                item.setRemark("看门狗显示、风控与规则配置（JSON）");
                settingService.saveItems(List.of(item));
            }
        } catch (Exception e) {
            // 数据库尚未就绪或表不存在时不能阻断启动；后台保存接口仍可正常落库
            log.warn("看门狗默认配置落库失败：{}", e.getMessage());
        }
    }

    @Override
    public PetConfigVO getAdminConfig() {
        PetConfigVO vo = buildConfig();
        vo.setDefaultConfig(copy(defaultConfig));
        return vo;
    }

    @Override
    public PetConfigVO getPublicConfig() {
        return buildConfig();
    }

    @Override
    public void saveConfig(PetConfigBO bo) {
        if (bo == null || bo.getEnabled() == null) {
            throw new BizRuntimeException("缺少前台展示开关");
        }
        Map<String, Object> config = bo.getConfig();
        if (config == null || config.isEmpty()) {
            config = copy(defaultConfig);
        }
        String json;
        try {
            json = objectMapper.writeValueAsString(config);
        } catch (IOException e) {
            throw new BizRuntimeException("看门狗配置序列化失败：" + e.getMessage());
        }

        SettingItemBO enabledItem = new SettingItemBO();
        enabledItem.setConfigKey(KEY_ENABLED);
        enabledItem.setConfigValue(String.valueOf(bo.getEnabled()));
        enabledItem.setRemark("是否在前台展示看门狗");

        SettingItemBO configItem = new SettingItemBO();
        configItem.setConfigKey(KEY_CONFIG);
        configItem.setConfigValue(json);
        configItem.setRemark("看门狗显示、风控与规则配置（JSON）");

        settingService.saveItems(List.of(enabledItem, configItem));
    }

    @Override
    public void reset() {
        PetConfigBO bo = new PetConfigBO();
        bo.setEnabled(DEFAULT_ENABLED);
        bo.setConfig(copy(defaultConfig));
        saveConfig(bo);
    }

    /**
     * 组装配置出参：数据库未配置时用默认值，已配置部分与默认值做深合并，
     * 保证新增配置项在旧数据上也能拿到默认值。
     *
     * @return 配置出参
     */
    private PetConfigVO buildConfig() {
        PetConfigVO vo = new PetConfigVO();
        BlogSetting enabledSetting = findSetting(KEY_ENABLED);
        vo.setEnabled(enabledSetting == null || !StringUtils.hasText(enabledSetting.getConfigValue())
                ? DEFAULT_ENABLED
                : Boolean.parseBoolean(enabledSetting.getConfigValue()));

        Map<String, Object> config = copy(defaultConfig);
        BlogSetting configSetting = findSetting(KEY_CONFIG);
        if (configSetting != null && StringUtils.hasText(configSetting.getConfigValue())) {
            try {
                Map<String, Object> saved = objectMapper.readValue(
                        configSetting.getConfigValue(), new TypeReference<Map<String, Object>>() {
                        });
                deepMerge(config, saved);
            } catch (Exception e) {
                // 历史数据可能被写坏（如多余的括号）。单条脏配置不应导致后台配置页与前台接口
                // 整体不可用，这里降级到系统默认配置并告警，管理端保存一次即可覆盖修复。
                log.warn("看门狗配置 pet_config 解析失败，已降级使用默认配置：{}", e.getMessage());
            }
        }
        vo.setConfig(config);

        LocalDateTime updateTime = configSetting == null ? null : configSetting.getUpdateTime();
        if (enabledSetting != null && enabledSetting.getUpdateTime() != null
                && (updateTime == null || enabledSetting.getUpdateTime().isAfter(updateTime))) {
            updateTime = enabledSetting.getUpdateTime();
        }
        vo.setUpdateTime(updateTime);
        return vo;
    }

    /**
     * 查询单个配置项。
     *
     * @param key 配置键
     * @return 配置项，不存在返回 null
     */
    private BlogSetting findSetting(String key) {
        return settingService.getOne(Wrappers.<BlogSetting>lambdaQuery()
                .eq(BlogSetting::getConfigKey, key)
                .select(BlogSetting::getConfigValue, BlogSetting::getUpdateTime), false);
    }

    /**
     * 深合并：Map 递归合并，数组/列表与标量以保存值为准。
     *
     * @param target 默认配置
     * @param source 保存的配置
     */
    @SuppressWarnings("unchecked")
    private void deepMerge(Map<String, Object> target, Map<String, Object> source) {
        source.forEach((key, value) -> {
            Object current = target.get(key);
            if (value instanceof Map<?, ?> valueMap && current instanceof Map<?, ?> currentMap) {
                Map<String, Object> typedCurrent = (Map<String, Object>) currentMap;
                deepMerge(typedCurrent, (Map<String, Object>) valueMap);
            } else {
                target.put(key, value);
            }
        });
    }

    /**
     * 复制 Map，避免修改缓存的默认配置对象。
     *
     * @param source 源配置
     * @return 副本
     */
    private Map<String, Object> copy(Map<String, Object> source) {
        return objectMapper.convertValue(source, new TypeReference<Map<String, Object>>() {
        });
    }
}
