package com.tothefor.blog.service;

import com.tothefor.blog.pojo.bo.PetConfigBO;
import com.tothefor.blog.pojo.vo.PetConfigVO;

/** 看门狗配置服务 */
public interface PetConfigService {

    /**
     * 后台查询：返回当前配置、默认配置与更新时间。
     *
     * @return 配置出参
     */
    PetConfigVO getAdminConfig();

    /**
     * 前台查询：仅返回展示开关与运行配置，不暴露默认配置。
     *
     * @return 配置出参
     */
    PetConfigVO getPublicConfig();

    /**
     * 保存看门狗配置。
     *
     * @param bo 配置入参
     */
    void saveConfig(PetConfigBO bo);

    /**
     * 恢复为系统默认配置并开启前台展示。
     */
    void reset();
}
