package com.tothefor.blog.controller.blog;

import com.tothefor.blog.pojo.bo.CommentSubmitBO;
import com.tothefor.blog.service.BlogCommentService;
import com.tothefor.blog.pojo.vo.CommentVO;
import com.tothefor.core.annotation.RateLimiter;
import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.core.enums.LimitType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 博客前台评论公开接口 */
@RestController
@RequestMapping("/api/blog/comments")
@RequiredArgsConstructor
@Validated
public class BlogCommentPortalController {

    private final BlogCommentService commentService;

    /**
     * 提交评论（游客可评论，提交后待审核）。
     *
     * @param bo      评论入参
     * @param request 请求对象，用于记录 IP 与 User-Agent
     * @return 新评论ID
     */
    @PostMapping
    @RateLimiter(key = "'submit'", time = 60, count = 5, limitType = LimitType.IP,
            message = "评论太频繁，请稍后再试")
    @RepeatSubmit(interval = 5000, message = "请勿重复提交评论")
    public Long submit(@Valid @RequestBody CommentSubmitBO bo, HttpServletRequest request) {
        return commentService.submitComment(bo, resolveIp(request), request.getHeader("User-Agent"));
    }

    /**
     * 查询指定文章的已通过评论，按创建时间升序。
     *
     * @param ltUuid 文章业务ID
     * @return 已通过评论列表
     */
    @GetMapping("/{ltUuid}")
    public List<CommentVO> listByArticle(@PathVariable String ltUuid) {
        return commentService.listApprovedByArticle(ltUuid);
    }

    /** 解析客户端真实IP，兼容反向代理 */
    private String resolveIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
