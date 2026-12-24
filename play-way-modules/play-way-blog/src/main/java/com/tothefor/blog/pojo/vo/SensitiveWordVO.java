package com.tothefor.blog.pojo.vo;

import com.tothefor.blog.enums.WordType;
import com.tothefor.blog.pojo.entity.SensitiveWord;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 敏感词出参 */
@Data
@AutoMapper(target = SensitiveWord.class)
public class SensitiveWordVO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 词内容 */
    private String word;

    /** 名单类型 */
    private WordType wordType;

    /** 词分类 */
    private String category;

    /** 是否启用 */
    private Boolean enabled;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
