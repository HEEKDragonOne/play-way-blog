package com.tothefor.blog.pojo.vo;

import com.tothefor.blog.pojo.entity.BlogPageSocial;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;

/** 页面社交链接出参 */
@Data
@AutoMapper(target = BlogPageSocial.class)
public class PageSocialVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 社交平台标识 */
    private String platform;

    /** 社交链接地址 */
    private String url;

    /** 图标名称 */
    private String icon;

    /** 排序 */
    private Integer sort;
}
