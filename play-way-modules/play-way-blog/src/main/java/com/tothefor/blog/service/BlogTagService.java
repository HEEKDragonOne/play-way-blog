package com.tothefor.blog.service;

import com.tothefor.blog.pojo.bo.TagSaveBO;
import com.tothefor.blog.pojo.vo.TagVO;

import java.util.List;

/** 博客标签服务 */
public interface BlogTagService {

    /**
     * 查询标签列表，并实时统计文章数。
     *
     * @return 标签出参列表
     */
    List<TagVO> listWithCount();

    /**
     * 新增标签。
     *
     * @param bo 标签入参
     * @return 新标签ID
     */
    Long create(TagSaveBO bo);

    /**
     * 编辑标签。
     *
     * @param id 标签ID
     * @param bo 标签入参
     */
    void update(Long id, TagSaveBO bo);

    /**
     * 删除标签。
     *
     * @param id 标签ID
     */
    void delete(Long id);
}
