package com.tothefor.blog.pojo.vo;

import lombok.Data;

/** 前台公开配置出参（评论与注册开关） */
@Data
public class PortalConfigVO {

    /** 是否开启匿名评论 */
    private Boolean commentAnonymous;

    /** 是否开启注册 */
    private Boolean registerEnabled;
}
