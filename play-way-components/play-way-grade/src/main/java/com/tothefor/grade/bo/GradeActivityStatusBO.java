package com.tothefor.grade.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 等级组件活动状态变更入参对象
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
public class GradeActivityStatusBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 等级活动主键 */
    private Long activityId;

    /** 目标状态：1-启用，0-禁用 */
    private Integer status;
}
