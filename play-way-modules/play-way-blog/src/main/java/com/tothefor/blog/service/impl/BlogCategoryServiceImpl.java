package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tothefor.blog.pojo.bo.CategorySaveBO;
import com.tothefor.blog.pojo.entity.BlogArticleCategory;
import com.tothefor.blog.pojo.entity.BlogCategory;
import com.tothefor.blog.mapper.BlogArticleCategoryMapper;
import com.tothefor.blog.mapper.BlogCategoryMapper;
import com.tothefor.blog.service.BlogCategoryService;
import com.tothefor.blog.pojo.vo.CategoryVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import lombok.RequiredArgsConstructor;
import com.tothefor.core.util.MapstructUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** 博客分类服务实现 */
@Service
@RequiredArgsConstructor
public class BlogCategoryServiceImpl implements BlogCategoryService {

    /** 顶级分类的父ID */
    private static final long ROOT_PARENT_ID = 0L;

    private final BlogCategoryMapper categoryMapper;

    private final BlogArticleCategoryMapper articleCategoryMapper;

    @Override
    public List<CategoryVO> tree() {
        List<BlogCategory> categories = categoryMapper.selectList(Wrappers.<BlogCategory>lambdaQuery()
                .select(BlogCategory::getId, BlogCategory::getName, BlogCategory::getParentId,
                        BlogCategory::getDescription, BlogCategory::getSort)
                .orderByAsc(BlogCategory::getSort)
                .orderByAsc(BlogCategory::getId));
        if (categories.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Long> directCounts = articleCategoryMapper.countGroupByCategory()
                .stream()
                .collect(Collectors.toMap(
                        row -> ((Number) row.get("categoryId")).longValue(),
                        row -> ((Number) row.get("articleCount")).longValue()));
        Map<Long, CategoryVO> voMap = new LinkedHashMap<>();
        for (BlogCategory category : categories) {
            CategoryVO vo = MapstructUtils.convert(category, CategoryVO.class);
            vo.setArticleCount(directCounts.getOrDefault(category.getId(), 0L).intValue());
            voMap.put(category.getId(), vo);
        }
        List<CategoryVO> roots = new ArrayList<>();
        for (CategoryVO vo : voMap.values()) {
            Long parentId = vo.getParentId();
            CategoryVO parent = parentId == null ? null : voMap.get(parentId);
            if (parent == null || Objects.equals(parentId, ROOT_PARENT_ID)) {
                roots.add(vo);
            } else {
                parent.getChildren().add(vo);
            }
        }
        roots.forEach(this::sumArticleCount);
        return roots;
    }

    @Override
    public Long create(CategorySaveBO bo) {
        checkName(bo.getName(), null);
        Long parentId = normalizeParentId(bo.getParentId());
        checkParent(parentId, null);
        BlogCategory category = MapstructUtils.convert(bo, BlogCategory.class);
        category.setName(bo.getName().trim());
        category.setParentId(parentId);
        category.setDescription(bo.getDescription());
        category.setSort(bo.getSort() == null ? 0 : bo.getSort());
        categoryMapper.insert(category);
        return category.getId();
    }

    @Override
    public void update(Long id, CategorySaveBO bo) {
        BlogCategory category = getCategory(id);
        checkName(bo.getName(), id);
        Long parentId = normalizeParentId(bo.getParentId());
        checkParent(parentId, id);
        category.setName(bo.getName().trim());
        category.setParentId(parentId);
        category.setDescription(bo.getDescription());
        category.setSort(bo.getSort() == null ? category.getSort() : bo.getSort());
        categoryMapper.updateById(category);
    }

    @Override
    public void delete(Long id) {
        getCategory(id);
        Long childCount = categoryMapper.selectCount(Wrappers.<BlogCategory>lambdaQuery()
                .eq(BlogCategory::getParentId, id));
        if (childCount != null && childCount > 0) {
            throw new BizRuntimeException(BizErrors.E23120003);
        }
        Long articleCount = articleCategoryMapper.selectCount(Wrappers.<BlogArticleCategory>lambdaQuery()
                .eq(BlogArticleCategory::getCategoryId, id));
        if (articleCount != null && articleCount > 0) {
            throw new BizRuntimeException(BizErrors.E23120004);
        }
        categoryMapper.deleteById(id);
    }

    /**
     * 递归汇总子分类文章数。
     *
     * @param vo 分类节点
     * @return 当前节点及其子节点的文章总数
     */
    private int sumArticleCount(CategoryVO vo) {
        int total = vo.getArticleCount() == null ? 0 : vo.getArticleCount();
        for (CategoryVO child : vo.getChildren()) {
            total += sumArticleCount(child);
        }
        vo.setArticleCount(total);
        return total;
    }

    /**
     * 校验分类名称非空且全局唯一。
     *
     * @param name      分类名称
     * @param excludeId 编辑时排除的分类ID，新增传 null
     */
    private void checkName(String name, Long excludeId) {
        if (!StringUtils.hasText(name)) {
            throw new BizRuntimeException(BizErrors.E23120013);
        }
        Long count = categoryMapper.selectCount(Wrappers.<BlogCategory>lambdaQuery()
                .eq(BlogCategory::getName, name.trim())
                .ne(excludeId != null, BlogCategory::getId, excludeId));
        if (count != null && count > 0) {
            throw new BizRuntimeException(BizErrors.E23120014);
        }
    }

    /**
     * 规范化父ID，空值按顶级处理。
     *
     * @param parentId 父ID
     * @return 非空父ID
     */
    private Long normalizeParentId(Long parentId) {
        return parentId == null ? ROOT_PARENT_ID : parentId;
    }

    /**
     * 校验父分类存在且不会形成循环。
     *
     * @param parentId 父分类ID
     * @param selfId   当前分类ID，新增时为 null
     */
    private void checkParent(Long parentId, Long selfId) {
        if (parentId == null || parentId == ROOT_PARENT_ID) {
            return;
        }
        if (Objects.equals(parentId, selfId)) {
            throw new BizRuntimeException(BizErrors.E23120010);
        }
        // 一次取全部分类的父子关系，避免沿父链逐层查库
        Map<Long, Long> parentMap = categoryMapper.selectList(
                        Wrappers.<BlogCategory>lambdaQuery()
                                .select(BlogCategory::getId, BlogCategory::getParentId))
                .stream()
                .collect(Collectors.toMap(BlogCategory::getId, BlogCategory::getParentId, (a, b) -> a));
        Long cursor = parentId;
        int depth = 0;
        while (cursor != null && cursor != ROOT_PARENT_ID && depth++ < 100) {
            if (!parentMap.containsKey(cursor)) {
                throw new BizRuntimeException(BizErrors.E23120002);
            }
            if (Objects.equals(cursor, selfId)) {
                throw new BizRuntimeException(BizErrors.E23120010);
            }
            cursor = parentMap.get(cursor);
        }
    }

    /**
     * 按ID查询分类，不存在时抛出业务异常。
     *
     * @param id 分类ID
     * @return 分类实体
     */
    private BlogCategory getCategory(Long id) {
        BlogCategory category = id == null ? null : categoryMapper.selectById(id);
        if (category == null) {
            throw new BizRuntimeException(BizErrors.E23120002);
        }
        return category;
    }
}
