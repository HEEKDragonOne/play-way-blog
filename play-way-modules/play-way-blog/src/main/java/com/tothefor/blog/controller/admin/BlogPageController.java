package com.tothefor.blog.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.blog.pojo.bo.PageSaveBO;
import com.tothefor.blog.service.BlogPageService;
import com.tothefor.blog.pojo.vo.PageVO;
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

/** 独立页面后台管理接口 */
@RestController
@RequestMapping("/api/admin/pages")
@RequiredArgsConstructor
public class BlogPageController {

    private final BlogPageService pageService;

    /**
     * 查询全部页面。
     *
     * @return 页面列表
     */
    @GetMapping("/list")
    public List<PageVO> list() {
        return pageService.listPages();
    }

    /**
     * 按页面标识查询详情。
     *
     * @param pageKey 页面标识
     * @return 页面详情
     */
    @GetMapping("/{pageKey}")
    public PageVO detail(@PathVariable String pageKey) {
        return pageService.getByKey(pageKey);
    }

    /**
     * 新增页面。
     *
     * @param bo 页面入参
     * @return 新页面ID
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping
    public Long create(@RequestBody PageSaveBO bo) {
        return pageService.create(bo);
    }

    /**
     * 编辑页面。
     *
     * @param id 页面ID
     * @param bo 页面入参
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody PageSaveBO bo) {
        pageService.update(id, bo);
    }

    /**
     * 删除页面。
     *
     * @param id 页面ID
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        pageService.delete(id);
    }
}
