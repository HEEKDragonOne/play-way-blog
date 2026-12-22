package com.tothefor.blog.pojo.bo;

import com.tothefor.blog.enums.WordType;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/** 敏感词批量导入入参 */
@Data
public class SensitiveWordBatchBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 名单类型：BLACK / WHITE */
    private WordType wordType;

    /** 词分类：广告、军火等，可为空 */
    private String category;

    /** 词列表（去重、去空后导入） */
    private List<String> words;

    /** 备注 */
    private String remark;
}
