package com.tothefor.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.blog.pojo.vo.CategoryVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 博客分类实体 */
@Data
@TableName("blog_category")
@AutoMapper(target = CategoryVO.class)
public class BlogCategory implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID，自增 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 分类名称 */
    @TableField("name")
    private String name;

    /** 父分类ID，0 表示顶级 */
    @TableField("parent_id")
    private Long parentId;

    /** 分类描述 */
    @TableField("description")
    private String description;

    /** 排序，值越小越靠前 */
    @TableField("sort")
    private Integer sort;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
