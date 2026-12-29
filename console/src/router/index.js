import { createRouter, createWebHistory } from 'vue-router'
import NProgress from 'nprogress'
import { useAuthStore } from '@/stores/auth'
import { useContentStore } from '@/stores/content'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录', public: true },
  },
  {
    path: '/',
    component: () => import('@/layouts/AdminLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/DashboardView.vue'),
        meta: { title: '仪表盘', group: '概览' },
      },
      {
        path: 'articles',
        name: 'articles',
        component: () => import('@/views/articles/ArticleListView.vue'),
        meta: { title: '文章管理', group: '内容' },
      },
      {
        path: 'articles/new',
        name: 'article-new',
        component: () => import('@/views/articles/ArticleEditView.vue'),
        meta: { title: '新建文章', group: '内容', activeKey: '/articles' },
      },
      {
        path: 'articles/:id/edit',
        name: 'article-edit',
        component: () => import('@/views/articles/ArticleEditView.vue'),
        meta: { title: '编辑文章', group: '内容', activeKey: '/articles' },
      },
      {
        path: 'categories',
        name: 'categories',
        component: () => import('@/views/CategoryView.vue'),
        meta: { title: '分类管理', group: '内容' },
      },
      {
        path: 'tags',
        name: 'tags',
        component: () => import('@/views/TagView.vue'),
        meta: { title: '标签管理', group: '内容' },
      },
      {
        path: 'comments',
        name: 'comments',
        component: () => import('@/views/CommentView.vue'),
        meta: { title: '评论管理', group: '运营' },
      },
      {
        path: 'sensitive-words',
        name: 'sensitive-words',
        component: () => import('@/views/SensitiveWordView.vue'),
        meta: { title: '敏感词管理', group: '运营' },
      },
      {
        path: 'cabinet',
        name: 'cabinet',
        component: () => import('@/views/FileCabinetView.vue'),
        meta: { title: '文件柜管理', group: '运营' },
      },
      {
        path: 'goods',
        name: 'goods',
        component: () => import('@/views/GoodsView.vue'),
        meta: { title: '道具管理', group: '营销' },
      },
      {
        path: 'pools',
        name: 'pools',
        component: () => import('@/views/AwardPoolView.vue'),
        meta: { title: '奖池管理', group: '营销' },
      },
      {
        path: 'grades',
        name: 'grades',
        component: () => import('@/views/GradeView.vue'),
        meta: { title: '等级管理', group: '营销' },
      },
      {
        path: 'relations',
        name: 'relations',
        component: () => import('@/views/RelationView.vue'),
        meta: { title: '关联管理', group: '营销' },
      },
      {
        path: 'award-records',
        name: 'award-records',
        component: () => import('@/views/AwardRecordView.vue'),
        meta: { title: '发奖记录', group: '营销' },
      },
      {
        path: 'links',
        name: 'links',
        component: () => import('@/views/LinkView.vue'),
        meta: { title: '友链管理', group: '运营' },
      },
      {
        path: 'about',
        name: 'about',
        component: () => import('@/views/AboutView.vue'),
        meta: { title: '关于页面', group: '页面' },
      },
      {
        path: 'settings',
        name: 'settings',
        component: () => import('@/views/SettingsView.vue'),
        meta: { title: '站点设置', group: '系统' },
      },
      {
        path: 'pet',
        name: 'pet',
        component: () => import('@/views/PetView.vue'),
        meta: { title: '看门狗设置', group: '系统' },
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('@/views/UsersView.vue'),
        meta: { title: '用户管理', group: '系统' },
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/ProfileView.vue'),
        meta: { title: '个人信息', group: '系统' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFoundView.vue'),
    meta: { title: '页面不存在', public: true },
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

NProgress.configure({ showSpinner: false })

router.beforeEach((to) => {
  NProgress.start()
  const auth = useAuthStore()
  if (!to.meta.public && !auth.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.name === 'login' && auth.isLoggedIn) {
    return { path: '/dashboard' }
  }
  return true
})

router.afterEach((to) => {
  NProgress.done()
  const content = useContentStore()
  const siteName = content.settings.siteTitle || '控制台'
  document.title = `${to.meta.title || '控制台'} - ${siteName}`
})

export default router
