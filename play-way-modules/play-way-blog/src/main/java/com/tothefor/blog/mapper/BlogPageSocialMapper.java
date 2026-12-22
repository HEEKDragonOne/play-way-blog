package com.tothefor.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.blog.pojo.entity.BlogPageSocial;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 页面社交链接 Mapper */
@Mapper
public interface BlogPageSocialMapper extends BaseMapper<BlogPageSocial> {

    /** 批量写入页面社交链接，一次 SQL 完成 */
    int insertBatch(@Param("list") List<BlogPageSocial> list);
}
