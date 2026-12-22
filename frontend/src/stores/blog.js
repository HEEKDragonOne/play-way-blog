import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { blogApi, resolveImageUrl } from '@/api/blog'
import { hydrate } from '@/data'
import { site, banners, bannerHeights, indexPage, about, links, darkMode, categoryBar, backgroundMode, clickEffects, homeSidebar } from '@/config/site'

/** 博客前台数据 store */

/** 后端 snake_case 配置键 -> 前端驼峰 */
const SETTING_KEY_MAP = {
  site_title: 'siteTitle',
  navbar_title: 'navbarTitle',
  slogan: 'slogan',
  author: 'author',
  description: 'description',
  since: 'since',
  per_page: 'perPage',
  dark_mode_default: 'darkModeDefault',
  category_bar: 'categoryBar',
  toc: 'toc',
  search: 'search',
  parallax: 'parallax',
  banner_heights: 'bannerHeights',
  banner_images: 'bannerImages',
  background_mode: 'backgroundMode',
  click_effects: 'clickEffects',
  home_sidebar: 'homeSidebar',
  footer_content: 'footerContent',
  copyright: 'copyright',
  icp: 'icp',
  police: 'police',
}

function parseSettingValue(key, value) {
  if (key === 'banner_heights' || key === 'banner_images' || key === 'click_effects' || key === 'home_sidebar') {
    try {
      return JSON.parse(value)
    } catch {
      return null
    }
  }
  if (key === 'per_page') {
    const number = Number(value)
    return Number.isFinite(number) && value !== '' ? number : null
  }
  if (
    [
      'category_bar',
      'toc',
      'search',
      'parallax',
      'dark_mode_default',
    ].includes(key)
  ) {
    return value === 'true' || value === '1' || value === true ? true : value === 'false' || value === '0' || value === false ? false : value
  }
  return value
}

/** 社交 platform -> iconfont-social class */
const SOCIAL_ICON_MAP = {
  github: 'iconfont-social icon-github-fill',
  gitee: 'iconfont-social icon-gitee-fill',
  email: 'iconfont-social icon-mail',
  mail: 'iconfont-social icon-mail',
  rss: 'iconfont-social icon-rss-fill',
  wechat: 'iconfont-social icon-wechat-fill',
  weibo: 'iconfont-social icon-weibo-fill',
  zhihu: 'iconfont-social icon-zhihu-fill',
  bilibili: 'iconfont-social icon-bilibili-fill',
  twitter: 'iconfont-social icon-twitter-fill',
  facebook: 'iconfont-social icon-facebook-fill',
  douban: 'iconfont-social icon-douban-fill',
  gitlab: 'iconfont-social icon-gitlab-fill',
  website: 'iconfont-social icon-link',
  // 以下平台字体无字形，使用 public/img/social 下的 SVG（mask + currentColor 着色）
  douyin: 'iconfont-social icon-svg icon-douyin',
  xiaohongshu: 'iconfont-social icon-svg icon-xiaohongshu',
  qq: 'iconfont-social icon-svg icon-qq',
  juejin: 'iconfont-social icon-svg icon-juejin',
  csdn: 'iconfont-social icon-svg icon-csdn',
  neteasecloudmusic: 'iconfont-social icon-svg icon-neteasecloudmusic',
  telegram: 'iconfont-social icon-svg icon-telegram',
  youtube: 'iconfont-social icon-svg icon-youtube',
  linkedin: 'iconfont-social icon-svg icon-linkedin',
  instagram: 'iconfont-social icon-svg icon-instagram',
}

