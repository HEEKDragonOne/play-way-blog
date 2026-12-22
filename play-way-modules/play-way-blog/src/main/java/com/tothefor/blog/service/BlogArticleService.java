package com.tothefor.blog.service;

import com.tothefor.blog.pojo.bo.ArticleBO;
import com.tothefor.blog.pojo.bo.ArticleQueryBO;
import com.tothefor.blog.pojo.vo.ArticleVO;
import com.tothefor.core.entity.PageResult;

import java.util.List;

/** 博客文章服务 */
public interface BlogArticleService {

    /**
     * 分页查询文章（管理端）：可按状态等任意条件查询，供后台管理使用。
     *
     * @param query 查询条件
     * @return 文章分页结果
     */
    PageResult<ArticleVO> pageArticles(ArticleQueryBO query);

    /**
     * 分页查询已发布文章（公开端）：强制状态为已发布，忽略调用方传入的状态条件。
     *
     * @param query 查询条件（状态字段会被强制覆盖为已发布）
     * @return 文章分页结果
     */
    PageResult<ArticleVO> pagePublishedArticles(ArticleQueryBO query);

    /**
     * 搜索已发布文章（公开端）：按标题/摘要/正文模糊匹配，强制已发布状态，最多返回指定条数。
     *
     * @param keyword 搜索关键词（空白时返回空列表）
     * @param limit   最多返回条数（内部限制在 1~50）
     * @return 命中的已发布文章列表
     */
    List<ArticleVO> searchPublishedArticles(String keyword, int limit);

    /**
     * 按对外业务ID查询文章详情（管理端）：不校验发布状态，供后台编辑使用。
     *
     * @param ltUuid 文章业务ID
     * @return 文章详情
     */
    ArticleVO getByLtUuid(String ltUuid);

    /**
     * 按对外业务ID查询已发布文章详情（公开端）：非已发布状态视为不存在。
     *
     * @param ltUuid 文章业务ID
     * @return 文章详情
     */
    ArticleVO getPublishedByLtUuid(String ltUuid);

    /**
     * 按业务ID查询已发布文章的自增ID，只取必要字段，供其它服务做关联校验。
     *
     * @param ltUuid 文章业务ID
     * @return 文章自增ID；文章不存在或未发布时抛业务异常
     */
    Long getPublishedIdByLtUuid(String ltUuid);

    /**
     * 记录一次已发布文章的阅读并将真实阅读量累加到 Redis（公开端）。
     *
     * @param ltUuid 文章业务ID
     * @return 累加后的展示阅读量
     */
    long recordView(String ltUuid);

    /**
     * 新增文章。
     *
     * @param bo 文章入参
     * @return 新文章业务ID
     */
    String create(ArticleBO bo);

    /**
     * 编辑文章。
     *
     * @param ltUuid 文章业务ID
     * @param bo     文章入参
     */
    void update(String ltUuid, ArticleBO bo);

    /**
     * 删除文章及其分类、标签关联。
     *
     * @param ltUuid 文章业务ID
     */
    void delete(String ltUuid);

    /**
     * 修改文章状态。
     *
     * @param ltUuid 文章业务ID
     * @param status 状态：0-草稿，1-未发布，2-已发布，3-已下架
     */
    void updateStatus(String ltUuid, Integer status);
}
