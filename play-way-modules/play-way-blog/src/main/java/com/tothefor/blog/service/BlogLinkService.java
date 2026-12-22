package com.tothefor.blog.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.tothefor.blog.pojo.bo.LinkSaveBO;
import com.tothefor.blog.pojo.entity.BlogLink;
import com.tothefor.blog.pojo.vo.LinkVO;

import java.util.List;

/** 友情链接服务 */
public interface BlogLinkService extends IService<BlogLink> {

    /**
     * 查询全部友情链接（管理端）。
     *
     * @return 友情链接出参列表
     */
    List<LinkVO> listLinks();

    /**
     * 查询已显示的友情链接（公开端）：强制状态为显示。
     *
     * @return 友情链接出参列表
     */
    List<LinkVO> listPublishedLinks();

    /**
     * 新增友情链接。
     *
     * @param bo 友情链接入参
     * @return 新友情链接ID
     */
    Long createLink(LinkSaveBO bo);

    /**
     * 编辑友情链接。
     *
     * @param id 友情链接ID
     * @param bo 友情链接入参
     */
    void updateLink(Long id, LinkSaveBO bo);

    /**
     * 删除友情链接。
     *
     * @param id 友情链接ID
     */
    void deleteLink(Long id);
}
