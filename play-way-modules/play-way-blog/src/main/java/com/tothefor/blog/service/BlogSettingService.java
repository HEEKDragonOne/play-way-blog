package com.tothefor.blog.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.tothefor.blog.pojo.bo.SettingItemBO;
import com.tothefor.blog.pojo.entity.BlogSetting;
import com.tothefor.blog.pojo.vo.SettingVO;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** 站点配置服务 */
public interface BlogSettingService extends IService<BlogSetting> {

    /**
     * 查询全部配置。
     *
     * @return 配置出参列表
     */
    List<SettingVO> listSettings();

    /**
     * 批量保存配置，存在则更新，不存在则新增。
     *
     * @param items 配置项列表
     */
    void saveItems(List<SettingItemBO> items);

    /**
     * 按配置键读取配置值，不存在时返回默认值。
     *
     * @param key          配置键
     * @param defaultValue 默认值
     * @return 配置值或默认值
     */
    String getConfigValue(String key, String defaultValue);

    /**
     * 按配置键读取布尔配置，值为 true/1 时返回 true，其余返回默认值。
     *
     * @param key          配置键
     * @param defaultValue 默认值
     * @return 布尔配置值
     */
    boolean getBoolean(String key, boolean defaultValue);

    /**
     * 按多个配置键一次查询，避免同一流程反复查配置表。
     *
     * @param keys 配置键集合
     * @return 配置键与配置值的映射，不存在的键不包含在内
     */
    Map<String, String> getConfigValues(Collection<String> keys);

    /**
     * 一次读取多个布尔配置，值与 getBoolean 的解析规则一致。
     *
     * @param keys         配置键集合
     * @param defaultValue 缺失或非法值时的默认值
     * @return 配置键与布尔值的映射
     */
    Map<String, Boolean> getBooleans(Collection<String> keys, boolean defaultValue);

    /** 布尔配置解析：true/1 为真，false/0 为假，其余取默认值 */
    static boolean parseBoolean(String value, boolean defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        String trimmed = value.trim();
        if ("true".equalsIgnoreCase(trimmed) || "1".equals(trimmed)) {
            return true;
        }
        if ("false".equalsIgnoreCase(trimmed) || "0".equals(trimmed)) {
            return false;
        }
        return defaultValue;
    }
}
