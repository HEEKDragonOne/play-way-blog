import { reactive, ref } from 'vue'

// 这些对象会被后台站点设置/页面配置在运行时修改，需用 reactive 包裹以保证视图响应更新。
export const site = reactive({
  title: '墨水记忆',
  navbarTitle: '墨水记忆',
  slogan: 'The palest ink is better than the best memory.',
  subtitle: '',
  author: '墨水记忆',
  description: '基于 hexo-theme-fluid 视觉与交互，使用 Vite + Vue 3 重写的博客前端。',
  language: 'zh-CN',
  tabTitleSeparator: ' - ',
  since: 2026,
  icp: '',
  police: '',
})

export const menu = [
  { key: 'home', name: '首页', link: '/', icon: 'icon-home-fill' },
  { key: 'archive', name: '归档', link: '/archives/', icon: 'icon-archive-fill' },
  { key: 'category', name: '分类', link: '/categories/', icon: 'icon-category-fill' },
  { key: 'tag', name: '标签', link: '/tags/', icon: 'icon-tags-fill' },
  { key: 'links', name: '友链', link: '/links/', icon: 'icon-link-fill' },
  { key: 'about', name: '关于', link: '/about/', icon: 'icon-author' },
  { key: 'cabinet', name: '文件柜', link: '/cabinet/', icon: 'icon-cabinet-fill' },
]

export const banners = reactive({
  home: '/img/default.jpg',
  article: '/img/default.jpg',
  archive: '/img/default.jpg',
  category: '/img/default.jpg',
  tag: '/img/default.jpg',
  about: '/img/default.jpg',
  links: '/img/default.jpg',
  cabinet: '/img/default.jpg',
  page: '/img/default.jpg',
  '404': '/img/default.jpg',
})

/** 背景展示模式：banner=仅顶部横幅；fullscreen=背景图铺满整屏、内容浮层 */
export const backgroundMode = reactive({ value: 'banner' })

/**
 * 鼠标点击特效（后台站点设置 click_effects 控制）
 * 默认关闭，避免未配置时突然出现特效；文字列表与参考文章一致。
 */
/**
 * 首页右侧信息侧边栏（后台站点设置 home_sidebar 控制）
 * 四个模块独立开关；头像/名字/签名/社交默认复用「关于」与站点基础配置。
 */
export const homeSidebar = reactive({
  profileEnabled: true,
  noticeEnabled: true,
  latestEnabled: true,
  statsEnabled: true,
  profileName: '',
  profileSlogan: '',
  noticeText: '人生就像品茗，懂得吃苦，才能回甘啊。',
  followUrl: '/about/',
  latestCount: 5,
  visitors: 0,
})

export const clickEffects = reactive({
  fireworksEnabled: false,
  textEnabled: false,
  texts: [
    '富强', '民主', '文明', '和谐', '自由', '平等',
    '公正', '法治', '爱国', '敬业', '诚信', '友善',
  ],
  randomColor: true,
})

/** 文章详情页当前文章的 Banner（由 ArticleView 写入，供全屏背景使用） */
export const articleBanner = ref('')

export const bannerHeights = reactive({
  home: 100,
  article: 70,
  archive: 60,
  category: 60,
  tag: 80,
  about: 60,
  links: 60,
  cabinet: 60,
  page: 60,
  '404': 85,
})

export const bannerMaskAlpha = 0.3
export const parallax = true
export const scrollDownArrow = {
  enable: true,
  bannerHeightLimit: 80,
}
export const scrollTopArrow = true
export const darkMode = reactive({
  enable: true,
  default: 'auto',
})
export const typing = {
  enable: true,
  typeSpeed: 70,
  cursorChar: '_',
  loop: false,
}
export const indexPage = reactive({
  perPage: 5,
  showDate: true,
  showCategory: true,
  showTag: true,
  autoExcerptLength: 200,
})

export const about = reactive({
  avatar: '/img/avatar.png',
  name: '墨水记忆',
  intro: 'The palest ink is better than the best memory. · Vue 3 Edition',
  icons: [
    {
      class: 'iconfont-social icon-github-fill',
      link: 'https://github.com/fluid-dev/hexo-theme-fluid',
      tip: 'GitHub',
    },
    {
      class: 'iconfont-social icon-mail',
      link: 'mailto:hello@playway.dev',
      tip: 'Email',
    },
    {
      class: 'iconfont-social icon-rss-fill',
      link: '/archives/',
      tip: 'RSS',
    },
  ],
})

export const links = reactive({
  title: '友链',
  subtitle: '友情链接',
  items: [
    {
      title: 'Fluid Blog',
      intro: '主题官方博客',
      link: 'https://hexo.fluid-dev.com/',
      avatar: '/img/default.jpg',
    },
    {
      title: 'Fluid Docs',
      intro: '主题使用指南',
      link: 'https://hexo.fluid-dev.com/docs/',
      avatar: '/img/default.jpg',
    },
    {
      title: 'Fluid Repo',
      intro: '主题 GitHub 仓库',
      link: 'https://github.com/fluid-dev/hexo-theme-fluid',
      avatar: '/img/default.jpg',
    },
    {
      title: 'Vue.js',
      intro: '渐进式 JavaScript 框架',
      link: 'https://cn.vuejs.org/',
      avatar: '/img/avatar.png',
    },
    {
      title: 'Vite',
      intro: '下一代前端构建工具',
      link: 'https://cn.vitejs.dev/',
      avatar: '/img/avatar.png',
    },
    {
      title: 'Hexo',
      intro: '快速、简洁且高效的博客框架',
      link: 'https://hexo.io/zh-cn/',
      avatar: '/img/avatar.png',
    },
  ],
})

export const copyright = {
  enable: true,
  license: 'BY',
  author: {
    enable: true,
  },
  articleDate: {
    enable: true,
  },
  updateDate: {
    enable: false,
  },
}

export const toc = {
  enable: true,
  placement: 'right',
  expandAll: true,
}

export const categoryBar = reactive({
  enable: false,
  placement: 'left',
  articleLimit: 0,
})

export const search = {
  enable: true,
}
