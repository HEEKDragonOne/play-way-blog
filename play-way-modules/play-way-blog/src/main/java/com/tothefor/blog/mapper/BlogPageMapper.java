package com.tothefor.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.blog.pojo.entity.BlogPage;
import org.apache.ibatis.annotations.Mapper;

/** 独立页面 Mapper */
@Mapper
public interface BlogPageMapper extends BaseMapper<BlogPage> {
}
