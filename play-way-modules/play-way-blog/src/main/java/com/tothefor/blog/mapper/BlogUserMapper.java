package com.tothefor.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.blog.pojo.entity.BlogUser;
import org.apache.ibatis.annotations.Mapper;

/** 博客后台用户 Mapper */
@Mapper
public interface BlogUserMapper extends BaseMapper<BlogUser> {
}
