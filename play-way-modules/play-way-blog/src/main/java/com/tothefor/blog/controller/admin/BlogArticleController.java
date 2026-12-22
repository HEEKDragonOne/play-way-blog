package com.tothefor.blog.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.blog.pojo.bo.ArticleBO;
import com.tothefor.blog.pojo.bo.ArticleQueryBO;
import com.tothefor.blog.service.BlogArticleService;
import com.tothefor.blog.pojo.vo.ArticleVO;
import com.tothefor.core.entity.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 博客文章后台管理接口 */
@RestController
@RequestMapping("/api/admin/articles")
@RequiredArgsConstructor
public class BlogArticleController {

    private final BlogArticleService articleService;

    /**
     * 分页查询文章。
     *
     * @param query 查询条件
     * @return 文章分页结果
     */
    @GetMapping("/page")
    public PageResult<ArticleVO> page(ArticleQueryBO query) {
        return articleService.pageArticles(query);
    }

    /**
     * 查询文章详情。
     *
     * @param ltUuid 文章业务ID
     * @return 文章详情
     */
    @GetMapping("/{ltUuid}")
    public ArticleVO detail(@PathVariable String ltUuid) {
        return articleService.getByLtUuid(ltUuid);
    }

    /**
     * 新增文章。
     *
     * @param bo 文章入参
     * @return 新文章业务ID
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping
    public String create(@RequestBody ArticleBO bo) {
        return articleService.create(bo);
    }

    /**
     * 编辑文章。
     *
     * @param ltUuid 文章业务ID
     * @param bo     文章入参
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{ltUuid}")
    public void update(@PathVariable String ltUuid, @RequestBody ArticleBO bo) {
        articleService.update(ltUuid, bo);
    }

    /**
     * 删除文章。
     *
     * @param ltUuid 文章业务ID
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{ltUuid}")
    public void delete(@PathVariable String ltUuid) {
        articleService.delete(ltUuid);
    }

    /**
     * 修改文章状态。
     *
     * @param ltUuid 文章业务ID
     * @param status 状态：0-草稿，1-未发布，2-已发布，3-已下架
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{ltUuid}/status/{status}")
    public void updateStatus(@PathVariable String ltUuid, @PathVariable Integer status) {
        articleService.updateStatus(ltUuid, status);
    }
}
