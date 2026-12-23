import { computed, reactive, ref } from 'vue'
import { defineStore } from 'pinia'
import { blogApi } from '@/api/blog'
import { createSeed } from '@/data/seed'

/** 文章状态：后端数值 -> 前端文案 */
const STATUS_TEXT = {
  0: 'draft',
  1: 'unpublished',
  2: 'published',
  3: 'offline',
}

/** 文章状态：前端文案 -> 后端数值 */
const STATUS_VALUE = {
  draft: 0,
  unpublished: 1,
  published: 2,
  offline: 3,
}

/** 站点配置：后端 snake_case -> 前端 camelCase */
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
  comment_anonymous: 'commentAnonymous',
  register_enabled: 'registerEnabled',
  comment_auto_moderate: 'commentAutoModerate',
  cabinet_enabled: 'cabinetEnabled',
  cabinet_anonymous: 'cabinetAnonymous',
}

/** 站点配置：前端 camelCase -> 后端 snake_case */
const SETTING_KEY_REVERSE = Object.fromEntries(
  Object.entries(SETTING_KEY_MAP).map(([backendKey, frontendKey]) => [frontendKey, backendKey]),
)

/** 前端字段名集合：用于过滤历史上被误存为配置键的驼峰脏数据 */
const FRONTEND_SETTING_KEYS = new Set(Object.values(SETTING_KEY_MAP))

const BOOLEAN_SETTING_KEYS = new Set([
  'category_bar', 'toc', 'search', 'parallax', 'comment_anonymous', 'register_enabled',
  'comment_auto_moderate', 'cabinet_enabled', 'cabinet_anonymous',
])
const NUMBER_SETTING_KEYS = new Set(['per_page'])

/** 首次加载失败时兜底使用的种子数据（懒加载，避免每次都解析 md） */
let seedData = null
function getSeed() {
  if (!seedData) seedData = createSeed()
  return seedData
}

function emptyState() {
  return {
    articles: [],
    categories: [],
    tags: [],
    links: [],
    settings: {},
    about: { id: null, avatar: '/img/avatar.png', name: '墨水记忆', intro: '', content: '', icons: [] },
  }
}

function statusToText(status) {
  return STATUS_TEXT[status] || 'draft'
}

function textToStatus(status) {
  if (typeof status === 'number') return status
  return STATUS_VALUE[status] ?? 0
}

/**
 * ID 列表归一化：后端返回、单选 cascader 写入的值可能是单值/数字字符串/数组/null。
 * 统一转成数字数组，避免对非数组调用 .map 报错。
 */
export function toIdArray(value) {
  if (value == null || value === '') return []
  if (Array.isArray(value)) {
    return value.map(Number).filter((n) => Number.isFinite(n))
  }
  const n = Number(value)
  return Number.isFinite(n) ? [n] : []
}

function toArticle(vo) {
  const content = vo.content || ''
  return {
    id: String(vo.ltUuid),
    dbId: vo.id,
    ltUuid: String(vo.ltUuid),
    title: vo.title || '',
    excerpt: vo.excerpt || '',
    indexImg: vo.indexImg || '',
    bannerImg: vo.bannerImg || '',
    content,
    author: vo.authorName || '',
    authorId: vo.authorId || '',
    sticky: vo.top === 1,
    categoryBar: vo.categoryBar === 1,
    status: statusToText(vo.status),
    views: vo.baseViews ?? 0,
    date: (vo.publishTime || vo.createTime || '').slice(0, 19),
    publishTime: vo.publishTime || '',
    updated: vo.updateTime || '',
    categoryIds: toIdArray(vo.categoryIds),
    tagIds: toIdArray(vo.tagIds),
    readTime: `${Math.max(1, Math.ceil(content.length / 300))} min`,
  }
}

function toArticleBO(payload) {
  const publishTime = payload.publishTime
    || (payload.date ? `${String(payload.date).slice(0, 10)} 00:00:00` : null)
  return {
    title: payload.title,
    excerpt: payload.excerpt,
    indexImg: payload.indexImg,
    bannerImg: payload.bannerImg,
    content: payload.content,
    authorId: payload.authorId,
    authorName: payload.author || payload.authorName,
    top: payload.sticky === true || payload.top === 1 ? 1 : 0,
    categoryBar: payload.categoryBar === true || payload.categoryBar === 1 ? 1 : 0,
    status: textToStatus(payload.status),
    baseViews: payload.views ?? payload.baseViews ?? 0,
    publishTime,
    categoryIds: toIdArray(payload.categoryIds),
    tagIds: toIdArray(payload.tagIds),
  }
}

