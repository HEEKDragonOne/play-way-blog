package com.tothefor.relation.vo;

import com.tothefor.relation.entity.RelationActivity;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 关联组件出参 */
@Data
@AutoMapper(target = RelationActivity.class)
public class RelationActivityVO implements Serializable {

    private static final long serialVersionUID = 1L;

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

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
