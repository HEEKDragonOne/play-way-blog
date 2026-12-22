package com.tothefor.blog.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.blog.pojo.bo.LinkSaveBO;
import com.tothefor.blog.service.BlogLinkService;
import com.tothefor.blog.pojo.vo.LinkVO;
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

/** 友情链接后台管理接口 */
@RestController
@RequestMapping("/api/admin/links")
@RequiredArgsConstructor
public class BlogLinkController {

    private final BlogLinkService linkService;

    /**
     * 查询全部友情链接。
     *
     * @return 友情链接出参列表
     */
    @GetMapping("/list")
    public List<LinkVO> list() {
        return linkService.listLinks();
    }

    /**
     * 新增友情链接。
     *
     * @param bo 友情链接入参
     * @return 新友情链接ID
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping
    public Long create(@RequestBody LinkSaveBO bo) {
        return linkService.createLink(bo);
    }

    /**
     * 编辑友情链接。
     *
     * @param id 友情链接ID
     * @param bo 友情链接入参
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody LinkSaveBO bo) {
        linkService.updateLink(id, bo);
    }

    /**
     * 删除友情链接。
     *
     * @param id 友情链接ID
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        linkService.deleteLink(id);
    }
}
