package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tothefor.blog.pojo.bo.LinkSaveBO;
import com.tothefor.blog.pojo.entity.BlogLink;
import com.tothefor.blog.mapper.BlogLinkMapper;
import com.tothefor.blog.service.BlogLinkService;
import com.tothefor.blog.pojo.vo.LinkVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/** 友情链接服务实现 */
@Service
public class BlogLinkServiceImpl extends ServiceImpl<BlogLinkMapper, BlogLink> implements BlogLinkService {

    @Override
    public List<LinkVO> listLinks() {
        return list(Wrappers.<BlogLink>lambdaQuery()
                .select(BlogLink::getId, BlogLink::getTitle, BlogLink::getLink,
                        BlogLink::getAvatar, BlogLink::getIntro, BlogLink::getSort,
                        BlogLink::getStatus, BlogLink::getCreateTime, BlogLink::getUpdateTime)
                .orderByAsc(BlogLink::getSort)
                .orderByAsc(BlogLink::getId))
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    public List<LinkVO> listPublishedLinks() {
        // 公开端强制只返回显示状态的友链。
        return list(Wrappers.<BlogLink>lambdaQuery()
                .eq(BlogLink::getStatus, 1)
                .select(BlogLink::getId, BlogLink::getTitle, BlogLink::getLink,
                        BlogLink::getAvatar, BlogLink::getIntro, BlogLink::getSort,
                        BlogLink::getStatus, BlogLink::getCreateTime, BlogLink::getUpdateTime)
                .orderByAsc(BlogLink::getSort)
                .orderByAsc(BlogLink::getId))
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    public Long createLink(LinkSaveBO bo) {
        check(bo);
        BlogLink link = new BlogLink();
        fill(link, bo);
        link.setSort(bo.getSort() == null ? 0 : bo.getSort());
        link.setStatus(bo.getStatus() == null ? 1 : bo.getStatus());
        save(link);
        return link.getId();
    }

    @Override
    public void updateLink(Long id, LinkSaveBO bo) {
        check(bo);
        getLink(id);
        update(Wrappers.<BlogLink>lambdaUpdate()
                .eq(BlogLink::getId, id)
                .set(BlogLink::getTitle, bo.getTitle().trim())
                .set(BlogLink::getLink, bo.getLink().trim())
                .set(BlogLink::getAvatar, bo.getAvatar())
                .set(BlogLink::getIntro, bo.getIntro())
                .set(BlogLink::getSort, bo.getSort() == null ? 0 : bo.getSort())
                .set(BlogLink::getStatus, bo.getStatus() == null ? 1 : bo.getStatus()));
    }

    @Override
    public void deleteLink(Long id) {
        getLink(id);
        removeById(id);
    }

    /**
     * 填充友情链接实体。
     *
     * @param link 友情链接实体
     * @param bo   友情链接入参
     */
    private void fill(BlogLink link, LinkSaveBO bo) {
        link.setTitle(bo.getTitle().trim());
        link.setLink(bo.getLink().trim());
        link.setAvatar(bo.getAvatar());
        link.setIntro(bo.getIntro());
    }

    /**
     * 校验友情链接必填字段。
     *
     * @param bo 友情链接入参
     */
    private void check(LinkSaveBO bo) {
        if (!StringUtils.hasText(bo.getTitle())) {
            throw new BizRuntimeException(BizErrors.E23120017);
        }
        if (!StringUtils.hasText(bo.getLink())) {
            throw new BizRuntimeException(BizErrors.E23120018);
        }
    }

    /**
     * 按ID查询友情链接，不存在时抛出业务异常。
     *
     * @param id 友情链接ID
     * @return 友情链接实体
     */
    private BlogLink getLink(Long id) {
        BlogLink link = id == null ? null : getById(id);
        if (link == null) {
            throw new BizRuntimeException(BizErrors.E23120007);
        }
        return link;
    }

    /**
     * 友情链接实体转出参。
     *
     * @param link 友情链接实体
     * @return 友情链接出参
     */
    private LinkVO toVO(BlogLink link) {
        LinkVO vo = new LinkVO();
        BeanUtils.copyProperties(link, vo);
        return vo;
    }
}
