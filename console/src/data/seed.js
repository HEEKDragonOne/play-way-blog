import helloFluid from './articles/hello-fluid.md?raw'
import vue3Notes from './articles/vue3-composition-api.md?raw'
import materialDesign from './articles/material-design.md?raw'
import viteBuild from './articles/vite-build.md?raw'
import darkModeCss from './articles/dark-mode-css.md?raw'
import markdownGuide from './articles/markdown-guide.md?raw'
import aboutContent from './about.md?raw'

function stripFrontMatter(source) {
  return source.replace(/^---\r?\n[\s\S]*?\r?\n---\r?\n?/, '')
}

const categories = [
  { id: 'frontend', name: '前端', parentId: null, description: '前端开发相关' },
  { id: 'hexo', name: 'Hexo', parentId: 'frontend', description: 'Hexo 与主题' },
  { id: 'vue', name: 'Vue', parentId: 'frontend', description: 'Vue 生态' },
  { id: 'engineering', name: '工程化', parentId: 'frontend', description: '构建与工具链' },
  { id: 'css', name: 'CSS', parentId: 'frontend', description: '样式与布局' },
  { id: 'design', name: '设计', parentId: null, description: '视觉与设计' },
  { id: 'writing', name: '写作', parentId: null, description: '写作与记录' },
]

const tags = [
  'Fluid',
  'Hexo',
  '主题',
  'Vue',
  '组合式API',
  '设计',
  'Material',
  'Vite',
  '构建',
  'CSS',
  '深色模式',
  'Markdown',
  '写作',
].map((name, index) => ({ id: `tag-${index + 1}`, name }))

const tagId = (name) => tags.find((item) => item.name === name)?.id

const articles = [
  {
    id: 'article-hello-fluid',
    ltUuid: '1950000000000000001',
    title: '开始使用 Fluid',
    date: '2026-11-20 10:00:00',
    updated: '2026-11-25 12:00:00',
    excerpt:
      'Fluid 是一款优雅的 Material Design 风格 Hexo 主题，本篇文章介绍它的基本特性与使用方式，以及这次 Vue 3 重写的整体思路。',
    categoryIds: ['frontend', 'hexo'],
    tagIds: ['Fluid', 'Hexo', '主题'].map(tagId),
    indexImg: '/img/default.jpg',
    bannerImg: '/img/default.png',
    sticky: true,
    categoryBar: false,
    status: 'published',
    content: stripFrontMatter(helloFluid),
  },
  {
    id: 'article-vue3-composition-api',
    ltUuid: '1950000000000000002',
    title: 'Vue 3 组合式 API 学习笔记',
    date: '2026-11-12 09:30:00',
    updated: '',
    excerpt:
      '记录 Vue 3 Composition API 的常用写法与最佳实践，包括 ref、computed、watch 与生命周期。',
    categoryIds: ['frontend', 'vue'],
    tagIds: ['Vue', '组合式API'].map(tagId),
    indexImg: '/img/default.png',
    bannerImg: '/img/default.png',
    sticky: false,
    categoryBar: false,
    status: 'published',
    content: stripFrontMatter(vue3Notes),
  },
  {
    id: 'article-material-design',
    ltUuid: '1950000000000000003',
    title: 'Material Design 的层次与阴影',
    date: '2026-10-28 18:00:00',
    updated: '',
    excerpt:
      '从阴影与卡片出发，理解 Material Design 如何通过高度（Elevation）建立清晰的视觉层次。',
    categoryIds: ['design'],
    tagIds: ['设计', 'Material'].map(tagId),
    indexImg: '/img/default.png',
    bannerImg: '/img/default.png',
    sticky: false,
    categoryBar: false,
    status: 'published',
    content: stripFrontMatter(materialDesign),
  },
  {
    id: 'article-vite-build',
    ltUuid: '1950000000000000004',
    title: 'Vite 构建优化实践',
    date: '2026-10-16 14:20:00',
    updated: '',
    excerpt:
      '从依赖预构建、代码分割到资源内联，整理 Vite 项目中常用的构建优化手段。',
    categoryIds: ['frontend', 'engineering'],
    tagIds: ['Vite', '构建'].map(tagId),
    indexImg: '',
    bannerImg: '/img/default.png',
    sticky: false,
    categoryBar: false,
    status: 'published',
    content: stripFrontMatter(viteBuild),
  },
  {
    id: 'article-dark-mode-css',
    ltUuid: '1950000000000000005',
    title: '用 CSS 变量实现深色模式',
    date: '2026-09-24 20:10:00',
    updated: '',
    excerpt:
      '使用 CSS 自定义属性与 prefers-color-scheme 媒体查询，实现平滑切换的深色模式。',
    categoryIds: ['frontend', 'css'],
    tagIds: ['CSS', '深色模式'].map(tagId),
    indexImg: '',
    bannerImg: '/img/default.png',
    sticky: false,
    categoryBar: false,
    status: 'published',
    content: stripFrontMatter(darkModeCss),
  },
  {
    id: 'article-markdown-guide',
    ltUuid: '1950000000000000006',
    title: 'Markdown 写作与排版指南',
    date: '2026-09-08 11:00:00',
    updated: '',
    excerpt:
      '一份覆盖标题、列表、引用、表格、代码块与图片的 Markdown 写作示例，用于检查文章排版效果。',
    categoryIds: ['writing'],
    tagIds: ['Markdown', '写作'].map(tagId),
    indexImg: '/img/default.jpg',
    bannerImg: '/img/default.png',
    sticky: false,
    categoryBar: false,
    status: 'published',
    content: stripFrontMatter(markdownGuide),
  },
]

