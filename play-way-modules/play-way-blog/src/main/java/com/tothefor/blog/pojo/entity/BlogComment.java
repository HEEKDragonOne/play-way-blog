package com.tothefor.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.blog.pojo.vo.CommentVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 博客评论实体 */
@Data
@TableName("blog_comment")
@AutoMapper(target = CommentVO.class)
public class BlogComment implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID，自增 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 文章ID */
    @TableField("article_id")
    private Long articleId;

    /** 父评论ID，0 表示顶级 */
    @TableField("parent_id")
    private Long parentId;

    /** 被回复的评论ID，0 表示无 */
    @TableField("reply_id")
    private Long replyId;

    /** 评论用户ID */
    @TableField("user_id")
    private String userId;

    /** 评论者昵称 */
    @TableField("nickname")
    private String nickname;

    /** 评论者邮箱 */
    @TableField("email")
    private String email;

    /** 评论内容 */
    @TableField("content")
    private String content;

    /** 评论 IP */
    @TableField("ip")
    private String ip;

    /** User-Agent */
    @TableField("user_agent")
    private String userAgent;

    /** 状态：0-待审核，1-已通过，2-已拒绝 */
    @TableField("status")
    private Integer status;

    /** 审核来源：PENDING-未自动审核/待审核，AUTO-系统自动审核，MANUAL-人工审核 */
    @TableField("review_source")
    private String reviewSource;

    /** 审核理由（自动审核记录Laya判定与敏感词命中，人工审核记录操作管理员） */
    @TableField("review_reason")
    private String reviewReason;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
