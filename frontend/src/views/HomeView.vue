<template>
  <PageLayout
    :title="site.slogan"
    :banner="banners.home"
    :height="bannerHeights.home"
    :mask-alpha="bannerMaskAlpha"
    :sidebar-enabled="sidebarEnabled"
  >
    <h1 style="display: none">{{ site.title }}</h1>
    <ArticleCard v-for="article in pageArticles" :key="article.ltUuid" :article="article" />
    <Pagination
      :total-pages="totalPages"
      :current-page="currentPage"
      base-path="/"
    />
    <template #sidebar>
      <HomeSidebar :config="homeSidebar" />
    </template>
  </PageLayout>
</template>

<script setup>
import { computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import PageLayout from '@/components/PageLayout.vue'
import ArticleCard from '@/components/ArticleCard.vue'
import Pagination from '@/components/Pagination.vue'
import HomeSidebar from '@/components/HomeSidebar.vue'
import { sortedArticles } from '@/data'
import {
  site,
  banners,
  bannerHeights,
  bannerMaskAlpha,
  indexPage,
  homeSidebar,
} from '@/config/site'
import { usePageMeta } from '@/composables/usePageMeta'
import { useBlogStore } from '@/stores/blog'

usePageMeta('', site.description)

const route = useRoute()
const blog = useBlogStore()

// 博主卡片展示的头像/昵称/社交图标来自关于页配置（pageKey=about）。
// 关于页数据默认只在进入 /about/ 时加载，首页侧栏开启时需按需拉取一次，
// loadAbout 内部幂等，进入关于页不会重复请求。
watch(
  () => homeSidebar.profileEnabled,
  (enabled) => {
    if (enabled) blog.loadAbout()
  },
  { immediate: true },
)

/** 所有模块都关闭时，正文恢复通栏布局，不留空白侧栏 */
const sidebarEnabled = computed(() =>
  homeSidebar.profileEnabled ||
  (homeSidebar.noticeEnabled && !!homeSidebar.noticeText) ||
  homeSidebar.latestEnabled ||
  homeSidebar.statsEnabled,
)

// 「网站资讯」由后端聚合计算，仅在该模块开启时按需拉取一次（loadStats 幂等）
watch(
  () => homeSidebar.statsEnabled,
  (enabled) => {
    if (enabled) blog.loadStats()
  },
  { immediate: true },
)

const totalPages = computed(() => Math.max(1, Math.ceil(sortedArticles.length / indexPage.perPage)))

const currentPage = computed(() => {
  const page = Number.parseInt(route.query.page, 10) || 1
  return Math.min(Math.max(page, 1), totalPages.value)
})

const pageArticles = computed(() => {
  const start = (currentPage.value - 1) * indexPage.perPage
  return sortedArticles.slice(start, start + indexPage.perPage)
})
</script>
