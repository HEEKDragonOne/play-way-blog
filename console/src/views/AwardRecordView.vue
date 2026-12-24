<script setup>
import { h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NDatePicker,
  NInput,
  NPagination,
  NSelect,
  NSpace,
  NTag,
  NTooltip,
  useDialog,
  useMessage,
} from 'naive-ui'
import { RefreshOutline, SearchOutline } from '@vicons/ionicons5'
import PageHeader from '@/components/PageHeader.vue'
import { blogApi } from '@/api/blog'

const dialog = useDialog()
const message = useMessage()

const STATUS_OPTIONS = [
  { label: '全部状态', value: null },
  { label: '已中奖（待发放）', value: 0 },
  { label: '已发放', value: 1 },
  { label: '发放失败', value: 2 },
  { label: '已补发', value: 3 },
]

const STATUS_META = {
  0: { label: '已中奖（待发放）', type: 'warning' },
  1: { label: '已发放', type: 'success' },
  2: { label: '发放失败', type: 'error' },
  3: { label: '已补发', type: 'info' },
}

const query = reactive({
  poolKeyword: '',
  sourceCode: '',
  ruleCode: '',
  goodsCode: '',
  userId: '',
  sendStatus: null,
  timeRange: null,
  pageNum: 1,
  pageSize: 20,
})

const loading = ref(false)
const records = ref([])
const total = ref(0)

function fromDateTime(timestamp) {
  if (!timestamp) return null
  const d = new Date(timestamp)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 19) : '-'
}

function cellText(value, maxWidth = 200) {
  const text = value == null || value === '' ? '-' : String(value)
  return h('div', {
    title: text,
    style: `max-width:${maxWidth}px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;`,
  }, text)
}

async function loadData() {
  loading.value = true
  try {
    const [startTime, endTime] = query.timeRange || []
    const data = await blogApi.listAwardRecords({
      poolKeyword: query.poolKeyword?.trim() || undefined,
      sourceCode: query.sourceCode?.trim() || undefined,
      ruleCode: query.ruleCode?.trim() || undefined,
      goodsCode: query.goodsCode?.trim() || undefined,
      userId: query.userId?.trim() || undefined,
      sendStatus: query.sendStatus,
      startTime: fromDateTime(startTime),
      endTime: fromDateTime(endTime),
      pageNum: query.pageNum,
      pageSize: query.pageSize,
    })
    records.value = data?.records || []
    total.value = data?.total || 0
  } catch (e) {
    message.error(e.message || '加载发奖记录失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  loadData()
}

function handleReset() {
  query.poolKeyword = ''
  query.sourceCode = ''
  query.ruleCode = ''
  query.goodsCode = ''
  query.userId = ''
  query.sendStatus = null
  query.timeRange = null
  query.pageNum = 1
  loadData()
}

function handlePageChange(page) {
  query.pageNum = page
  loadData()
}

function handlePageSizeChange(pageSize) {
  query.pageSize = pageSize
  query.pageNum = 1
  loadData()
}

function confirmResend(row) {
  dialog.warning({
    title: '补发奖品',
    content: `确定补发记录 #${row.id}「${row.prizeName || row.goodsCode}」给用户 ${row.userId} 吗？将重新扣减对应规则库存。`,
    positiveText: '补发',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.resendAwardRecord(row.id)
        message.success('已补发')
        await loadData()
      } catch (e) {
        message.error(e.message || '补发失败')
      }
    },
  })
}

function confirmRollback(row) {
  dialog.warning({
    title: '回滚发奖记录',
    content: `确定回滚记录 #${row.id}「${row.prizeName || row.goodsCode}」吗？将置为发放失败并补回库存（仅待发放记录可回滚）。`,
    positiveText: '回滚',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.rollbackAwardRecord(row.id)
        message.success('已回滚')
        await loadData()
      } catch (e) {
        message.error(e.message || '回滚失败')
      }
    },
  })
}

