package com.tothefor.blog.service;

import com.tothefor.blog.pojo.bo.PageSaveBO;
import com.tothefor.blog.pojo.vo.PageVO;

import java.util.List;

/** 独立页面服务 */
public interface BlogPageService {

    /**
     * 查询全部页面（管理端）。
     *
     * @return 页面列表
     */
    List<PageVO> listPages();

    /**
     * 查询已发布页面（公开端）：强制状态为发布。
     *
     * @return 页面列表
     */
    List<PageVO> listPublishedPages();

    /**
     * 按页面标识查询详情（管理端）：不校验状态。
     *
     * @param pageKey 页面标识
     * @return 页面详情
     */
    PageVO getByKey(String pageKey);

    /**
     * 按页面标识查询已发布页面详情（公开端）：非发布状态视为不存在。
     *
     * @param pageKey 页面标识
     * @return 页面详情
     */
    PageVO getPublishedByKey(String pageKey);

    /**
     * 新增页面。
     *
     * @param bo 页面入参
     * @return 新页面ID
     */
    Long create(PageSaveBO bo);

    /**
     * 编辑页面。
     *
     * @param id 页面ID
     * @param bo 页面入参
     */
    void update(Long id, PageSaveBO bo);

    /**
     * 删除页面及其社交链接。
     *
     * @param id 页面ID
     */
    void delete(Long id);
}
