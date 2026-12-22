<script setup>
import { computed, h, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { NButton, NCard, NDataTable, NIcon, NTag } from 'naive-ui'
import {
  DocumentTextOutline,
  FolderOpenOutline,
  PricetagsOutline,
  CheckmarkDoneOutline,
  CreateOutline,
  LinkOutline,
  PersonOutline,
  SettingsOutline,
  ArrowForwardOutline,
} from '@vicons/ionicons5'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart, PieChart } from 'echarts/charts'
import {
  GridComponent,
  LegendComponent,
  TooltipComponent,
} from 'echarts/components'
import VChart from 'vue-echarts'
import dayjs from 'dayjs'
import PageHeader from '@/components/PageHeader.vue'
import StatCard from '@/components/StatCard.vue'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'
import { useContentStore } from '@/stores/content'

use([CanvasRenderer, LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent])

const router = useRouter()
const app = useAppStore()
const auth = useAuthStore()
const content = useContentStore()

onMounted(() => {
  // 仪表盘展示文章/分类/标签/设置概览，仅加载这四类数据
  Promise.all([
    content.loadArticles(),
    content.loadCategories(),
    content.loadTags(),
    content.loadSettings(),
  ])
})

const greeting = computed(() => {
  const hour = dayjs().hour()
  if (hour < 6) return '夜深了'
  if (hour < 9) return '早上好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const today = dayjs().format('YYYY年M月D日 dddd')

const publishedRate = computed(() => {
  if (!content.articles.length) return 0
  return Math.round((content.publishedArticles.length / content.articles.length) * 100)
})

const monthSeries = computed(() => {
  const latest = content.articles
    .map((article) => dayjs(article.date))
    .sort((a, b) => b.valueOf() - a.valueOf())[0] || dayjs()
  const months = Array.from({ length: 6 }, (_, index) =>
    latest.subtract(5 - index, 'month'),
  )
  return {
    labels: months.map((month) => month.format('M月')),
    values: months.map(
      (month) =>
        content.articles.filter(
          (article) =>
            dayjs(article.date).format('YYYY-MM') === month.format('YYYY-MM'),
        ).length,
    ),
  }
})

const categoryStats = computed(() =>
  content.categories
    .filter((item) => !item.parentId)
    .map((item) => ({ name: item.name, value: content.articleCountByCategory(item.id) })),
)

const chartTextColor = computed(() => (app.dark ? '#c5cfdb' : '#5b6675'))
const chartSplitColor = computed(() =>
  app.dark ? 'rgba(255,255,255,0.08)' : 'rgba(47,65,84,0.08)',
)

const trendOption = computed(() => ({
  backgroundColor: 'transparent',
  tooltip: { trigger: 'axis' },
  grid: { left: 12, right: 18, top: 28, bottom: 8, containLabel: true },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: monthSeries.value.labels,
    axisLine: { lineStyle: { color: chartSplitColor.value } },
    axisTick: { show: false },
    axisLabel: { color: chartTextColor.value },
  },
  yAxis: {
    type: 'value',
    minInterval: 1,
    axisLabel: { color: chartTextColor.value },
    splitLine: { lineStyle: { color: chartSplitColor.value } },
  },
  series: [
    {
      name: '发布文章',
      type: 'line',
      smooth: true,
      symbolSize: 7,
      data: monthSeries.value.values,
      itemStyle: { color: '#30a9de' },
      lineStyle: { width: 3, color: '#30a9de' },
      areaStyle: {
        color: {
          type: 'linear',
          x: 0,
          y: 0,
          x2: 0,
          y2: 1,
          colorStops: [
            { offset: 0, color: 'rgba(48,169,222,0.35)' },
            { offset: 1, color: 'rgba(48,169,222,0.02)' },
          ],
        },
      },
    },
  ],
}))

const categoryOption = computed(() => ({
  backgroundColor: 'transparent',
  tooltip: { trigger: 'item' },
  legend: {
    bottom: 0,
    icon: 'circle',
    textStyle: { color: chartTextColor.value },
  },
  color: ['#30a9de', '#6ed0f0', '#8b7cf6', '#f2a65a', '#5cc9a7', '#e8788a'],
  series: [
    {
      name: '文章分类',
      type: 'pie',
      radius: ['52%', '74%'],
      center: ['50%', '44%'],
      avoidLabelOverlap: true,
      itemStyle: { borderWidth: 3, borderColor: app.dark ? '#1b2430' : '#fff' },
      label: { show: false },
      emphasis: { label: { show: true, fontSize: 14, fontWeight: 600 } },
      data: categoryStats.value,
    },
  ],
}))

const recentArticles = computed(() => content.sortedArticles.slice(0, 5))

const recentColumns = [
  {
    title: '文章',
    key: 'title',
    render: (row) =>
      h('div', null, [
        h('div', { class: 'table-title' }, row.title),
        h('div', { class: 'table-subtitle' }, row.excerpt),
      ]),
  },
  {
    title: '分类',
    key: 'category',
    width: 140,
    render: (row) => content.categoryPath(row.categoryIds) || '未分类',
  },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: (row) =>
      h(
        NTag,
        { size: 'small', type: row.status === 'published' ? 'success' : 'warning', bordered: false },
        { default: () => (row.status === 'published' ? '已发布' : '草稿') },
      ),
  },
  {
    title: '日期',
    key: 'date',
    width: 120,
    render: (row) => dayjs(row.date).format('MM-DD'),
  },
  {
    title: '',
    key: 'actions',
    width: 70,
    render: (row) =>
      h(
        NButton,
        { size: 'tiny', quaternary: true, type: 'primary', onClick: () => router.push(`/articles/${row.id}/edit`) },
        { default: () => '编辑' },
      ),
  },
]

