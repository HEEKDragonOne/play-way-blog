package com.tothefor.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.blog.pojo.vo.PageVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 博客独立页面实体 */
@Data
@TableName("blog_page")
@AutoMapper(target = PageVO.class)
public class BlogPage implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID，自增 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 页面标识，如 about */
    @TableField("page_key")
    private String pageKey;

    /** 页面标题/署名 */
    @TableField("title")
    private String title;

    /** 页面头像 objectKey */
    @TableField("avatar")
    private String avatar;

    /** 页面副标题/简介 */
    @TableField("intro")
    private String intro;

    /** 页面正文（Markdown） */
    @TableField("content")
    private String content;

    /** 状态：1-发布，0-草稿 */
    @TableField("status")
    private Integer status;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
