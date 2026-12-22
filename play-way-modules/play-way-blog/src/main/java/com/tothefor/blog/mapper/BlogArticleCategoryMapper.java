package com.tothefor.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.blog.pojo.entity.BlogArticleCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 文章-分类关联 Mapper */
@Mapper
public interface BlogArticleCategoryMapper extends BaseMapper<BlogArticleCategory> {

    /**
     * 按分类聚合文章数（SQL 侧 GROUP BY，避免全表捞出后在内存统计）。
     *
     * @return 每行含 categoryId、articleCount 两个字段
     */
    List<Map<String, Object>> countGroupByCategory();

    /**
     * 统计已发布文章涉及的分类数，SQL 侧去重，避免把关联行拉到内存。
     *
     * @return 去重后的分类数
     */
    long countDistinctOfPublished();

    /** 批量写入文章-分类关联，一次 SQL 完成，create_time 由数据库默认值填充 */
    int insertBatch(@Param("list") List<BlogArticleCategory> list);
}