const columns = [
  { title: 'ID', key: 'id' },
  {
    title: '来源编码',
    key: 'sourceCode',
    render: (row) => row.sourceCode
      ? h(NTag, {
          size: 'small',
          bordered: false,
          type: row.sourceCode === 'AWARD' ? 'default' : 'info',
        }, { default: () => row.sourceCode })
      : '-',
  },
  {
    title: '奖池编码',
    key: 'poolCode',
    render: (row) => cellText(row.poolCode, 220),
  },
  {
    title: '规则编码',
    key: 'ruleCode',
    render: (row) => cellText(row.ruleCode, 220),
  },
  {
    title: '奖品',
    key: 'prizeName',
    render: (row) => h('div', null, [
      h('span', { style: 'font-weight:600;' }, cellText(row.prizeName || row.goodsCode || '-', 220)),
      h('span', { style: 'margin-left:8px;color:var(--text-3);font-size:12px;' },
        `${row.prizeType || ''}${row.prizeValue ? ` × ${row.prizeValue}` : ''}`),
    ]),
  },
  {
    title: '用户 ID',
    key: 'userId',
    render: (row) => cellText(row.userId, 220),
  },
  {
    title: '发放状态',
    key: 'sendStatus',
    render: (row) => {
      const meta = STATUS_META[row.sendStatus] || { label: '-', type: 'default' }
      return h(NTag, { size: 'small', bordered: false, type: meta.type }, { default: () => meta.label })
    },
  },
  {
    title: '发奖时间',
    key: 'sendTime',
    render: (row) => formatTime(row.sendTime || row.createTime),
  },
  {
    title: '创建时间',
    key: 'createTime',
    render: (row) => formatTime(row.createTime),
  },
  {
    title: '操作',
    key: 'actions',
    render: (row) => h(NSpace, { size: 4 }, {
      default: () => row.sendStatus === 2
        ? [h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => confirmResend(row) },
            { default: () => '补发' })]
        : row.sendStatus === 0
          ? [h(NButton, { size: 'tiny', quaternary: true, type: 'error', onClick: () => confirmRollback(row) },
              { default: () => '回滚' })]
          : [h('span', { style: 'font-size:12px;color:var(--text-3);' }, '-')],
    }),
  },
]

onMounted(loadData)
</script>

<template>
  <div class="page">
    <PageHeader title="发奖记录" description="按业务、来源与奖池/规则编码查看各组件触发的奖品发放记录，支持失败记录补发与待发放记录回滚" />

    <n-card :bordered="false" class="page-card">
      <div class="toolbar">
        <n-input v-model:value="query.poolKeyword" placeholder="奖池名称 / 编码" clearable style="width: 180px" />
        <n-input v-model:value="query.sourceCode" placeholder="来源编码" clearable style="width: 140px" />
        <n-input v-model:value="query.ruleCode" placeholder="规则编码" clearable style="width: 140px" />
        <n-input v-model:value="query.goodsCode" placeholder="奖品编码" clearable style="width: 140px" />
        <n-input v-model:value="query.userId" placeholder="用户 ID" clearable style="width: 140px" />
        <n-select v-model:value="query.sendStatus" :options="STATUS_OPTIONS" style="width: 160px" />
        <n-date-picker
          v-model:value="query.timeRange"
          type="datetimerange"
          clearable
          style="width: 340px"
        />
        <n-button type="primary" @click="handleSearch">
          <template #icon>
            <n-icon :component="SearchOutline" />
          </template>
          查询
        </n-button>
        <n-button @click="handleReset">重置</n-button>
        <n-tooltip trigger="hover">
          <template #trigger>
            <n-button quaternary circle @click="loadData">
              <template #icon>
                <n-icon :component="RefreshOutline" />
              </template>
            </n-button>
          </template>
          刷新列表
        </n-tooltip>
      </div>

      <n-data-table
        :columns="columns"
        :data="records"
        :loading="loading"
        :row-key="(row) => row.id"
        :bordered="false"
        :single-line="false"
      />

      <div class="pagination-wrap">
        <n-pagination
          v-model:page="query.pageNum"
          :page-count="Math.max(1, Math.ceil(total / query.pageSize))"
          :page-size="query.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          show-size-picker
          @update:page="handlePageChange"
          @update:page-size="handlePageSizeChange"
        />
      </div>
    </n-card>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
