package com.tothefor.blog.pojo.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/** 文章新增/编辑入参 */
@Data
public class ArticleBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 文章标题 */
    private String title;

    /** 文章摘要 */
    private String excerpt;

    /** 列表封面图 objectKey */
    private String indexImg;

    /** 详情横幅图 objectKey */
    private String bannerImg;

    /** 文章正文（Markdown） */
    private String content;

    /** 作者用户ID */
    private String authorId;

    /** 作者昵称 */
    private String authorName;

    /** 是否置顶：1-是，0-否（对应数据库列 is_top） */
    private Integer top;

    /** 是否显示分类栏：1-是，0-否（对应数据库列 is_category_bar） */
    private Integer categoryBar;

    /** 状态：0-草稿，1-未发布，2-已发布，3-已下架 */
    private Integer status;

    /** 基础浏览量 */
    private Integer baseViews;

    /** 发布时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime publishTime;

    /** 分类ID列表 */
    private List<Long> categoryIds;

    /** 标签ID列表 */
    private List<Long> tagIds;
}
