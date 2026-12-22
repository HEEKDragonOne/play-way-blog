package com.tothefor.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.blog.pojo.entity.BlogLink;
import org.apache.ibatis.annotations.Mapper;

/** 友情链接 Mapper */
@Mapper
public interface BlogLinkMapper extends BaseMapper<BlogLink> {
}
