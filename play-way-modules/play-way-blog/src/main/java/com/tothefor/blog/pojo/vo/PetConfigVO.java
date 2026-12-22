package com.tothefor.blog.pojo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

/** 看门狗配置出参 */
@Data
public class PetConfigVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 是否在前台展示看门狗 */
    private Boolean enabled;

    /** 看门狗完整配置（JSON 对象：display/security/messages/rules） */
    private Map<String, Object> config;

    /** 系统默认配置，仅后台接口返回，供"恢复默认"使用 */
    private Map<String, Object> defaultConfig;

    /** 配置更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
