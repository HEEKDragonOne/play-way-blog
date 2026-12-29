package com.tothefor.relation.vo;

import com.tothefor.relation.entity.Relation;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 用户关联关系出参 */
@Data
@AutoMapper(target = Relation.class)
public class RelationVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String businessCode;

    private String relationCode;

    private String userId;

    private String targetUserId;

    /** 1-有效，0-已解除 */
    private Integer status;

    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
