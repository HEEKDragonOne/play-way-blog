package com.tothefor.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.blog.pojo.vo.CabinetVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 文件柜分享实体，对应表 blog_file_cabinet */
@Data
@TableName("blog_file_cabinet")
@AutoMapper(target = CabinetVO.class)
public class BlogFileCabinet implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID，自增 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 取件口令（全局唯一） */
    @TableField("code")
    private String code;

    /** 文件显示名或文本标题 */
    @TableField("title")
    private String title;

    /** 分享类型：FILE 文件 / TEXT 文本 */
    @TableField("content_type")
    private String contentType;

    /** 对象存储键（文本文件为空） */
    @TableField("object_key")
    private String objectKey;

    /** 文件 MIME 类型（文本文件为空） */
    @TableField("mime_type")
    private String mimeType;

    /** 文本内容（文件类型为空） */
    @TableField("text_content")
    private String textContent;

    /** 文件大小（字节，文本按 UTF-8 字节数计） */
    @TableField("file_size")
    private Long fileSize;

    /** 文件扩展名（不含点） */
    @TableField("ext")
    private String ext;

    /** 过期时间（空表示永久） */
    @TableField("expire_time")
    private LocalDateTime expireTime;

    /** 最大取件次数（空表示不限） */
    @TableField("max_views")
    private Integer maxViews;

    /** 已取件次数 */
    @TableField("views")
    private Integer views;

    /** 状态：1-可取件，0-管理员停用不可取 */
    @TableField("status")
    private Integer status;

    /** 寄件人IP */
    @TableField("upload_ip")
    private String uploadIp;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 分享人用户ID（登录用户 lt_uuid，游客为空） */
    @TableField("user_id")
    private String userId;

    /** 分享人昵称快照（登录用户为分享时昵称，展示时按 user_id 实时取用户表；游客固定匿名用户） */
    @TableField("nickname")
    private String nickname;
}
