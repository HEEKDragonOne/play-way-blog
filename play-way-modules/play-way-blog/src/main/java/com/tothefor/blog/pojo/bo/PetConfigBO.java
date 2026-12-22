package com.tothefor.blog.pojo.bo;

import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/** 看门狗配置保存入参 */
@Data
public class PetConfigBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 是否在前台展示看门狗 */
    private Boolean enabled;

    /** 看门狗完整配置（JSON 对象：display/security/messages/rules） */
    private Map<String, Object> config;
}
