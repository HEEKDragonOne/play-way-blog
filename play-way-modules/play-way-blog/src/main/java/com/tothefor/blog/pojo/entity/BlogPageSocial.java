package com.tothefor.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.blog.pojo.vo.PageSocialVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 页面社交链接实体 */
@Data
@TableName("blog_page_social")
@AutoMapper(target = PageSocialVO.class)
public class BlogPageSocial implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID，自增 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 页面ID */
    @TableField("page_id")
    private Long pageId;

    /** 社交平台标识 */
    @TableField("platform")
    private String platform;

    /** 社交链接地址 */
    @TableField("url")
    private String url;

    /** 图标名称 */
    @TableField("icon")
    private String icon;

    /** 排序 */
    @TableField("sort")
    private Integer sort;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
