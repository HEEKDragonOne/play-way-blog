package com.tothefor.blog.pojo.bo;

import com.tothefor.core.annotation.Xss;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/** 前台评论提交入参 */
@Data
public class CommentSubmitBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 文章业务ID（雪花ID，字符串避免精度丢失） */
    @NotBlank(message = "文章ID不能为空")
    private String ltUuid;

    /** 父评论ID，0 表示顶级评论 */
    private Long parentId = 0L;

    /** 被回复的评论ID，0 表示无 */
    private Long replyId = 0L;

    /** 评论者邮箱（可选） */
    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱不能超过128个字符")
    private String email;

    /** 评论内容 */
    @NotBlank(message = "评论内容不能为空")
    @Size(max = 128, message = "评论内容不能超过128个字符")
    @Xss
    private String content;
}
