package com.tothefor.blog.pojo.bo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/** 独立页面新增/编辑入参 */
@Data
public class PageSaveBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 页面标识，如 about */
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

    /** 社交链接列表 */
    private List<PageSocialBO> socials;
}
