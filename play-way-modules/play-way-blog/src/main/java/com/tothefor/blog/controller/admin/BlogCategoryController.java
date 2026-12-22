package com.tothefor.blog.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.blog.pojo.bo.CategorySaveBO;
import com.tothefor.blog.service.BlogCategoryService;
import com.tothefor.blog.pojo.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 博客分类后台管理接口 */
@RestController
@RequestMapping("/api/admin/categories")
@RequiredArgsConstructor
public class BlogCategoryController {

    private final BlogCategoryService categoryService;

    /**
     * 查询分类树。
     *
     * @return 分类树
     */
    @GetMapping("/tree")
    public List<CategoryVO> tree() {
        return categoryService.tree();
    }

    /**
     * 新增分类。
     *
     * @param bo 分类入参
     * @return 新分类ID
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping
    public Long create(@RequestBody CategorySaveBO bo) {
        return categoryService.create(bo);
    }

    /**
     * 编辑分类。
     *
     * @param id 分类ID
     * @param bo 分类入参
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody CategorySaveBO bo) {
        categoryService.update(id, bo);
    }

    /**
     * 删除分类。
     *
     * @param id 分类ID
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        categoryService.delete(id);
    }
}
