package com.tothefor.blog.pojo.vo;

import com.tothefor.blog.pojo.entity.BlogTag;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;

/** 标签出参 */
@Data
@AutoMapper(target = BlogTag.class)
public class TagVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 标签ID */
    private Long id;

    /** 标签名称 */
    private String name;

    /** 关联文章数 */
    private Integer articleCount;
}
