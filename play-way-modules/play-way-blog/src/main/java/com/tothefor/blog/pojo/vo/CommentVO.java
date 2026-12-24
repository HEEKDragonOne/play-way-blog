package com.tothefor.blog.pojo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tothefor.blog.pojo.entity.BlogComment;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 评论出参 */
@Data
@AutoMapper(target = BlogComment.class)
public class CommentVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 评论ID */
    private Long id;

    /** 文章ID */
    private Long articleId;

    /** 父评论ID，0 表示顶级 */
    private Long parentId;

    /** 被回复的评论ID，0 表示无 */
    private Long replyId;

    /** 评论用户ID */
    private String userId;

    /** 评论者昵称 */
    private String nickname;

    /** 评论者头像（登录用户关联 blog_user.avatar，objectKey；游客为空） */
    private String avatar;

    /** 评论者邮箱 */
    private String email;

    /** 评论内容 */
    private String content;

    /** 评论 IP */
    private String ip;

    /** User-Agent */
    private String userAgent;

    /** 状态：0-待审核，1-已通过，2-已拒绝 */
    private Integer status;

    /** 审核来源：PENDING-未自动审核/待审核，AUTO-系统自动审核，MANUAL-人工审核 */
    private String reviewSource;

    /** 审核理由（自动审核记录Laya判定与敏感词命中，人工审核记录操作管理员） */
    private String reviewReason;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
