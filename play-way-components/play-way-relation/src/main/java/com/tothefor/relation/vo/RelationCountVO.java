package com.tothefor.relation.vo;

import lombok.Data;

import java.io.Serializable;

/** 用户关联数量统计出参 */
@Data
public class RelationCountVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 作为发起方的有效关联数（user_id = 用户） */
    private long sourceCount;

    /** 作为目标方的有效关联数（target_user_id = 用户） */
    private long targetCount;
}