/** 社交平台标识 -> 中文提示（用于前台图标 title） */
const SOCIAL_LABEL_MAP = {
  github: 'GitHub',
  gitee: 'Gitee',
  gitlab: 'GitLab',
  email: '邮箱',
  mail: '邮箱',
  rss: 'RSS',
  wechat: '微信',
  weibo: '微博',
  qq: 'QQ',
  douyin: '抖音',
  bilibili: '哔哩哔哩',
  xiaohongshu: '小红书',
  zhihu: '知乎',
  juejin: '掘金',
  csdn: 'CSDN',
  neteasecloudmusic: '网易云音乐',
  douban: '豆瓣',
  twitter: 'Twitter / X',
  facebook: 'Facebook',
  telegram: 'Telegram',
  youtube: 'YouTube',
  linkedin: 'LinkedIn',
  instagram: 'Instagram',
  website: '网站',
}

function socialIconClass(platform) {
  return SOCIAL_ICON_MAP[String(platform || '').toLowerCase()] || 'iconfont-social icon-link'
}

function socialLabel(platform) {
  const key = String(platform || '').toLowerCase()
  return SOCIAL_LABEL_MAP[key] || platform || ''
}

/** ArticleVO -> 前端 article 结构 */
function normalizeArticle(vo) {
  const publishTime = vo.publishTime || vo.createTime || ''
  return {
    ltUuid: String(vo.ltUuid),
    title: vo.title || '',
    excerpt: vo.excerpt || '',
    content: vo.content || '',
    date: String(publishTime).replace('T', ' '),
    updated: String(vo.updateTime || '').replace('T', ' '),
    indexImg: resolveImageUrl(vo.indexImg),
    bannerImg: resolveImageUrl(vo.bannerImg),
    sticky: vo.top === 1 ? 1 : 0,
    categoryBar: vo.categoryBar === 1,
    categories: [],
    tags: [],
    categoryIds: vo.categoryIds || [],
    tagIds: vo.tagIds || [],
    views: vo.views ?? vo.baseViews ?? 0,
    authorName: vo.authorName || '',
  }
}

/** 后端分类树 id -> name */
function flattenCategoryNames(nodes, map = new Map()) {
  for (const node of nodes || []) {
    map.set(String(node.id), node.name)
    flattenCategoryNames(node.children, map)
  }
  return map
}

