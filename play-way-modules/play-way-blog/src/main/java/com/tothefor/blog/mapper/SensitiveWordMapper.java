package com.tothefor.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.blog.enums.WordType;
import com.tothefor.blog.pojo.entity.SensitiveWord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 敏感词 Mapper */
@Mapper
public interface SensitiveWordMapper extends BaseMapper<SensitiveWord> {

    /**
     * 批量插入，依赖 (word, word_type) 唯一约束跳过重复，返回实际插入条数。
     */
    int insertBatch(@Param("list") List<SensitiveWord> list);

    /**
     * 查询指定名单类型下启用中的词。
     */
    List<String> selectEnabledWords(@Param("wordType") WordType wordType);
}
