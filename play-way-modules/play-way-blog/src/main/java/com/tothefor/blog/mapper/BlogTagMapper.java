package com.tothefor.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.blog.pojo.entity.BlogTag;
import org.apache.ibatis.annotations.Mapper;

/** 博客标签 Mapper */
@Mapper
public interface BlogTagMapper extends BaseMapper<BlogTag> {
}
