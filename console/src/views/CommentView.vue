<script setup>
import { computed, h, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NIcon,
  NInput,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
  NTooltip,
  useDialog,
  useMessage,
} from 'naive-ui'
import { ChatbubbleEllipsesOutline, RefreshOutline } from '@vicons/ionicons5'
import PageHeader from '@/components/PageHeader.vue'
import { blogApi } from '@/api/blog'
import { useContentStore } from '@/stores/content'

const content = useContentStore()
const dialog = useDialog()
const message = useMessage()

const STATUS_OPTIONS = [
  { label: '待审核', value: 0 },
  { label: '已通过', value: 1 },
  { label: '已拒绝', value: 2 },
]

const STATUS_META = {
  0: { text: '待审核', type: 'warning' },
  1: { text: '已通过', type: 'success' },
  2: { text: '已拒绝', type: 'error' },
}

// 审核来源：自动 / 人工 / 待审核
const REVIEW_SOURCE_META = {
  AUTO: { text: '自动', type: 'info' },
  MANUAL: { text: '人工', type: 'success' },
  PENDING: { text: '待审核', type: 'default' },
}

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, status: null, keyword: '' })

// 评论自动审核开关（从站点设置迁移至此，与审核操作集中在一处）
const autoModerate = computed(() => {
  const v = content.settings?.commentAutoModerate
  return v === true || v === 'true' || v === 1
})
const savingAutoModerate = ref(false)
function toggleAutoModerate(value) {
  // 先弹窗确认，防止误触；开关为受控模式，取消时会自动回弹到原状态
  dialog.warning({
    title: value ? '开启评论自动审核' : '关闭评论自动审核',
    content: value
      ? '开启后由智能判定评论，确定开启吗？'
      : '关闭后新评论需人工审核，确定关闭吗？',
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      savingAutoModerate.value = true
      try {
        // 只提交这一个配置键，后端按 key 逐项更新，不影响其他设置
        const result = await content.updateSettings({ commentAutoModerate: value })
        if (!result.ok) {
          message.error(result.message)
          return
        }
        message.success(value ? '已开启评论自动审核' : '已关闭评论自动审核')
      } finally {
        savingAutoModerate.value = false
      }
    },
  })
}

const pagination = computed(() => ({
  page: query.pageNum,
  pageSize: query.pageSize,
  itemCount: total.value,
  showSizePicker: true,
  pageSizes: [10, 20, 50],
  prefix: ({ itemCount }) => `共 ${itemCount} 条`,
}))

const articleTitles = computed(() => {
  const map = new Map()
  for (const article of content.articles) {
    if (article.dbId !== undefined && article.dbId !== null) {
      map.set(String(article.dbId), article.title)
    }
  }
  return map
})

function articleTitle(articleId) {
  return articleTitles.value.get(String(articleId)) || `文章 #${articleId}`
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}

// 把入库的审核理由（面向排查的技术文本）翻译成运营一眼能看懂的人话
// 解析失败时原样返回，保证不丢信息
function humanizeReviewReason(raw) {
  if (!raw) return '-'
  const text = String(raw)

  // 人工审核：管理员 <用户名> 人工通过/拒绝
  const manual = text.match(/^管理员\s+(.+?)\s+人工(通过|拒绝)$/)
  if (manual) {
    return `${manual[1]} 手动${manual[2]}`
  }
  // 历史回填
  if (text === '历史评论，审核来源未记录') {
    return '早期评论，未记录审核方式'
  }

  // 自动审核：Laya <判定>(<明细>)；<敏感词>；<最终>
  if (!text.startsWith('Laya ')) return text

  // 提取敏感词命中：命中敏感词[xxx]
  const hit = text.match(/命中敏感词\[([^\]]+)\]/)
  const hitWord = hit ? hit[1] : null

  // 提取三分类风险分数（兼容 1.0E-4 科学计数法）
  const pick = (name) => {
    const m = text.match(new RegExp(name + '=([0-9.E+-]+)'))
    return m ? Number(m[1]) : 0
  }
  const general = pick('general')
  const ad = pick('ad')
  const fraud = pick('fraud')

  // 最终判定以文本末尾为准：自动放行 / 转人工 / 拒绝
  const finalAction = text.includes('自动放行') ? '自动通过'
    : text.includes('转人工') ? '转人工复核'
    : text.includes('拒绝') ? '自动拒绝'
    : '自动处理'

  // Laya 直接拒绝：指出命中的最高风险类型
  if (text.includes('Laya 拒绝')) {
    const risks = [
      { label: '违规内容', value: general },
      { label: '广告引流', value: ad },
      { label: '诈骗风险', value: fraud },
    ]
    const top = risks.sort((a, b) => b.value - a.value)[0]
    const pct = Number.isFinite(top.value) ? Math.round(top.value * 100) : 0
    return pct > 0
      ? `识别到${top.label}风险（${pct}%），${finalAction}`
      : `内容风险较高，${finalAction}`
  }

  // 命中敏感词：突出词本身
  if (hitWord) {
    return `命中敏感词「${hitWord}」，${finalAction}`
  }

  // 需人工（如服务不可用）
  if (text.includes('Laya 需人工')) {
    return `自动审核无法判定，${finalAction}`
  }

  // Laya 通过且未命中
  return `内容正常，${finalAction}`
}

async function load() {
  loading.value = true
  try {
    const data = await blogApi.pageComments({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      status: query.status,
      keyword: query.keyword || undefined,
    })
    records.value = data.records || []
    total.value = data.total || 0
  } catch (error) {
    message.error(`评论加载失败：${error.message}`)
  } finally {
    loading.value = false
  }
}

