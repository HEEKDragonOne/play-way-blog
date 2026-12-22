package com.tothefor.blog.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.tothefor.blog.pojo.bo.CommentQueryBO;
import com.tothefor.blog.pojo.bo.CommentSubmitBO;
import com.tothefor.blog.pojo.entity.BlogComment;
import com.tothefor.blog.pojo.vo.CommentVO;
import com.tothefor.core.entity.PageResult;

import java.util.List;

/** 博客评论服务 */
public interface BlogCommentService extends IService<BlogComment> {

    /**
     * 分页查询评论。
     *
     * @param query 查询条件
     * @return 评论分页结果
     */
    PageResult<CommentVO> pageComments(CommentQueryBO query);

    /**
     * 提交评论（前台公开接口）：文章必须为已发布，评论初始为待审核状态。
     *
     * @param bo         评论入参
     * @param ip         评论者IP
     * @param userAgent  评论者 User-Agent
     * @return 新评论ID
     */
    Long submitComment(CommentSubmitBO bo, String ip, String userAgent);


    /**
     * 查询指定文章的已通过评论（前台公开接口），按创建时间升序。
     *
     * @param ltUuid 文章业务ID
     * @return 已通过评论列表
     */
    List<CommentVO> listApprovedByArticle(String ltUuid);

    /**
     * 审核评论。
     *
     * @param id     评论ID
     * @param status 状态：0-待审核，1-已通过，2-已拒绝
     */
    void updateStatus(Long id, Integer status);

    /**
     * 删除评论。
     *
     * @param id 评论ID
     */
    void deleteComment(Long id);
}
