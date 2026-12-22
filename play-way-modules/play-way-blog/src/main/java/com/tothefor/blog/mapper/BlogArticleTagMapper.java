package com.tothefor.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.blog.pojo.entity.BlogArticleTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** 文章-标签关联 Mapper */
@Mapper
public interface BlogArticleTagMapper extends BaseMapper<BlogArticleTag> {

    /**
     * 按标签聚合文章数（SQL 侧 GROUP BY，避免全表捞出后在内存统计）。
     *
     * @return 每行含 tagId、articleCount 两个字段
     */
    List<Map<String, Object>> countGroupByTag();

    /**
     * 统计已发布文章涉及的标签数，SQL 侧去重，避免把关联行拉到内存。
     *
     * @return 去重后的标签数
     */
    long countDistinctOfPublished();

    /** 按标签集合聚合文章数，替代全表 GROUP BY */
    List<Map<String, Object>> countGroupByTagIds(@Param("tagIds") Collection<Long> tagIds);

    /** 批量写入文章-标签关联，一次 SQL 完成，create_time 由数据库默认值填充 */
    int insertBatch(@Param("list") List<BlogArticleTag> list);
}
