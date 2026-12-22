package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tothefor.blog.pojo.bo.PageSaveBO;
import com.tothefor.blog.pojo.bo.PageSocialBO;
import com.tothefor.blog.pojo.entity.BlogPage;
import com.tothefor.blog.pojo.entity.BlogPageSocial;
import com.tothefor.blog.mapper.BlogPageMapper;
import com.tothefor.blog.mapper.BlogPageSocialMapper;
import com.tothefor.blog.service.BlogPageService;
import com.tothefor.blog.pojo.vo.PageSocialVO;
import com.tothefor.blog.pojo.vo.PageVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 独立页面服务实现 */
@Service
@RequiredArgsConstructor
public class BlogPageServiceImpl implements BlogPageService {

    private final BlogPageMapper pageMapper;

    private final BlogPageSocialMapper socialMapper;

    @Override
    public List<PageVO> listPages() {
        return doListPages(null);
    }

    @Override
    public List<PageVO> listPublishedPages() {
        // 公开端强制只返回发布状态的页面。
        return doListPages(1);
    }

    /**
     * 查询页面列表的实际实现。
     *
     * @param forceStatus 强制状态，非 null 时按该状态过滤（公开端传发布状态）
     * @return 页面列表
     */
    private List<PageVO> doListPages(Integer forceStatus) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<BlogPage> query =
                Wrappers.<BlogPage>lambdaQuery();
        if (forceStatus != null) {
            query.eq(BlogPage::getStatus, forceStatus);
        }
        List<BlogPage> pages = pageMapper.selectList(query.orderByAsc(BlogPage::getId));
        if (pages.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> pageIds = pages.stream().map(BlogPage::getId).toList();
        Map<Long, List<BlogPageSocial>> socialMap = socialMapper.selectList(
                        Wrappers.<BlogPageSocial>lambdaQuery()
                                .in(BlogPageSocial::getPageId, pageIds)
                                .select(BlogPageSocial::getPageId, BlogPageSocial::getPlatform,
                                        BlogPageSocial::getUrl, BlogPageSocial::getIcon,
                                        BlogPageSocial::getSort)
                                .orderByAsc(BlogPageSocial::getSort))
                .stream()
                .collect(Collectors.groupingBy(BlogPageSocial::getPageId));
        return pages.stream().map(page -> toVO(page, socialMap.getOrDefault(page.getId(),
                Collections.emptyList()))).toList();
    }

    @Override
    public PageVO getByKey(String pageKey) {
        BlogPage page = getPageByKey(pageKey);
        return toPublishedVO(page);
    }

    @Override
    public PageVO getPublishedByKey(String pageKey) {
        BlogPage page = getPageByKey(pageKey);
        // 公开端非发布状态一律视为不存在。
        if (page.getStatus() == null || page.getStatus() != 1) {
            throw new BizRuntimeException(BizErrors.E23120008);
        }
        return toPublishedVO(page);
    }

