package com.tothefor.core.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 数据库实体基类，为所有业务实体提供主键、审计时间与逻辑删除等通用字段 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BaseEntity implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID，由数据库生成。
     */
    private Long id;

    /**
     * 创建时间，记录落库时自动填充。
     */
    private LocalDateTime createTime;

    /**
     * 更新时间，每次更新时自动填充。
     */
    private LocalDateTime updateTime;

    /**
     * 创建人，记录创建者标识。
     */
    private String createUser;

    /**
     * 更新人，记录最近一次更新者标识。
     */
    private String updateUser;

    /**
     * 逻辑删除标记：0-未删除，1-已删除。
     */
    private Integer deleted;
}
