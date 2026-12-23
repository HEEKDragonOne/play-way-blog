package com.tothefor.blog.pojo.bo;

import com.tothefor.blog.pojo.entity.BlogTag;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;

/** 标签新增/编辑入参 */
@Data
@AutoMapper(target = BlogTag.class)
public class TagSaveBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 标签名称 */
    private String name;
}
