package com.tothefor.blog.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.blog.pojo.bo.CommentQueryBO;
import com.tothefor.blog.service.BlogCommentService;
import com.tothefor.blog.pojo.vo.CommentVO;
import com.tothefor.core.entity.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 博客评论后台管理接口 */
@RestController
@RequestMapping("/api/admin/comments")
@RequiredArgsConstructor
public class BlogCommentController {

    private final BlogCommentService commentService;

    /**
     * 分页查询评论。
     *
     * @param query 查询条件
     * @return 评论分页结果
     */
    @GetMapping("/page")
    public PageResult<CommentVO> page(CommentQueryBO query) {
        return commentService.pageComments(query);
    }

    /**
     * 审核评论。
     *
     * @param id     评论ID
     * @param status 状态：0-待审核，1-已通过，2-已拒绝
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{id}/status/{status}")
    public void updateStatus(@PathVariable Long id, @PathVariable Integer status) {
        commentService.updateStatus(id, status);
    }

    /**
     * 删除评论。
     *
     * @param id 评论ID
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        commentService.deleteComment(id);
    }
}
