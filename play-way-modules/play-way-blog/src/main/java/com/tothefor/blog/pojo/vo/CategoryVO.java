package com.tothefor.blog.pojo.vo;

import com.tothefor.blog.pojo.entity.BlogCategory;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** 分类出参，支持树形结构 */
@Data
@AutoMapper(target = BlogCategory.class)
public class CategoryVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 分类ID */
    private Long id;

    /** 分类名称 */
    private String name;

    /** 父分类ID */
    private Long parentId;

    /** 分类描述 */
    private String description;

    /** 排序 */
    private Integer sort;

    /** 分类下文章数（含子分类） */
    private Integer articleCount;

    /** 子分类 */
    private List<CategoryVO> children = new ArrayList<>();
}