function handlePageChange(page) {
  query.pageNum = page
  load()
}

function handlePageSizeChange(pageSize) {
  query.pageSize = pageSize
  query.pageNum = 1
  load()
}

function handleSearch() {
  query.pageNum = 1
  load()
}

async function changeStatus(row, status) {
  try {
    await blogApi.updateCommentStatus(row.id, status)
    message.success(status === 1 ? '评论已通过' : '评论已拒绝')
    load()
  } catch (error) {
    message.error(error.message)
  }
}

function confirmDelete(row) {
  dialog.warning({
    title: '删除评论',
    content: `确定删除「${row.nickname || '匿名'}」的评论吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.deleteComment(row.id)
        message.success('评论已删除')
        load()
      } catch (error) {
        message.error(error.message)
      }
    },
  })
}

const columns = [
  {
    title: '评论者',
    key: 'nickname',
    width: 180,
    render: (row) =>
      h(NSpace, { size: 6, align: 'center' }, {
        default: () => [
          h(NIcon, { component: ChatbubbleEllipsesOutline, size: 16, color: '#5b8ff9' }),
          h('span', row.nickname || '匿名'),
        ],
      }),
  },
  { title: '邮箱', key: 'email', width: 200, ellipsis: { tooltip: true } },
  {
    title: '评论内容',
    key: 'content',
    ellipsis: { tooltip: true },
  },
  {
    title: '所属文章',
    key: 'articleId',
    width: 220,
    ellipsis: { tooltip: true },
    render: (row) => articleTitle(row.articleId),
  },
  {
    title: '状态',
    key: 'status',
    width: 100,
    render: (row) => {
      const meta = STATUS_META[row.status] || STATUS_META[0]
      return h(NTag, { size: 'small', bordered: false, type: meta.type }, {
        default: () => meta.text,
      })
    },
  },
  {
    title: '审核方',
    key: 'reviewSource',
    width: 100,
    render: (row) => {
      const meta = REVIEW_SOURCE_META[row.reviewSource] || REVIEW_SOURCE_META.PENDING
      return h(NTag, { size: 'small', bordered: false, type: meta.type }, {
        default: () => meta.text,
      })
    },
  },
  {
    title: '审核理由',
    key: 'reviewReason',
    minWidth: 220,
    render: (row) => {
      if (!row.reviewReason) return '-'
      const human = humanizeReviewReason(row.reviewReason)
      return h(NTooltip, { placement: 'top' }, {
        trigger: () => h('span', { style: 'cursor: help' }, human),
        default: () => h('div', { style: 'max-width: 360px' }, [
          h('div', { style: 'font-weight: 500; margin-bottom: 6px' }, human),
          h('div', { style: 'font-size: 12px; opacity: .75; word-break: break-all' },
            `原始记录：${row.reviewReason}`),
        ]),
      })
    },
  },
  {
    title: '评论时间',
    key: 'createTime',
    width: 180,
    render: (row) => formatTime(row.createTime),
  },
  {
    title: '操作',
    key: 'actions',
    width: 190,
    render: (row) =>
      h(NSpace, { size: 4 }, {
        default: () => [
          h(
            NButton,
            {
              size: 'tiny',
              quaternary: true,
              type: 'success',
              disabled: row.status === 1,
              onClick: () => changeStatus(row, 1),
            },
            { default: () => '通过' },
          ),
          h(
            NButton,
            {
              size: 'tiny',
              quaternary: true,
              type: 'warning',
              disabled: row.status === 2,
              onClick: () => changeStatus(row, 2),
            },
            { default: () => '拒绝' },
          ),
          h(
            NButton,
            { size: 'tiny', quaternary: true, type: 'error', onClick: () => confirmDelete(row) },
            { default: () => '删除' },
          ),
        ],
      }),
  },
]

load()
// 文章标题映射依赖文章数据
content.loadArticles()
// 自动审核开关依赖设置数据
content.loadSettings()
</script>

<template>
  <div class="page">
    <PageHeader title="评论管理" description="审核、删除博客文章评论，审核通过后前台才会展示">
      <template #actions>
        <n-button secondary @click="load">
          <template #icon>
            <n-icon :component="RefreshOutline" />
          </template>
          刷新
        </n-button>
      </template>
    </PageHeader>

    <n-card :bordered="false" class="page-card" style="margin-bottom: 16px">
      <n-space align="center" :size="16">
        <span style="font-weight: 500">评论自动审核</span>
        <n-switch
          :value="autoModerate"
          :loading="savingAutoModerate"
          @update:value="toggleAutoModerate"
        />
        <span style="color: var(--n-text-color-3); font-size: 13px">
          开启后由智能判定评论
        </span>
      </n-space>
    </n-card>

    <n-card :bordered="false" class="page-card">
      <n-space :size="12" style="margin-bottom: 16px">
        <n-select
          v-model:value="query.status"
          :options="STATUS_OPTIONS"
          placeholder="全部状态"
          clearable
          style="width: 160px"
          @update:value="handleSearch"
        />
        <n-input
          v-model:value="query.keyword"
          placeholder="搜索昵称或评论内容"
          clearable
          style="width: 260px"
          @keyup.enter="handleSearch"
        />
        <n-button type="primary" @click="handleSearch">查询</n-button>
      </n-space>

      <n-data-table
        :columns="columns"
        :data="records"
        :loading="loading"
        :row-key="(row) => row.id"
        :bordered="false"
        :single-line="false"
        remote
        :pagination="pagination"
        @update:page="handlePageChange"
        @update:page-size="handlePageSizeChange"
      />
    </n-card>
  </div>
</template>