const quickActions = [
  { label: '新建文章', icon: CreateOutline, action: () => router.push('/articles/new') },
  { label: '编辑关于页', icon: PersonOutline, action: () => router.push('/about') },
  { label: '管理友链', icon: LinkOutline, action: () => router.push('/links') },
  { label: '站点设置', icon: SettingsOutline, action: () => router.push('/settings') },
]
</script>

<template>
  <div class="page">
    <PageHeader title="仪表盘" description="内容与站点状态总览">
      <template #actions>
        <n-button type="primary" @click="router.push('/articles/new')">
          <template #icon>
            <n-icon :component="CreateOutline" />
          </template>
          写文章
        </n-button>
      </template>
    </PageHeader>

    <n-card :bordered="false" class="welcome-card">
      <div class="welcome-deco deco-a"></div>
      <div class="welcome-deco deco-b"></div>
      <div class="welcome-inner">
        <div class="welcome-copy">
          <span class="welcome-badge">DASHBOARD</span>
          <h2>{{ greeting }}，{{ auth.user?.name || '管理员' }}</h2>
          <p>{{ today }} · 今天也来记录一点新东西吧。</p>
        </div>
        <div class="welcome-meta">
          <div class="welcome-stat">
            <span>已发布</span>
            <strong>{{ content.publishedArticles.length }}</strong>
          </div>
          <div class="welcome-stat">
            <span>草稿</span>
            <strong>{{ content.draftArticles.length }}</strong>
          </div>
          <n-button class="welcome-action" @click="router.push('/articles')">
            查看文章
            <template #icon>
              <n-icon :component="ArrowForwardOutline" />
            </template>
          </n-button>
        </div>
      </div>
    </n-card>

    <div class="stat-grid">
      <StatCard label="文章总数" :value="content.articles.length" hint="包含草稿" :icon="DocumentTextOutline" color="#30a9de" />
      <StatCard label="已发布" :value="content.publishedArticles.length" :hint="`发布率 ${publishedRate}%`" :icon="CheckmarkDoneOutline" color="#5cc9a7" />
      <StatCard label="分类" :value="content.categories.length" hint="支持多级分类" :icon="FolderOpenOutline" color="#f2a65a" />
      <StatCard label="标签" :value="content.tags.length" hint="文章关键词" :icon="PricetagsOutline" color="#8b7cf6" />
    </div>

    <div class="chart-grid">
      <n-card title="发布趋势" :bordered="false" class="page-card">
        <div class="chart-box">
          <VChart :option="trendOption" autoresize />
        </div>
      </n-card>
      <n-card title="分类占比" :bordered="false" class="page-card">
        <div class="chart-box">
          <VChart :option="categoryOption" autoresize />
        </div>
      </n-card>
    </div>

    <div class="bottom-grid">
      <n-card title="最近文章" :bordered="false" class="page-card">
        <n-data-table
          :columns="recentColumns"
          :data="recentArticles"
          :bordered="false"
          size="small"
          :row-key="(row) => row.id"
        />
      </n-card>
      <n-card title="快捷操作" :bordered="false" class="page-card">
        <div class="quick-list">
          <button v-for="item in quickActions" :key="item.label" class="quick-item" @click="item.action">
            <n-icon :component="item.icon" :size="18" />
            <span>{{ item.label }}</span>
            <n-icon :component="ArrowForwardOutline" :size="14" class="quick-arrow" />
          </button>
        </div>
      </n-card>
    </div>
  </div>
