package com.tothefor.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.blog.pojo.vo.LinkVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 友情链接实体 */
@Data
@TableName("blog_link")
@AutoMapper(target = LinkVO.class)
public class BlogLink implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID，自增 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 站点名称 */
    @TableField("title")
    private String title;

    /** 站点链接 */
    @TableField("link")
    private String link;

    /** 站点头像/Logo objectKey */
    @TableField("avatar")
    private String avatar;

    /** 站点简介 */
    @TableField("intro")
    private String intro;

    /** 排序，值越小越靠前 */
    @TableField("sort")
    private Integer sort;

    /** 状态：1-显示，0-隐藏 */
    @TableField("status")
    private Integer status;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
