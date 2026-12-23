package com.tothefor.blog.pojo.bo;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/** 文件柜文本分享入参 */
@Data
public class CabinetShareBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 分享文本内容 */
    @Size(max = 100000, message = "文本内容不能超过 100KB")
    private String text;

    /** 标题，可空 */
    @Size(max = 120, message = "标题不能超过 120 字")
    private String title;

    /** 有效期小时数：1/24/168/720，0 表示永久，默认 24 */
    private Integer expireHours;

    /** 最大取件次数：1/5/10，0 表示不限，默认 1 */
    private Integer maxViews;
}
