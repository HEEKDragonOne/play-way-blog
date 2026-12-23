package com.tothefor.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;

/** 管理端查看文件柜分享内容（不消耗取件次数） */
@Data
public class CabinetDetailVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 取件口令 */
    private String code;

    /** 文件显示名或文本标题 */
    private String title;

    /** 分享类型：FILE / TEXT */
    private String contentType;

    /** 文本内容，仅 TEXT 类型有值 */
    private String text;

    /** 文件 MIME 类型，仅 FILE 类型有值 */
    private String mimeType;

    /** 文件或文本字节大小 */
    private Long fileSize;
}
