package com.tothefor.blog.pojo.vo;

import com.tothefor.blog.pojo.entity.BlogUser;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;

/** 前台用户公开资料出参（仅头像、昵称等可公开字段） */
@Data
@AutoMapper(target = BlogUser.class)
public class PortalUserProfileVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户业务ID（雪花ID），序列化为字符串避免精度丢失 */
    private String ltUuid;

    /** 显示昵称 */
    private String nickname;

    /** 头像 objectKey */
    private String avatar;
}
