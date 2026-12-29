package com.tothefor.relation.bo;

import com.tothefor.relation.entity.Relation;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;

/** 创建用户关联关系入参 */
@Data
@AutoMapper(target = Relation.class)
public class RelationBO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String businessCode;

    private String relationCode;

    private String userId;

    private String targetUserId;

    private String remark;
}
