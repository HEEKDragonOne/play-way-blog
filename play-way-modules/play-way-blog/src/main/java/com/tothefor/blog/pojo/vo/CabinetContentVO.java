package com.tothefor.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;

/** 文件柜文本取件结果 */
@Data
public class CabinetContentVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 取件口令 */
    private String code;

    /** 文本标题 */
    private String title;

    /** 文本内容 */
    private String text;
}
