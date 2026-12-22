package com.tothefor.blog.pojo.bo;

import com.tothefor.blog.enums.WordType;
import lombok.Data;

import java.io.Serializable;

/** 敏感词列表查询入参 */
@Data
public class SensitiveWordQueryBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 按名单类型筛选：BLACK / WHITE，空表示全部 */
    private WordType wordType;

    /** 按分类筛选，空表示全部 */
    private String category;

    /** 仅看未分类（category 为空）的词 */
    private Boolean uncategorized;

    /** 按词内容模糊搜索 */
    private String keyword;

    /** 仅看启用项 */
    private Boolean enabledOnly;
}
