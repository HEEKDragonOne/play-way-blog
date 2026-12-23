package com.tothefor.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.blog.pojo.vo.ArticleVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 博客文章实体 */
@Data
@TableName("blog_article")
@AutoMapper(target = ArticleVO.class)
public class BlogArticle implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID，自增 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 对外业务ID（雪花ID，唯一） */
    @TableField("lt_uuid")
    private Long ltUuid;

    /** 文章标题 */
    @TableField("title")
    private String title;

    /** 文章摘要 */
    @TableField("excerpt")
    private String excerpt;

    /** 列表封面图 objectKey */
    @TableField("index_img")
    private String indexImg;

    /** 详情横幅图 objectKey */
    @TableField("banner_img")
    private String bannerImg;

    /** 文章正文（Markdown） */
    @TableField("content")
    private String content;

    /** 作者用户ID */
    @TableField("author_id")
    private String authorId;

    /** 作者昵称 */
    @TableField("author_name")
    private String authorName;

    /** 是否置顶：1-是，0-否（对应数据库列 is_top） */
    @TableField("is_top")
    private Integer top;

    /** 是否显示分类栏：1-是，0-否（对应数据库列 is_category_bar） */
    @TableField("is_category_bar")
    private Integer categoryBar;

    /** 状态：0-草稿，1-未发布，2-已发布，3-已下架 */
    @TableField("status")
    private Integer status;

    /** 基础浏览量 */
    @TableField("base_views")
    private Integer baseViews;

    /** 发布时间 */
    @TableField("publish_time")
    private LocalDateTime publishTime;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
