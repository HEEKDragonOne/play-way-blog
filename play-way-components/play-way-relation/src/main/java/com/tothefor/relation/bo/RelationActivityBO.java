package com.tothefor.relation.bo;

import com.tothefor.relation.entity.RelationActivity;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 关联组件创建与更新入参 */
@Data
@AutoMapper(target = RelationActivity.class)
public class RelationActivityBO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 更新时必填 */
    private Long id;

    private String businessCode;

    private String relationCode;

    private String activityName;

    /** 活动介绍（Markdown 源码） */
    private String description;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    /** 1-启用，0-禁用 */
    private Integer status;
}
