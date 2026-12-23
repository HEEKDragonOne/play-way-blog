<script setup>
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NInput,
  NInputGroup,
  NModal,
  NSpin,
  NSpace,
  NSwitch,
  NTag,
  useDialog,
  useMessage,
} from 'naive-ui'
import { RefreshOutline, TrashOutline } from '@vicons/ionicons5'
import PageHeader from '@/components/PageHeader.vue'
import { blogApi } from '@/api/blog'
import { useContentStore } from '@/stores/content'

const dialog = useDialog()
const message = useMessage()
const content = useContentStore()

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 20, keyword: '', onlyInvalid: false })

// 文件柜开关：与后端默认值保持一致（开启分享、禁止匿名分享）
const sharingEnabled = computed(() => {
  const v = content.settings?.cabinetEnabled
  return v === undefined || v === null || v === '' ? true : v === true || v === 'true' || v === 1
})
const anonymousEnabled = computed(() => {
  const v = content.settings?.cabinetAnonymous
  return v === true || v === 'true' || v === 1
})
const savingSwitch = ref('')

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)
const downloadingFile = ref(false)

async function openContent(row) {
  detailVisible.value = true
  detail.value = null
  detailLoading.value = true
  try {
    detail.value = await blogApi.getCabinetContent(row.id)
  } catch (e) {
    message.error(e.message || '读取内容失败')
    detailVisible.value = false
  } finally {
    detailLoading.value = false
  }
}

async function downloadAdminFile() {
  if (!detail.value) return
  downloadingFile.value = true
  try {
    await blogApi.downloadCabinetFile(detail.value.id, detail.value.title)
    message.success('已开始下载')
  } catch (e) {
    message.error(e.message || '下载失败')
  } finally {
    downloadingFile.value = false
  }
}

async function copyDetailText() {
  try {
    await navigator.clipboard.writeText(detail.value?.text || '')
    message.success('已复制')
  } catch {
    message.warning('复制失败，请手动复制')
  }
}

function toggleSetting(key, value, title, contentText) {
  dialog.warning({
    title,
    content: contentText,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      savingSwitch.value = key
      try {
        // 只提交这一个配置键，不影响其他站点设置
        const result = await content.updateSettings({ [key]: value })
        if (!result.ok) {
          message.error(result.message)
          return
        }
        message.success(value ? '已开启' : '已关闭')
      } finally {
        savingSwitch.value = ''
      }
    },
  })
}

onMounted(() => {
  content.loadSettings()
  loadData()
})

async function loadData() {
  loading.value = true
  try {
    const data = await blogApi.pageCabinet({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword,
      onlyInvalid: query.onlyInvalid ? true : undefined,
    })
    records.value = data.records || []
    total.value = data.total || 0
  } catch (e) {
    message.error(e.message || '加载失败')
  } finally {
    loading.value = false
  }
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

function handleSearch() {
  query.pageNum = 1
  loadData()
}

function statusOf(row) {
  if (row.status === 0) return { label: '已禁用', type: 'error' }
  if (row.expired) return { label: '已过期', type: 'warning' }
  if (row.exhausted) return { label: '已取完', type: 'default' }
  return { label: '可取件', type: 'success' }
}

function formatSize(bytes) {
  if (!bytes || bytes <= 0) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB']
  let value = Number(bytes)
  let index = 0
  while (value >= 1024 && index < units.length - 1) {
    value /= 1024
    index++
  }
  return `${value.toFixed(index === 0 ? 0 : 1)} ${units[index]}`
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : '-'
}

function confirmToggleStatus(row) {
  const disable = row.status !== 0
  dialog.warning({
    title: disable ? '禁用取件' : '恢复取件',
    content: disable
      ? `禁用口令 ${row.code} 后，任何人都无法再通过该口令取件，分享记录与文件会保留，确定继续吗？`
      : `恢复口令 ${row.code} 后，在有效期内且未取完的情况下可继续取件，确定继续吗？`,
    positiveText: disable ? '禁用' : '恢复',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.setCabinetStatus(row.id, disable ? 0 : 1)
        message.success(disable ? '已禁用取件' : '已恢复取件')
        loadData()
      } catch (e) {
        message.error(e.message || '操作失败')
      }
    },
  })
}

