package com.tothefor.blog.controller.blog;

import com.tothefor.blog.pojo.bo.ArticleQueryBO;
import com.tothefor.blog.service.BlogArticleService;
import com.tothefor.blog.service.BlogCategoryService;
import com.tothefor.blog.service.BlogPageService;
import com.tothefor.blog.service.BlogTagService;
import com.tothefor.blog.service.BlogLinkService;
import com.tothefor.blog.service.BlogSettingService;
import com.tothefor.blog.service.BlogStatsService;
import com.tothefor.blog.service.PetConfigService;
import com.tothefor.blog.service.PortalUserService;
import com.tothefor.blog.service.SiteVisitService;
import com.tothefor.blog.pojo.vo.ArticleVO;
import com.tothefor.blog.pojo.vo.BlogStatsVO;
import com.tothefor.blog.pojo.vo.CategoryVO;
import com.tothefor.blog.pojo.vo.LinkVO;
import com.tothefor.blog.pojo.vo.PageVO;
import com.tothefor.blog.pojo.vo.PetConfigVO;
import com.tothefor.blog.pojo.vo.PortalUserProfileVO;
import com.tothefor.blog.pojo.vo.SettingVO;
import com.tothefor.blog.pojo.vo.TagVO;
import com.tothefor.core.entity.PageResult;
import com.tothefor.core.util.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 博客前台公开只读接口 */
@RestController
@RequestMapping("/api/blog")
@RequiredArgsConstructor
public class BlogPortalController {

    private final BlogArticleService articleService;

    private final BlogCategoryService categoryService;

    private final BlogTagService tagService;

    private final BlogLinkService linkService;

    private final BlogPageService pageService;

    private final BlogSettingService settingService;

    private final PetConfigService petConfigService;

    private final BlogStatsService blogStatsService;

    private final SiteVisitService siteVisitService;

    private final PortalUserService portalUserService;

    /**
     * 分页查询已发布文章。
     *
     * @param query 查询条件（状态由服务层强制为已发布）
     * @return 文章分页结果
     */
    @GetMapping("/articles/page")
    public PageResult<ArticleVO> pageArticles(ArticleQueryBO query) {
        return articleService.pagePublishedArticles(query);
    }

    /**
     * 搜索已发布文章：关键词匹配由后端完成（标题/摘要/正文），
     * 状态强制为已发布，调用方无法指定状态。
     *
     * @param keyword 搜索关键词
     * @param limit   最多返回条数，默认 10
     * @return 命中的文章列表
     */
    @GetMapping("/search")
    public List<ArticleVO> search(@RequestParam String keyword,
                                  @RequestParam(defaultValue = "10") int limit) {
        return articleService.searchPublishedArticles(keyword, limit);
    }

    /**
     * 查询已发布文章详情。
     *
     * @param ltUuid 文章业务ID
     * @return 文章详情
     */
    @GetMapping("/articles/{ltUuid}")
    public ArticleVO articleDetail(@PathVariable String ltUuid) {
        return articleService.getPublishedByLtUuid(ltUuid);
    }

    /**
     * 记录一次已发布文章的阅读：真实阅读量累加到 Redis。
     *
     * @param ltUuid 文章业务ID
     * @return 累加后的展示阅读量
     */
    @PostMapping("/articles/{ltUuid}/view")
    public long recordView(@PathVariable String ltUuid) {
        return articleService.recordView(ltUuid);
    }

    /**
     * 查询分类树。
     *
     * @return 分类树
     */
    @GetMapping("/categories/tree")
    public List<CategoryVO> categoryTree() {
        return categoryService.tree();
    }

    /**
     * 查询标签列表（含实时文章数）。
     *
     * @return 标签列表
     */
    @GetMapping("/tags/list")
    public List<TagVO> tags() {
        return tagService.listWithCount();
    }

    /**
     * 查询已显示的友情链接。
     *
     * @return 友情链接列表
     */
    @GetMapping("/links/list")
    public List<LinkVO> links() {
        return linkService.listPublishedLinks();
    }

    /**
     * 查询已发布页面列表。
     *
     * @return 页面列表
     */
    @GetMapping("/pages/list")
    public List<PageVO> pages() {
        return pageService.listPublishedPages();
    }

    /**
     * 查询已发布页面详情。
     *
     * @param pageKey 页面标识
     * @return 页面详情
     */
    @GetMapping("/pages/{pageKey}")
    public PageVO pageDetail(@PathVariable String pageKey) {
        return pageService.getPublishedByKey(pageKey);
    }

    /**
     * 查询站点统计（文章数/标签数/分类数/阅读量/运行天数/最后更新/访问人数/访问量）。
     *
     * @return 站点统计
     */
    @GetMapping("/stats")
    public BlogStatsVO stats() {
        return blogStatsService.getStats();
    }

    /** 记录一次站点访问，由前台页面切换时调用 */
    @PostMapping("/stats/visit")
    public void recordVisit(HttpServletRequest request) {
        siteVisitService.record(IpUtils.getClientIp(request));
    }

    /**
     * 查询站点配置。
     *
     * @return 配置项列表
     */
    @GetMapping("/settings/list")
    public List<SettingVO> settings() {
        return settingService.listSettings();
    }

    /**
     * 查询看门狗前台展示配置。
     *
     * @return 配置出参
     */
    @GetMapping("/pet-config")
    public PetConfigVO petConfig() {
        return petConfigService.getPublicConfig();
    }

    /** 查询用户公开资料（头像、昵称），用户不存在返回 null */
    @GetMapping("/users/{userId}/profile")
    public PortalUserProfileVO userProfile(@PathVariable String userId) {
        return portalUserService.getUserProfile(userId);
    }
}
