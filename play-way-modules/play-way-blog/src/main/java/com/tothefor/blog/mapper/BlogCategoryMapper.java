package com.tothefor.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.blog.pojo.entity.BlogCategory;
import org.apache.ibatis.annotations.Mapper;

/** 博客分类 Mapper */
@Mapper
public interface BlogCategoryMapper extends BaseMapper<BlogCategory> {
}
