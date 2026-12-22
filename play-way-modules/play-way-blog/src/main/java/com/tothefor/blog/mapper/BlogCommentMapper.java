package com.tothefor.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.blog.pojo.entity.BlogComment;
import org.apache.ibatis.annotations.Mapper;

/** 博客评论 Mapper */
@Mapper
public interface BlogCommentMapper extends BaseMapper<BlogComment> {
}
