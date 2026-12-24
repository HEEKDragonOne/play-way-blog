package com.tothefor.blog.pojo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tothefor.blog.pojo.entity.BlogPage;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** 独立页面出参 */
@Data
@AutoMapper(target = BlogPage.class)
public class PageVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 页面标识 */
    private String pageKey;

    /** 页面标题/署名 */
    private String title;

    /** 页面头像 objectKey */
    private String avatar;

    /** 页面副标题/简介 */
    private String intro;

    /** 页面正文（Markdown） */
    private String content;

    /** 状态：1-发布，0-草稿 */
    private Integer status;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    /** 社交链接列表 */
    private List<PageSocialVO> socials = new ArrayList<>();
}