    /**
     * 组装页面出参（含社交链接）。
     *
     * @param page 页面实体
     * @return 页面出参
     */
    private PageVO toPublishedVO(BlogPage page) {
        List<BlogPageSocial> socials = socialMapper.selectList(Wrappers.<BlogPageSocial>lambdaQuery()
                .eq(BlogPageSocial::getPageId, page.getId())
                .select(BlogPageSocial::getPlatform, BlogPageSocial::getUrl,
                        BlogPageSocial::getIcon, BlogPageSocial::getSort)
                .orderByAsc(BlogPageSocial::getSort));
        return toVO(page, socials);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(PageSaveBO bo) {
        checkPageKey(bo.getPageKey(), null);
        BlogPage page = new BlogPage();
        fillPage(page, bo, true);
        pageMapper.insert(page);
        replaceSocials(page.getId(), bo.getSocials());
        return page.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, PageSaveBO bo) {
        BlogPage page = getPage(id);
        checkPageKey(bo.getPageKey(), id);
        fillPage(page, bo, false);
        pageMapper.updateById(page);
        replaceSocials(id, bo.getSocials());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getPage(id);
        socialMapper.delete(Wrappers.<BlogPageSocial>lambdaQuery().eq(BlogPageSocial::getPageId, id));
        pageMapper.deleteById(id);
    }

    /**
     * 填充页面实体。
     *
     * @param page 页面实体
     * @param bo   页面入参
     */
    private void fillPage(BlogPage page, PageSaveBO bo, boolean create) {
        page.setPageKey(bo.getPageKey().trim());
        page.setTitle(bo.getTitle());
        page.setAvatar(bo.getAvatar());
        page.setIntro(bo.getIntro());
        page.setContent(bo.getContent());
        if (bo.getStatus() != null) {
            page.setStatus(bo.getStatus());
        } else if (create) {
            page.setStatus(1);
        }
    }

    /**
     * 校验页面标识非空且唯一。
     *
     * @param pageKey   页面标识
     * @param excludeId 编辑时排除的页面ID，新增传 null
     */
    private void checkPageKey(String pageKey, Long excludeId) {
        if (!StringUtils.hasText(pageKey)) {
            throw new BizRuntimeException(BizErrors.E23120012);
        }
        Long count = pageMapper.selectCount(Wrappers.<BlogPage>lambdaQuery()
                .eq(BlogPage::getPageKey, pageKey.trim())
                .ne(excludeId != null, BlogPage::getId, excludeId));
        if (count != null && count > 0) {
            throw new BizRuntimeException(BizErrors.E23120019);
        }
    }

    /**
     * 替换页面社交链接。
     *
     * @param pageId  页面ID
     * @param socials 社交链接列表
     */
    private void replaceSocials(Long pageId, List<PageSocialBO> socials) {
        socialMapper.delete(Wrappers.<BlogPageSocial>lambdaQuery()
                .eq(BlogPageSocial::getPageId, pageId));
        if (CollectionUtils.isEmpty(socials)) {
            return;
        }
        List<BlogPageSocial> entities = socials.stream().map(social -> {
            BlogPageSocial entity = new BlogPageSocial();
            entity.setPageId(pageId);
            entity.setPlatform(social.getPlatform());
            entity.setUrl(social.getUrl());
            entity.setIcon(social.getIcon());
            entity.setSort(social.getSort() == null ? 0 : social.getSort());
            return entity;
        }).toList();
        socialMapper.insertBatch(entities);
    }

    /**
     * 按ID查询页面，不存在时抛出业务异常。
     *
     * @param id 页面ID
     * @return 页面实体
     */
    private BlogPage getPage(Long id) {
        BlogPage page = id == null ? null : pageMapper.selectById(id);
        if (page == null) {
            throw new BizRuntimeException(BizErrors.E23120008);
        }
        return page;
    }

    /**
     * 按页面标识查询页面，不存在时抛出业务异常。
     *
     * @param pageKey 页面标识
     * @return 页面实体
     */
    private BlogPage getPageByKey(String pageKey) {
        BlogPage page = StringUtils.hasText(pageKey)
                ? pageMapper.selectOne(Wrappers.<BlogPage>lambdaQuery()
                .eq(BlogPage::getPageKey, pageKey.trim())) : null;
        if (page == null) {
            throw new BizRuntimeException(BizErrors.E23120008);
        }
        return page;
    }

    /**
     * 页面实体转出参。
     *
     * @param page    页面实体
     * @param socials 社交链接实体列表
     * @return 页面出参
     */
    private PageVO toVO(BlogPage page, List<BlogPageSocial> socials) {
        PageVO vo = new PageVO();
        BeanUtils.copyProperties(page, vo);
        List<PageSocialVO> socialVos = new ArrayList<>();
        for (BlogPageSocial social : socials) {
            PageSocialVO socialVo = new PageSocialVO();
            BeanUtils.copyProperties(social, socialVo);
            socialVos.add(socialVo);
        }
        vo.setSocials(socialVos);
        return vo;
    }
}
