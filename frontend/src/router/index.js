import { createRouter, createWebHistory, START_LOCATION } from 'vue-router'
import NProgress from 'nprogress'

import HomeView from '@/views/HomeView.vue'
import { useBlogStore } from '@/stores/blog'

/**
 * 页面 -> 所需数据域。
 * 站点设置（settings）为全站壳层，所有页面都加载；其余按页面元数据按需加载：
 * - 首页/归档/分类/标签/文章详情共用文章数据（含分类名、标签名映射）
 * - 友链页只加载友链
 * - 关于页只加载关于页
 * 注意：归档、分类、标签本身没有独立接口，其数据均由文章在前端派生，
 * 因此加载文章即覆盖这几页，不会重复请求。
 */
const PAGE_DATA_LOADER = {
  home: 'loadArticles',
  archive: 'loadArticles',
  categories: 'loadArticles',
  category: 'loadArticles',
  tags: 'loadArticles',
  tag: 'loadArticles',
  article: 'loadArticles',
  links: 'loadLinks',
  about: 'loadAbout',
}

const routes = [
  {
    path: '/',
    name: 'home',
    component: HomeView,
    meta: { page: 'home' },
  },
  {
    path: '/archives/',
    name: 'archives',
    component: () => import('@/views/ArchiveView.vue'),
    meta: { page: 'archive' },
  },
  {
    path: '/categories/',
    name: 'categories',
    component: () => import('@/views/CategoriesView.vue'),
    meta: { page: 'categories' },
  },
  {
    path: '/categories/:name/',
    name: 'category',
    component: () => import('@/views/CategoryView.vue'),
    meta: { page: 'category' },
  },
  {
    path: '/tags/',
    name: 'tags',
    component: () => import('@/views/TagsView.vue'),
    meta: { page: 'tags' },
  },
  {
    path: '/tags/:name/',
    name: 'tag',
    component: () => import('@/views/TagView.vue'),
    meta: { page: 'tag' },
  },
  {
    path: '/about/',
    name: 'about',
    component: () => import('@/views/AboutView.vue'),
    meta: { page: 'about' },
  },
  {
    path: '/links/',
    name: 'links',
    component: () => import('@/views/LinksView.vue'),
    meta: { page: 'links' },
  },
  {
    path: '/cabinet/',
    name: 'cabinet',
    component: () => import('@/views/CabinetView.vue'),
    meta: { page: 'cabinet' },
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
  },
  {
    path: '/set-password',
    name: 'set-password',
    component: () => import('@/views/SetPasswordView.vue'),
  },
  {
    path: '/profile',
    name: 'profile',
    component: () => import('@/views/PortalProfileView.vue'),
  },
  {
    path: '/:year(\\d{4})/:month(\\d{2})/:day(\\d{2})/:ltUuid/',
    name: 'article',
    component: () => import('@/views/ArticleView.vue'),
    meta: { page: 'article' },
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFoundView.vue'),
    meta: { page: '404' },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    // 首次进入 / 刷新：始终从顶部开始。
    // 浏览器可能在 JS 执行前就按刷新前的位置恢复滚动（尤其是点击往下箭头后），
    // 这里显式忽略 savedPosition 和 URL 锚点，避免刷新后停在「箭头跳转的位置」。
    if (from === START_LOCATION) {
      return { top: 0, behavior: 'instant' }
    }
    // 站内锚点（文章目录）用平滑滚动定位，样式层面不再全局 smooth
    if (to.hash) {
      return { el: to.hash, top: 80, behavior: 'smooth' }
    }
    // 后退/前进恢复历史位置时必须瞬时完成，避免异步渲染期间视口被顶偏
    if (savedPosition) return { ...savedPosition, behavior: 'instant' }
    return { top: 0, behavior: 'instant' }
  },
})

router.beforeEach(async (to) => {
  NProgress.start()
  const blog = useBlogStore()
  try {
    // 站点设置为全站壳层，先加载（幂等，首次实际发起请求）
    await blog.loadSettings()
    // 再按目标页面加载其专属数据域，全部就绪后才放行，避免页面挂载时数据为空
    const loader = PAGE_DATA_LOADER[to.meta.page]
    if (loader && typeof blog[loader] === 'function') {
      await blog[loader]()
    }
  } catch {
    // 单个数据域加载失败不阻断导航，页面按空态渲染
  }
})

router.afterEach(() => {
  NProgress.done()
  const blog = useBlogStore()
  blog.recordVisit()
})

export default router
