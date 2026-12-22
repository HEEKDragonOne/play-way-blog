package com.tothefor.blog.pojo.bo;

import com.tothefor.core.entity.PageParam;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 文章分页查询入参 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ArticleQueryBO extends PageParam {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 标题/摘要关键字 */
    private String keyword;

    /** 分类ID */
    private Long categoryId;

    /** 标签ID */
    private Long tagId;

    /** 状态：0-草稿，1-未发布，2-已发布，3-已下架 */
    private Integer status;
}
