package com.tothefor.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;

/** 标签出参 */
@Data
public class TagVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 标签ID */
    private Long id;

    /** 标签名称 */
    private String name;

    /** 关联文章数 */
    private Integer articleCount;
}