export const useBlogStore = defineStore('blog', () => {
  /**
   * 数据按域拆分，按需加载：
   * - settings：全站壳层（导航栏/页脚/banner/主题/每页条数），首屏必需
   * - articles：首页/归档/分类/标签/详情共用的文章数据（含分类名、标签名映射）
   * - links：仅友链页
   * - about：仅关于页
   * 每个域独立幂等（同一请求只发一次），避免首次进入就把所有模块接口都请求了。
   */

  /** 各域加载状态 */
  const settingsLoading = ref(false)
  const settingsLoaded = ref(false)
  const articlesLoading = ref(false)
  const articlesLoaded = ref(false)
  const linksLoading = ref(false)
  const linksLoaded = ref(false)
  const aboutLoading = ref(false)
  const aboutLoaded = ref(false)
  const statsLoading = ref(false)
  const statsLoaded = ref(false)

  const error = ref(null)

  /** 已发布文章（前端格式） */
  const articles = ref([])
  /** 分类 id -> name */
  const categoryNames = ref(new Map())
  /** 标签 id -> name */
  const tagNames = ref(new Map())
  /** 归一化的站点设置 */
  const settings = ref({})

  /** 关于页内容（来自后端 pageKey=about） */
  const aboutContent = ref('')

  /** 站点统计（来自后端 /api/blog/stats） */
  const stats = ref({})

  /** 首屏启动屏障：站点设置就绪即可渲染（其余数据由各页面按需加载） */
  const isReady = computed(() => settingsLoaded.value)

  /** 站点配置：全站共用，幂等加载 */
  async function loadSettings() {
    if (settingsLoaded.value || settingsLoading.value) return
    settingsLoading.value = true
    error.value = null
    try {
      const settingVOs = await blogApi.settings()
      const parsed = {}
      for (const item of settingVOs || []) {
        const key = SETTING_KEY_MAP[item.configKey] || item.configKey
        parsed[key] = parseSettingValue(item.configKey, item.configValue)
      }
      settings.value = parsed
      applySettings(parsed)
      settingsLoaded.value = true
    } catch (e) {
      error.value = e?.message || '站点配置加载失败'
      // 配置失败也放行，使用 config/site.js 的默认值兜底
      settingsLoaded.value = true
    } finally {
      settingsLoading.value = false
    }
  }

  /** 文章数据：首页/归档/分类/标签/详情共用，幂等加载 */
  async function loadArticles() {
    if (articlesLoaded.value || articlesLoading.value) return
    articlesLoading.value = true
    try {
      const [articleVOs, categoryNodes, tagVOs] = await Promise.all([
        blogApi.allPublishedArticles(),
        blogApi.categoryTree(),
        blogApi.tags(),
      ])

      // 映射表
      categoryNames.value = flattenCategoryNames(categoryNodes)
      tagNames.value = new Map((tagVOs || []).map((item) => [String(item.id), item.name]))

      // 文章归一化：把 categoryIds/tagIds 映射为名称
      const normalized = (articleVOs || []).map((vo) => {
        const article = normalizeArticle(vo)
        article.categories = (vo.categoryIds || [])
          .map((id) => categoryNames.value.get(String(id)))
          .filter(Boolean)
        article.tags = (vo.tagIds || [])
          .map((id) => tagNames.value.get(String(id)))
          .filter(Boolean)
        return article
      })
      articles.value = normalized
      hydrate(normalized)
      articlesLoaded.value = true
    } catch (e) {
      // 加载失败也填充空数据，避免页面卡在空态
      if (articles.value.length === 0) hydrate([])
      articlesLoaded.value = true
    } finally {
      articlesLoading.value = false
    }
  }

  /**
   * 文章详情缓存：列表接口不返回正文，详情页按 ltUuid 单独查询后缓存于此。
   * key 为 ltUuid，value 为归一化后的完整文章（含正文、实时阅读量）。
   */
  const articleDetails = ref(new Map())

  /**
   * 按 ltUuid 加载文章详情（含完整正文），供详情页使用。
   * 同时触发一次阅读量累加，并用后端返回的展示阅读量即时更新列表与详情缓存。
   *
   * @param {string} ltUuid 文章业务ID
   * @param {object} categoryMap 分类 id->name（可选，缺省时用 store 已加载的映射）
   * @param {object} tagMap 标签 id->name（可选）
   * @returns {Promise<object|null>} 归一化后的完整文章，失败返回 null
   */
  async function loadArticleDetail(ltUuid, categoryMap, tagMap) {
    if (!ltUuid) return null
    try {
      const vo = await blogApi.getArticle(ltUuid)
      const detail = normalizeArticle(vo)
      const cMap = categoryMap || categoryNames.value
      const tMap = tagMap || tagNames.value
      detail.categories = (vo.categoryIds || []).map((id) => cMap.get(String(id))).filter(Boolean)
      detail.tags = (vo.tagIds || []).map((id) => tMap.get(String(id))).filter(Boolean)
      articleDetails.value.set(String(ltUuid), detail)

      // 阅读量 +1：用后端返回的展示阅读量即时回显，避免等下次刷新才变化。
      try {
        const displayViews = await blogApi.recordArticleView(ltUuid)
        if (typeof displayViews === 'number') {
          detail.views = displayViews
          const inList = articles.value.find((item) => item.ltUuid === String(ltUuid))
          if (inList) inList.views = displayViews
        }
      } catch {
        // 阅读量记录失败不影响正文展示
      }
      return detail
    } catch {
      return null
    }
  }

  /** 友链：仅友链页调用，幂等加载 */
  async function loadLinks() {
    if (linksLoaded.value || linksLoading.value) return
    linksLoading.value = true
    try {
      const linkVOs = await blogApi.links()
      // 后端已强制只返回显示状态的友链，前端不再过滤
      applyLinks(linkVOs || [])
      linksLoaded.value = true
    } catch {
      linksLoaded.value = true
    } finally {
      linksLoading.value = false
    }
  }

  /** 关于页：仅关于页调用，按 pageKey 精确请求单页，幂等加载 */
  async function loadAbout() {
    if (aboutLoaded.value || aboutLoading.value) return
    aboutLoading.value = true
    try {
      const page = await blogApi.pageDetail('about')
      applyAbout(page)
      aboutLoaded.value = true
    } catch {
      aboutLoaded.value = true
    } finally {
      aboutLoading.value = false
    }
  }

  /** 站点统计：由后端聚合计算，前端只展示，幂等加载 */
  async function loadStats() {
    if (statsLoaded.value || statsLoading.value) return
    statsLoading.value = true
    try {
      stats.value = (await blogApi.getStats()) || {}
      statsLoaded.value = true
    } catch {
      statsLoaded.value = true
    } finally {
      statsLoading.value = false
    }
  }

  /** 记录一次站点访问，成功后重新加载统计以展示最新值 */
  async function recordVisit() {
    try {
      await blogApi.recordSiteVisit()
      statsLoaded.value = false
      await loadStats()
    } catch {
      // 统计失败不影响页面访问
    }
  }

  function applySettings(values) {
    if (!values || !Object.keys(values).length) return
    if (values.siteTitle) site.title = values.siteTitle
    if (values.navbarTitle) site.navbarTitle = values.navbarTitle
    if (values.slogan) site.slogan = values.slogan
    if (values.author) site.author = values.author
    if (values.description) site.description = values.description
    if (values.since != null) site.since = values.since
    if (values.perPage != null && values.perPage > 0) indexPage.perPage = values.perPage
    if (values.darkModeDefault) darkMode.default = values.darkModeDefault
    if (typeof values.categoryBar === 'boolean') categoryBar.enable = values.categoryBar
    if (values.bannerHeights && typeof values.bannerHeights === 'object') {
      Object.assign(bannerHeights, values.bannerHeights)
    }
    if (values.bannerImages && typeof values.bannerImages === 'object') {
      // 后台上传的图片可能是 objectKey 或 /files/ 路径，统一解析为可访问地址；空值保留默认图
      const resolved = {}
      for (const [key, value] of Object.entries(values.bannerImages)) {
        const url = resolveImageUrl(value)
        if (url) resolved[key] = url
      }
      Object.assign(banners, resolved)
    }
    if (values.backgroundMode === 'banner' || values.backgroundMode === 'fullscreen') {
      backgroundMode.value = values.backgroundMode
    }
    if (values.clickEffects && typeof values.clickEffects === 'object') {
      Object.assign(clickEffects, values.clickEffects)
    }
    if (values.homeSidebar && typeof values.homeSidebar === 'object') {
      Object.assign(homeSidebar, values.homeSidebar)
    }
    if (values.icp != null) site.icp = values.icp
    if (values.police != null) site.police = values.police
  }

  function applyLinks(linkVOs) {
    const visible = (linkVOs || [])
      .sort((a, b) => (a.sort || 0) - (b.sort || 0))
      .map((item) => ({
        title: item.title,
        intro: item.intro || '',
        link: item.link,
        avatar: resolveImageUrl(item.avatar) || '/img/avatar.png',
      }))
    if (visible.length) links.items = visible
  }

  function applyAbout(page) {
    if (!page) return
    about.avatar = resolveImageUrl(page.avatar) || about.avatar
    about.name = page.title || about.name
    about.intro = page.intro || about.intro
    if (page.content) aboutContent.value = page.content
    if (Array.isArray(page.socials) && page.socials.length) {
      about.icons = page.socials
        .slice()
        .sort((a, b) => (a.sort || 0) - (b.sort || 0))
        .map((item) => ({
          class: item.icon || socialIconClass(item.platform),
          link: item.url,
          tip: socialLabel(item.platform),
        }))
    }
  }

  return {
    error,
    isReady,
    articles,
    articleDetails,
    settings,
    aboutContent,
    stats,
    loadSettings,
    loadArticles,
    loadArticleDetail,
    loadLinks,
    loadAbout,
    loadStats,
    recordVisit,
  }
})