const links = [
  {
    id: 'link-1',
    title: 'Fluid Blog',
    intro: '主题官方博客',
    link: 'https://hexo.fluid-dev.com/',
    avatar: '/img/default.jpg',
  },
  {
    id: 'link-2',
    title: 'Fluid Docs',
    intro: '主题使用指南',
    link: 'https://hexo.fluid-dev.com/docs/',
    avatar: '/img/default.jpg',
  },
  {
    id: 'link-3',
    title: 'Fluid Repo',
    intro: '主题 GitHub 仓库',
    link: 'https://github.com/fluid-dev/hexo-theme-fluid',
    avatar: '/img/default.jpg',
  },
  {
    id: 'link-4',
    title: 'Vue.js',
    intro: '渐进式 JavaScript 框架',
    link: 'https://cn.vuejs.org/',
    avatar: '/img/avatar.png',
  },
  {
    id: 'link-5',
    title: 'Vite',
    intro: '下一代前端构建工具',
    link: 'https://cn.vitejs.dev/',
    avatar: '/img/avatar.png',
  },
  {
    id: 'link-6',
    title: 'Hexo',
    intro: '快速、简洁且高效的博客框架',
    link: 'https://hexo.io/zh-cn/',
    avatar: '/img/avatar.png',
  },
]

const settings = {
  siteTitle: '墨水记忆',
  navbarTitle: '墨水记忆',
  slogan: 'An elegant Material-Design theme for Hexo',
  author: '墨水记忆',
  description: '基于 hexo-theme-fluid 视觉与交互，使用 Vite + Vue 3 重写的博客前端。',
  since: 2026,
  perPage: 5,
  darkModeDefault: 'auto',
  categoryBar: false,
  toc: true,
  search: true,
  parallax: true,
  bannerHeights: {
    home: 100,
    article: 70,
    archive: 60,
    category: 60,
    tag: 80,
    about: 60,
    links: 60,
    page: 60,
    '404': 85,
  },
  bannerImages: {
    home: '/img/default.png',
    article: '/img/default.png',
    archive: '/img/default.png',
    category: '/img/default.png',
    tag: '/img/default.png',
    about: '/img/default.png',
    links: '/img/default.png',
    page: '/img/default.png',
    '404': '/img/default.png',
  },
  footerContent:
    '<a href="https://hexo.io" target="_blank" rel="nofollow noopener"><span>Hexo</span></a>' +
    '<i class="iconfont icon-love"></i>' +
    '<a href="https://github.com/fluid-dev/hexo-theme-fluid" target="_blank" rel="nofollow noopener"><span>Fluid</span></a>',
  copyright: '© 2026 墨水记忆 · Powered by Vite & Vue 3',
  icp: '',
  police: '',
}

const about = {
  avatar: '/img/avatar.png',
  name: '墨水记忆',
  intro: 'An elegant theme for Hexo · Vue 3 Edition',
  icons: [
    {
      id: 'social-github',
      type: 'GitHub',
      link: 'https://github.com/fluid-dev/hexo-theme-fluid',
    },
    { id: 'social-mail', type: 'Email', link: 'mailto:hello@playway.dev' },
    { id: 'social-rss', type: 'RSS', link: '/archives/' },
  ],
  content: aboutContent,
}

export function createSeed() {
  return JSON.parse(
    JSON.stringify({ articles, categories, tags, links, settings, about }),
  )
}
