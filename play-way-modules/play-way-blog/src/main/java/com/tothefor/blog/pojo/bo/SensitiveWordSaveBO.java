package com.tothefor.blog.pojo.bo;

import com.tothefor.blog.enums.WordType;
import com.tothefor.blog.pojo.entity.SensitiveWord;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;

/** 敏感词新增/编辑入参 */
@Data
@AutoMapper(target = SensitiveWord.class)
public class SensitiveWordSaveBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 词内容 */
    private String word;

    /** 名单类型：BLACK / WHITE */
    private WordType wordType;

    /** 词分类：广告、军火等，可为空 */
    private String category;

    /** 是否启用 */
    private Boolean enabled;

    /** 备注 */
    private String remark;
}
