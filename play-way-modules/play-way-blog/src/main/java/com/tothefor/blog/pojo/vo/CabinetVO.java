package com.tothefor.blog.pojo.vo;

import com.tothefor.blog.pojo.entity.BlogFileCabinet;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 文件柜分享信息与取件凭据 */
@Data
@AutoMapper(target = BlogFileCabinet.class)
public class CabinetVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID（管理端使用） */
    private Long id;

    /** 取件口令 */
    private String code;

    /** 文件显示名或文本标题 */
    private String title;

    /** 分享类型：FILE / TEXT */
    private String contentType;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 文件扩展名 */
    private String ext;

    /** 过期时间，空表示永久 */
    private LocalDateTime expireTime;

    /** 最大取件次数，空表示不限 */
    private Integer maxViews;

    /** 已取件次数 */
    private Integer views;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 分享人用户ID（登录用户 lt_uuid，游客为空） */
    private String userId;

    /** 分享人展示昵称（登录用户为用户表实时昵称，游客为匿名用户） */
    private String nickname;

    /** 状态：1-可取，0-管理员停用不可取 */
    private Integer status;

    /** 是否已过期 */
    private Boolean expired;

    /** 是否已达到取件上限 */
    private Boolean exhausted;
}
