package com.tothefor.blog.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.blog.pojo.bo.TagSaveBO;
import com.tothefor.blog.service.BlogTagService;
import com.tothefor.blog.pojo.vo.TagVO;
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

/** 博客标签后台管理接口 */
@RestController
@RequestMapping("/api/admin/tags")
@RequiredArgsConstructor
public class BlogTagController {

    private final BlogTagService tagService;

    /**
     * 查询标签列表。
     *
     * @return 标签出参列表
     */
    @GetMapping("/list")
    public List<TagVO> list() {
        return tagService.listWithCount();
    }

    /**
     * 新增标签。
     *
     * @param bo 标签入参
     * @return 新标签ID
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping
    public Long create(@RequestBody TagSaveBO bo) {
        return tagService.create(bo);
    }

    /**
     * 编辑标签。
     *
     * @param id 标签ID
     * @param bo 标签入参
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody TagSaveBO bo) {
        tagService.update(id, bo);
    }

    /**
     * 删除标签。
     *
     * @param id 标签ID
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        tagService.delete(id);
    }
}