function flattenCategories(tree, parentId = null, result = []) {
  for (const node of tree || []) {
    result.push({
      id: node.id,
      name: node.name,
      parentId,
      description: node.description || '',
      sort: node.sort ?? 0,
      count: node.articleCount ?? 0,
    })
    flattenCategories(node.children, node.id, result)
  }
  return result
}

function toAbout(page) {
  return {
    id: page.id,
    avatar: page.avatar || '/img/avatar.png',
    name: page.title || '墨水记忆',
    intro: page.intro || '',
    content: page.content || '',
    icons: (page.socials || []).map((social, index) => ({
      id: social.id || `social-${index}`,
      type: social.platform || 'Website',
      link: social.url || '',
    })),
  }
}

function parseSettingValue(key, value) {
  if (key === 'banner_heights' || key === 'banner_images' || key === 'click_effects' || key === 'home_sidebar') {
    try {
      return JSON.parse(value)
    } catch {
      return {}
    }
  }
  if (BOOLEAN_SETTING_KEYS.has(key)) return value === 'true'
  if (NUMBER_SETTING_KEYS.has(key)) {
    const number = Number(value)
    return Number.isNaN(number) ? value : number
  }
  return value
}

function stringifySettingValue(value) {
  if (value !== null && typeof value === 'object') return JSON.stringify(value)
  return String(value ?? '')
}

