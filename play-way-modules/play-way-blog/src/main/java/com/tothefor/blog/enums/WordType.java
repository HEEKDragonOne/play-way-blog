package com.tothefor.blog.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;

/** 敏感词名单类型 */
public enum WordType {

    /** 黑名单（敏感词） */
    BLACK("BLACK"),

    /** 白名单（豁免词） */
    WHITE("WHITE");

    /** 持久化到数据库的字符串值 */
    @EnumValue
    private final String value;

    WordType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
