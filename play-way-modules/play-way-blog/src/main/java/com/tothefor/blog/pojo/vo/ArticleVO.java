package com.tothefor.blog.pojo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.tothefor.blog.pojo.entity.BlogArticle;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/** 文章出参 */
@Data
@AutoMapper(target = BlogArticle.class)
public class ArticleVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 对外业务ID，序列化为字符串避免前端精度丢失 */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long ltUuid;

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

    /** 基础浏览量（后台配置，静态值） */
    private Integer baseViews;

    /** 展示浏览量 = 基础浏览量 + 文章阅读量（Redis 真实累计），详情接口实时计算 */
    private Integer views;

    /** 发布时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime publishTime;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    /** 分类ID列表 */
    private List<Long> categoryIds;

    /** 标签ID列表 */
    private List<Long> tagIds;
}