export const useContentStore = defineStore('content', () => {
  const state = ref(emptyState())
  const loading = ref(false)
  const loadError = ref('')

  /** 各数据集独立加载状态，实现按需加载 */
  const loadedFlags = reactive({
    articles: false,
    categories: false,
    tags: false,
    links: false,
    pages: false,
    settings: false,
  })
  /** 进行中的请求，用于去重（同一数据集并发调用只发一次） */
  const inflight = {}
  /** 兼容旧引用：任一数据集加载过即为 true */
  const loaded = computed(() => Object.values(loadedFlags).some(Boolean))

  const articles = computed(() => state.value.articles)
  const categories = computed(() => state.value.categories)
  const tags = computed(() => state.value.tags)
  const links = computed(() => state.value.links)
  const settings = computed(() => state.value.settings)
  const about = computed(() => state.value.about)

  const sortedArticles = computed(() =>
    [...articles.value].sort((a, b) => {
      if (a.sticky !== b.sticky) return a.sticky ? -1 : 1
      return String(b.date || '').localeCompare(String(a.date || ''))
    }),
  )

  const publishedArticles = computed(() =>
    articles.value.filter((article) => article.status === 'published'),
  )

  const draftArticles = computed(() =>
    articles.value.filter((article) => article.status === 'draft'),
  )

  function categoryName(id) {
    return categories.value.find((item) => item.id === id)?.name || ''
  }

  function categoryPath(ids = []) {
    return ids.map(categoryName).filter(Boolean).join(' / ')
  }

  function categoryIdsWithChildren(id) {
    const ids = [id]
    const walk = (parentId) => {
      categories.value
        .filter((item) => item.parentId === parentId)
        .forEach((child) => {
          ids.push(child.id)
          walk(child.id)
        })
    }
    walk(id)
    return ids
  }

  function articleCountByCategory(id) {
    const ids = new Set(categoryIdsWithChildren(id))
    return articles.value.filter((article) =>
      (article.categoryIds || []).some((categoryId) => ids.has(categoryId)),
    ).length
  }

  function tagName(id) {
    return tags.value.find((item) => item.id === id)?.name || ''
  }

  function articleCountByTag(id) {
    return articles.value.filter((article) => (article.tagIds || []).includes(id)).length
  }

  function getArticle(id) {
    return articles.value.find((article) => article.id === id || article.ltUuid === id) || null
  }

  /**
   * 通用数据集加载器：带去重（同一数据集并发调用只发一次请求）与失败兜底。
   * @param {string} key loadedFlags 的键
   * @param {Function} fetcher 返回 Promise 的请求函数
   * @param {Function} apply 成功后写入 state 的函数
   * @param {Function} fallback 失败时使用的种子数据生成函数
   * @param {string} stateKey 写入 state 的字段名（默认与 key 相同）
   * @param {boolean} force 为 true 时即使已加载也重新请求（CRUD 后刷新用）
   */
  async function loadPart(key, fetcher, apply, fallback, stateKey = key, force = false) {
    if (loadedFlags[key] && !force) return
    if (inflight[key]) return inflight[key]
    loading.value = true
    const task = (async () => {
      try {
        apply(await fetcher())
        loadedFlags[key] = true
        loadError.value = ''
      } catch (error) {
        state.value[stateKey] = fallback()
        loadedFlags[key] = true
        loadError.value = error.message
      } finally {
        delete inflight[key]
        loading.value = false
      }
    })()
    inflight[key] = task
    return task
  }

  function loadArticles(force = false) {
    return loadPart(
      'articles',
      () => blogApi.pageArticles({ pageNum: 1, pageSize: 500 }),
      (page) => { state.value.articles = (page?.records || []).map(toArticle) },
      () => getSeed().articles,
      'articles',
      force,
    )
  }

  function loadCategories(force = false) {
    return loadPart(
      'categories',
      () => blogApi.categoryTree(),
      (tree) => { state.value.categories = flattenCategories(tree || []) },
      () => getSeed().categories,
      'categories',
      force,
    )
  }

  function loadTags(force = false) {
    return loadPart(
      'tags',
      () => blogApi.listTags(),
      (list) => { state.value.tags = (list || []).map((tag) => ({ id: tag.id, name: tag.name, count: tag.articleCount ?? 0 })) },
      () => getSeed().tags,
      'tags',
      force,
    )
  }

  function loadLinks(force = false) {
    return loadPart(
      'links',
      () => blogApi.listLinks(),
      (list) => { state.value.links = list || [] },
      () => getSeed().links,
      'links',
      force,
    )
  }

  function loadPages(force = false) {
    return loadPart(
      'pages',
      () => blogApi.listPages(),
      (list) => {
        const page = (list || []).find((item) => item.pageKey === 'about')
        state.value.about = page ? toAbout(page) : emptyState().about
      },
      () => {
        const seedPage = (getSeed().pages || []).find((item) => item.pageKey === 'about')
        return seedPage ? toAbout(seedPage) : emptyState().about
      },
      'about',
      force,
    )
  }

  function loadSettings(force = false) {
    return loadPart(
      'settings',
      () => blogApi.listSettings(),
      (list) => {
        state.value.settings = (list || []).reduce((result, item) => {
          // 兼容历史脏数据：早期版本曾把驼峰键（如 commentAnonymous）直接写入配置表，
          // 这类键不是合法后端键（slogan/toc 等 identity 键仍是合法键），直接忽略避免覆盖正确值。
          if (FRONTEND_SETTING_KEYS.has(item.configKey) && !SETTING_KEY_MAP[item.configKey]) return result
          const key = SETTING_KEY_MAP[item.configKey] || item.configKey
          result[key] = parseSettingValue(item.configKey, item.configValue)
          return result
        }, {})
      },
      () => getSeed().settings,
      'settings',
      force,
    )
  }

  /**
   * 全量加载：仅在确实需要所有数据集的场景调用（如数据重置）。
   * 已加载的数据集不会重复请求（去重由 loadPart 保证）。
   */
  async function loadAll() {
    await Promise.all([
      loadArticles(), loadCategories(), loadTags(), loadLinks(), loadPages(), loadSettings(),
    ])
  }

  async function saveArticle(payload) {
    try {
      const id = payload.id || payload.ltUuid
      if (id) {
        await blogApi.updateArticle(id, toArticleBO(payload))
      } else {
        await blogApi.createArticle(toArticleBO(payload))
      }
      // 文章变更影响文章列表及分类/标签的文章计数
      await Promise.all([loadArticles(true), loadCategories(true), loadTags(true)])
      return { ok: true }
    } catch (error) {
      return { ok: false, message: error.message }
    }
  }

  async function deleteArticle(id) {
    try {
      await blogApi.deleteArticle(id)
      await Promise.all([loadArticles(true), loadCategories(true), loadTags(true)])
      return { ok: true }
    } catch (error) {
      return { ok: false, message: error.message }
    }
  }

  async function saveCategory(payload) {
    try {
      const body = {
        name: payload.name,
        parentId: payload.parentId || 0,
        description: payload.description || '',
        sort: payload.sort ?? 0,
      }
      if (payload.id) {
        await blogApi.updateCategory(payload.id, body)
      } else {
        await blogApi.createCategory(body)
      }
      await loadCategories(true)
      return { ok: true }
    } catch (error) {
      return { ok: false, message: error.message }
    }
  }

  async function deleteCategory(id) {
    try {
      await blogApi.deleteCategory(id)
      await loadCategories(true)
      return { ok: true }
    } catch (error) {
      return { ok: false, message: error.message }
    }
  }

  async function saveTag(payload) {
    try {
      if (payload.id) {
        await blogApi.updateTag(payload.id, { name: payload.name })
      } else {
        await blogApi.createTag({ name: payload.name })
      }
      await loadTags(true)
      return { ok: true }
    } catch (error) {
      return { ok: false, message: error.message }
    }
  }

  async function deleteTag(id) {
    try {
      await blogApi.deleteTag(id)
      await loadTags(true)
      return { ok: true }
    } catch (error) {
      return { ok: false, message: error.message }
    }
  }

  async function saveLink(payload) {
    try {
      const body = {
        title: payload.title,
        link: payload.link,
        avatar: payload.avatar || '/img/avatar.png',
        intro: payload.intro || '',
        sort: payload.sort ?? 0,
        status: payload.status ?? 1,
      }
      if (payload.id) {
        await blogApi.updateLink(payload.id, body)
      } else {
        await blogApi.createLink(body)
      }
      await loadLinks(true)
      return { ok: true }
    } catch (error) {
      return { ok: false, message: error.message }
    }
  }

  async function deleteLink(id) {
    try {
      await blogApi.deleteLink(id)
      await loadLinks(true)
      return { ok: true }
    } catch (error) {
      return { ok: false, message: error.message }
    }
  }

  async function updateAbout(payload) {
    try {
      const aboutPage = state.value.about
      if (!aboutPage.id) {
        throw new Error('关于页面不存在')
      }
      await blogApi.updatePage(aboutPage.id, {
        pageKey: 'about',
        title: payload.name,
        avatar: payload.avatar,
        intro: payload.intro,
        content: payload.content,
        status: 1,
        socials: (payload.icons || []).map((item, index) => ({
          platform: item.type,
          url: item.link,
          icon: '',
          sort: index,
        })),
      })
      await loadPages(true)
      return { ok: true }
    } catch (error) {
      return { ok: false, message: error.message }
    }
  }

  async function updateSettings(payload) {
    try {
      const items = Object.entries(payload).map(([key, value]) => ({
        configKey: SETTING_KEY_REVERSE[key] || key,
        configValue: stringifySettingValue(value),
      }))
      await blogApi.saveSettings(items)
      await loadSettings(true)
      return { ok: true }
    } catch (error) {
      return { ok: false, message: error.message }
    }
  }

  function exportData() {
    return JSON.stringify(state.value, null, 2)
  }

  async function resetData() {
    await Promise.all([
      loadArticles(true), loadCategories(true), loadTags(true),
      loadLinks(true), loadPages(true), loadSettings(true),
    ])
  }

  return {
    state,
    loaded,
    loadedFlags,
    loading,
    loadError,
    loadAll,
    loadArticles,
    loadCategories,
    loadTags,
    loadLinks,
    loadPages,
    loadSettings,
    articles,
    sortedArticles,
    publishedArticles,
    draftArticles,
    categories,
    tags,
    links,
    settings,
    about,
    categoryName,
    categoryPath,
    categoryIdsWithChildren,
    articleCountByCategory,
    tagName,
    articleCountByTag,
    getArticle,
    saveArticle,
    deleteArticle,
    saveCategory,
    deleteCategory,
    saveTag,
    deleteTag,
    saveLink,
    deleteLink,
    updateAbout,
    updateSettings,
    exportData,
    resetData,
  }
})
