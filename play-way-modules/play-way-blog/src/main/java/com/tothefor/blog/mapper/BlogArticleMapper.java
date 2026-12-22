package com.tothefor.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tothefor.blog.pojo.entity.BlogArticle;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 博客文章 Mapper */
@Mapper
public interface BlogArticleMapper extends BaseMapper<BlogArticle> {

    /**
     * 文章分页查询，列表不取正文。
     *
     * @param page       分页参数
     * @param keyword    标题或摘要关键词，可为空
     * @param status     文章状态，可为空
     * @param categoryId 分类ID，可为空
     * @param tagId      标签ID，可为空
     * @return 文章分页结果
     */
    Page<BlogArticle> selectArticlePage(Page<BlogArticle> page,
                                        @Param("keyword") String keyword,
                                        @Param("status") Integer status,
                                        @Param("categoryId") Long categoryId,
                                        @Param("tagId") Long tagId);
}
