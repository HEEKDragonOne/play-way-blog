package com.tothefor.blog.pojo.bo;

import lombok.Data;

import java.io.Serializable;

/** 标签新增/编辑入参 */
@Data
public class TagSaveBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 标签名称 */
    private String name;
}
