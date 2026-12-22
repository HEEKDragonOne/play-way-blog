package com.tothefor.blog.pojo.bo;

import lombok.Data;

import java.io.Serializable;

/** 站点配置批量保存项 */
@Data
public class SettingItemBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 配置键 */
    private String configKey;

    /** 配置值 */
    private String configValue;

    /** 配置说明 */
    private String remark;
}