function confirmDelete(row) {
  dialog.warning({
    title: '删除分享',
    content: `确定删除口令 ${row.code} 吗？对应文件会一并清理，且不可恢复。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.deleteCabinet(row.id)
        message.success('已删除')
        loadData()
      } catch (e) {
        message.error(e.message || '删除失败')
      }
    },
  })
}

function confirmClearInvalid() {
  dialog.warning({
    title: '清理失效分享',
    content: '将删除所有已过期或已取完的分享记录及其文件，确定继续吗？',
    positiveText: '清理',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        const count = await blogApi.clearInvalidCabinet()
        message.success(`已清理 ${count} 条`)
        loadData()
      } catch (e) {
        message.error(e.message || '清理失败')
      }
    },
  })
}

const columns = [
  { title: '口令', key: 'code', width: 110, render: (row) => h('strong', row.code) },
  {
    title: '标题',
    key: 'title',
    minWidth: 140,
    maxWidth: 260,
    ellipsis: { tooltip: true },
  },
  {
    title: '分享人',
    key: 'nickname',
    width: 140,
    render: (row) => h('div', [
      h('div', row.nickname || '匿名用户'),
      row.userId
        ? h('div', { style: 'font-size: 11px; opacity: 0.6;' }, `ID: ${row.userId}`)
        : null,
    ]),
  },
  {
    title: '类型',
    key: 'contentType',
    width: 80,
    render: (row) => h(NTag, { size: 'small', bordered: false },
      { default: () => (row.contentType === 'FILE' ? '文件' : '文本') }),
  },
  {
    title: '大小',
    key: 'fileSize',
    width: 90,
    render: (row) => formatSize(row.fileSize),
  },
  {
    title: '取件进度',
    key: 'views',
    width: 110,
    render: (row) => `${row.views} / ${row.maxViews ?? '不限'}`,
  },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: (row) => {
      const s = statusOf(row)
      return h(NTag, { size: 'small', type: s.type, bordered: false }, { default: () => s.label })
    },
  },
  {
    title: '有效期至',
    key: 'expireTime',
    width: 150,
    render: (row) => formatTime(row.expireTime) === '-' ? '永久' : formatTime(row.expireTime),
  },
  {
    title: '投递时间',
    key: 'createTime',
    width: 150,
    render: (row) => formatTime(row.createTime),
  },
  {
    title: '操作',
    key: 'actions',
    width: 210,
    render: (row) => h(NSpace, { size: 4 }, {
      default: () => [
        h(NButton, {
          size: 'tiny',
          quaternary: true,
          type: 'primary',
          onClick: () => openContent(row),
        }, { default: () => '查看' }),
        h(NButton, {
          size: 'tiny',
          quaternary: true,
          type: row.status === 0 ? 'success' : 'warning',
          onClick: () => confirmToggleStatus(row),
        }, { default: () => (row.status === 0 ? '启用' : '禁用') }),
        h(NButton, {
          size: 'tiny',
          quaternary: true,
          type: 'error',
          onClick: () => confirmDelete(row),
        }, { icon: () => h(TrashOutline) }),
      ],
    }),
  },
]
</script>

<template>
  <div>
    <PageHeader title="文件柜管理" description="查看凭口令投递的文件与文本，清理失效内容">
      <template #actions>
        <n-button secondary size="small" @click="confirmClearInvalid">清理失效</n-button>
        <n-button quaternary circle size="small" @click="loadData">
          <template #icon><RefreshOutline /></template>
        </n-button>
      </template>
    </PageHeader>

    <n-card class="mt-16" size="small">
      <div class="switch-row mb-16">
        <div class="switch-item">
          <span class="switch-label">开启分享</span>
          <n-switch
            :value="sharingEnabled"
            :loading="savingSwitch === 'cabinetEnabled'"
            @update:value="(v) => toggleSetting('cabinetEnabled', v, v ? '开启文件柜分享' : '关闭文件柜分享', v ? '开启后前台用户可寄件；关闭后仅保留口令取件。' : '关闭后前台禁止寄件，已有分享仍可凭口令取件。')"
          />
          <span class="switch-hint">{{ sharingEnabled ? '前台可寄件' : '已暂停寄件' }}</span>
        </div>
        <div class="switch-item">
          <span class="switch-label">允许匿名分享</span>
          <n-switch
            :value="anonymousEnabled"
            :disabled="!sharingEnabled"
            :loading="savingSwitch === 'cabinetAnonymous'"
            @update:value="(v) => toggleSetting('cabinetAnonymous', v, v ? '允许匿名分享' : '禁止匿名分享', v ? '开启后未登录游客也可寄件，分享人记为匿名用户。' : '关闭后未登录用户需先登录才能寄件。')"
          />
          <span class="switch-hint">{{ anonymousEnabled ? '游客可寄件' : '需登录后寄件' }}</span>
        </div>
      </div>

      <n-space align="center" :wrap="true" class="mb-16">
        <n-input-group>
          <n-input
            v-model:value="query.keyword"
            placeholder="按口令、标题或分享人搜索"
            clearable
            style="width: 240px"
            @keyup.enter="handleSearch"
          />
          <n-button type="primary" @click="handleSearch">搜索</n-button>
        </n-input-group>
        <n-space align="center" size="small">
          <span class="filter-label">只看失效/停用</span>
          <n-switch v-model:value="query.onlyInvalid" @update:value="handleSearch" />
        </n-space>
      </n-space>

      <n-data-table
        :columns="columns"
        :data="records"
        :loading="loading"
        :bordered="false"
        :single-line="false"
        :row-key="(row) => row.id"
        size="small"
      />

      <div class="pagination-wrap">
        <n-pagination
          v-model:page="query.pageNum"
          :page-count="Math.max(1, Math.ceil(total / query.pageSize))"
          :page-size="query.pageSize"
          :page-sizes="[10, 20, 50]"
          show-size-picker
          @update:page="handlePageChange"
          @update:page-size="handlePageSizeChange"
        />
      </div>
    </n-card>

    <n-modal
      v-model:show="detailVisible"
      preset="card"
      :title="detail ? `查看分享内容 · ${detail.code}` : '查看分享内容'"
      style="width: 640px; max-width: 92vw"
    >
      <n-spin :show="detailLoading">
        <template v-if="detail">
          <div class="detail-meta">
            <span>{{ detail.title }}</span>
            <span>{{ detail.contentType === 'FILE' ? '文件' : '文本' }}</span>
            <span>{{ formatSize(detail.fileSize) }}</span>
          </div>
          <template v-if="detail.contentType === 'TEXT'">
            <div class="detail-text">{{ detail.text || '（空内容）' }}</div>
            <div class="detail-actions">
              <n-button size="small" type="primary" @click="copyDetailText">复制内容</n-button>
            </div>
          </template>
          <div v-else class="detail-file">
            <p>附件类型：{{ detail.mimeType || '未知' }}</p>
            <p>管理员下载不消耗取件次数。</p>
            <n-button size="small" type="primary" :loading="downloadingFile" @click="downloadAdminFile">
              下载文件
            </n-button>
          </div>
        </template>
      </n-spin>
    </n-modal>
  </div>
</template>

<style scoped>
.mt-16 {
  margin-top: 16px;
}
.mb-16 {
  margin-bottom: 16px;
}
.filter-label {
  font-size: 13px;
  color: var(--text-3);
}
.switch-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px 28px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--line-color, #eee);
}
.switch-item {
  display: flex;
  align-items: center;
  gap: 10px;
}
.switch-label {
  font-size: 13px;
  font-weight: 600;
}
.switch-hint {
  font-size: 12px;
  color: var(--text-3);
}
.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
.detail-meta {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 12px;
  font-size: 13px;
  opacity: 0.75;
}
.detail-text {
  max-height: 50vh;
  overflow: auto;
  padding: 12px;
  border-radius: 6px;
  background: rgba(127, 127, 127, 0.08);
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 0.9rem;
  line-height: 1.7;
}
.detail-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}
.detail-file {
  padding: 8px 0;
  font-size: 0.9rem;
  line-height: 1.8;
}
</style>
