package com.tothefor.blog.service;

import com.tothefor.blog.pojo.bo.CategorySaveBO;
import com.tothefor.blog.pojo.vo.CategoryVO;

import java.util.List;

/** 博客分类服务 */
public interface BlogCategoryService {

    /**
     * 查询分类树，并统计各分类下的文章数。
     *
     * @return 分类树
     */
    List<CategoryVO> tree();

    /**
     * 新增分类。
     *
     * @param bo 分类入参
     * @return 新分类ID
     */
    Long create(CategorySaveBO bo);

    /**
     * 编辑分类。
     *
     * @param id 分类ID
     * @param bo 分类入参
     */
    void update(Long id, CategorySaveBO bo);

    /**
     * 删除分类。
     *
     * @param id 分类ID
     */
    void delete(Long id);
}
