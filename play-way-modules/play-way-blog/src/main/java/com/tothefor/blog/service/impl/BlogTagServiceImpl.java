package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tothefor.blog.pojo.bo.TagSaveBO;
import com.tothefor.blog.pojo.entity.BlogArticleTag;
import com.tothefor.blog.pojo.entity.BlogTag;
import com.tothefor.blog.mapper.BlogArticleTagMapper;
import com.tothefor.blog.mapper.BlogTagMapper;
import com.tothefor.blog.service.BlogTagService;
import com.tothefor.blog.pojo.vo.TagVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import lombok.RequiredArgsConstructor;
import com.tothefor.core.util.MapstructUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 博客标签服务实现 */
@Service
@RequiredArgsConstructor
public class BlogTagServiceImpl implements BlogTagService {

    private final BlogTagMapper tagMapper;

    private final BlogArticleTagMapper articleTagMapper;

    @Override
    public List<TagVO> listWithCount() {
        List<BlogTag> tags = tagMapper.selectList(Wrappers.<BlogTag>lambdaQuery()
                .select(BlogTag::getId, BlogTag::getName, BlogTag::getArticleCount));
        Map<Long, Long> counts = articleTagMapper.countGroupByTag()
                .stream()
                .collect(Collectors.toMap(
                        row -> ((Number) row.get("tagId")).longValue(),
                        row -> ((Number) row.get("articleCount")).longValue()));
        return tags.stream()
                .map(tag -> toVO(tag, counts.getOrDefault(tag.getId(), 0L).intValue()))
                .sorted(Comparator.comparing(TagVO::getArticleCount, Comparator.reverseOrder())
                        .thenComparing(TagVO::getId))
                .toList();
    }

    @Override
    public Long create(TagSaveBO bo) {
        checkName(bo.getName(), null);
        BlogTag entity = MapstructUtils.convert(bo, BlogTag.class);
        entity.setName(bo.getName().trim());
        entity.setArticleCount(0);
        tagMapper.insert(entity);
        return entity.getId();
    }

    @Override
    public void update(Long id, TagSaveBO bo) {
        BlogTag entity = getTag(id);
        checkName(bo.getName(), id);
        entity.setName(bo.getName().trim());
        tagMapper.updateById(entity);
    }

    @Override
    public void delete(Long id) {
        getTag(id);
        Long count = articleTagMapper.selectCount(Wrappers.<BlogArticleTag>lambdaQuery()
                .eq(BlogArticleTag::getTagId, id));
        if (count != null && count > 0) {
            throw new BizRuntimeException(BizErrors.E23120006);
        }
        tagMapper.deleteById(id);
    }

    /**
     * 标签实体转出参。
     *
     * @param tag          标签实体
     * @param articleCount 关联文章数
     * @return 标签出参
     */
    private TagVO toVO(BlogTag tag, int articleCount) {
        TagVO vo = MapstructUtils.convert(tag, TagVO.class);
        vo.setArticleCount(articleCount);
        return vo;
    }

    /**
     * 校验标签名称非空且唯一。
     *
     * @param name      标签名称
     * @param excludeId 编辑时排除的标签ID，新增传 null
     */
    private void checkName(String name, Long excludeId) {
        if (!StringUtils.hasText(name)) {
            throw new BizRuntimeException(BizErrors.E23120015);
        }
        Long count = tagMapper.selectCount(Wrappers.<BlogTag>lambdaQuery()
                .eq(BlogTag::getName, name.trim())
                .ne(excludeId != null, BlogTag::getId, excludeId));
        if (count != null && count > 0) {
            throw new BizRuntimeException(BizErrors.E23120016);
        }
    }

    /**
     * 按ID查询标签，不存在时抛出业务异常。
     *
     * @param id 标签ID
     * @return 标签实体
     */
    private BlogTag getTag(Long id) {
        BlogTag tag = id == null ? null : tagMapper.selectById(id);
        if (tag == null) {
            throw new BizRuntimeException(BizErrors.E23120005);
        }
        return tag;
    }
}
