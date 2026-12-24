package com.tothefor.blog.pojo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tothefor.blog.pojo.entity.BlogLink;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 友情链接出参 */
@Data
@AutoMapper(target = BlogLink.class)
public class LinkVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 站点名称 */
    private String title;

    /** 站点链接 */
    private String link;

    /** 站点头像/Logo objectKey */
    private String avatar;

    /** 站点简介 */
    private String intro;

    /** 排序，值越小越靠前 */
    private Integer sort;

    /** 状态：1-显示，0-隐藏 */
    private Integer status;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
