package com.tothefor.blog.pojo.bo;

import com.tothefor.blog.pojo.entity.BlogCategory;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;

/** 分类新增/编辑入参 */
@Data
@AutoMapper(target = BlogCategory.class)
public class CategorySaveBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 分类名称 */
    private String name;

    /** 父分类ID，0 表示顶级 */
    private Long parentId;

    /** 分类描述 */
    private String description;

    /** 排序，值越小越靠前 */
    private Integer sort;
}
