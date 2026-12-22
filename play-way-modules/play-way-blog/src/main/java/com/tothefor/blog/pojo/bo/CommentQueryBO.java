package com.tothefor.blog.pojo.bo;

import com.tothefor.core.entity.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 评论分页查询入参 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CommentQueryBO extends PageParam {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 文章ID */
    private Long articleId;

    /** 状态：0-待审核，1-已通过，2-已拒绝 */
    private Integer status;

    /** 昵称/内容关键字 */
    private String keyword;
}