</template>

<style scoped>
.welcome-card {
  border-radius: var(--radius-lg) !important;
  background: linear-gradient(120deg, #26384a 0%, #315d78 55%, #2f88a8 100%);
  color: #fff;
  overflow: hidden;
  position: relative;
  border: none !important;
  box-shadow: var(--shadow-md) !important;
}

.welcome-deco {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}

.deco-a {
  right: -70px;
  top: -110px;
  width: 300px;
  height: 300px;
  background: radial-gradient(circle, rgba(110, 208, 240, 0.32), transparent 65%);
}

.deco-b {
  right: 26%;
  bottom: -140px;
  width: 240px;
  height: 240px;
  background: radial-gradient(circle, rgba(139, 124, 246, 0.18), transparent 68%);
}

.welcome-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  position: relative;
  z-index: 1;
}

.welcome-badge {
  display: inline-block;
  font-size: 9.5px;
  letter-spacing: 2px;
  font-weight: 700;
  color: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.28);
  border-radius: 20px;
  padding: 3px 10px;
  margin-bottom: 12px;
}

.welcome-inner h2 {
  margin: 0;
  font-size: 23px;
  font-weight: 650;
  letter-spacing: 0.3px;
}

.welcome-inner p {
  margin: 9px 0 0;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.68);
}

.welcome-meta {
  display: flex;
  align-items: center;
  gap: 30px;
}

.welcome-stat span {
  display: block;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.6);
}

.welcome-stat strong {
  display: block;
  margin-top: 2px;
  font-size: 26px;
  font-weight: 650;
  font-variant-numeric: tabular-nums;
}

.welcome-action {
  background: rgba(255, 255, 255, 0.14);
  border: 1px solid rgba(255, 255, 255, 0.26);
  color: #fff;
  backdrop-filter: blur(6px);
}

.welcome-action:hover {
  background: rgba(255, 255, 255, 0.24);
  color: #fff;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.chart-grid {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 16px;
}

.bottom-grid {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 16px;
}

/* 图表卡片标题更精致 */
.chart-grid :deep(.n-card-header__main),
.bottom-grid :deep(.n-card-header__main) {
  font-weight: 600;
  font-size: 14.5px;
}

.quick-list {
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.quick-item {
  display: flex;
  align-items: center;
  gap: 11px;
  width: 100%;
  padding: 11px 14px;
  border: 1px solid var(--border);
  border-radius: 9px;
  background: var(--bg-subtle);
  color: var(--text-2);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.quick-item:hover {
  border-color: var(--brand);
  color: var(--brand);
  background: var(--brand-soft);
  transform: translateX(3px);
}

.quick-arrow {
  margin-left: auto;
  opacity: 0.45;
}

@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .chart-grid,
  .bottom-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .welcome-inner {
    flex-direction: column;
    align-items: flex-start;
  }

  .welcome-meta {
    gap: 20px;
  }
}
</style>
