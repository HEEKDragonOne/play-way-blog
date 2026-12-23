package com.tothefor.blog.pojo.vo;

import lombok.Data;

/** 前台公开配置出参（评论、注册与文件柜开关） */
@Data
public class PortalConfigVO {

    /** 是否开启匿名评论 */
    private Boolean commentAnonymous;

    /** 是否开启注册 */
    private Boolean registerEnabled;

    /** 是否开启文件柜分享 */
    private Boolean cabinetEnabled;

    /** 是否允许匿名使用文件柜分享 */
    private Boolean cabinetAnonymous;
}
