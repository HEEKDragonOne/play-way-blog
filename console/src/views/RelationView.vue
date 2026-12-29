<script setup>
import { computed, h, onMounted, reactive, ref } from 'vue'
import { MdEditor } from 'md-editor-v3'
import 'md-editor-v3/lib/style.css'
import {
  NButton,
  NCard,
  NDatePicker,
  NDataTable,
  NDrawer,
  NDrawerContent,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NModal,
  NSelect,
  NSpace,
  NSwitch,
  NTooltip,
  useDialog,
  useMessage,
} from 'naive-ui'
import { AddOutline, CopyOutline, RefreshOutline, SearchOutline } from '@vicons/ionicons5'
import PageHeader from '@/components/PageHeader.vue'
import { useAppStore } from '@/stores/app'
import { blogApi } from '@/api/blog'

const app = useAppStore()
const dialog = useDialog()
const message = useMessage()

const loading = ref(false)
const activities = ref([])
const keyword = ref('')
const statusFilter = ref(null)

const STATUS_OPTIONS = [
  { label: '全部状态', value: null },
  { label: '启用', value: 1 },
  { label: '禁用', value: 0 },
]

function toDateTime(value) {
  if (!value) return null
  const date = new Date(String(value).replace(' ', 'T'))
  return Number.isNaN(date.getTime()) ? null : date.getTime()
}

function fromDateTime(timestamp) {
  if (!timestamp) return null
  const d = new Date(timestamp)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 19) : '-'
}

function cellText(value, maxWidth = 220) {
  const text = value == null || value === '' ? '-' : String(value)
  return h('div', {
    title: text,
    style: `max-width:${maxWidth}px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;`,
  }, text)
}

async function loadData() {
  loading.value = true
  try {
    activities.value = (await blogApi.listRelations({
      keyword: keyword.value?.trim() || undefined,
      status: statusFilter.value ?? undefined,
    })) || []
  } catch (e) {
    message.error(e.message || '加载关联组件失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  loadData()
}

/* ==================== 新建 / 编辑 ==================== */
const modalVisible = ref(false)
const saving = ref(false)
const editing = reactive({ id: null, activityName: '', description: '', timeRange: null, status: 1 })
const isEdit = computed(() => Boolean(editing.id))

function resetForm() {
  Object.assign(editing, { id: null, activityName: '', description: '', timeRange: null, status: 1 })
}

function openCreate() {
  resetForm()
  modalVisible.value = true
}

function openEdit(row) {
  const startTime = toDateTime(row.startTime)
  const endTime = toDateTime(row.endTime)
  Object.assign(editing, {
    id: row.id,
    activityName: row.activityName || '',
    description: row.description || '',
    timeRange: startTime || endTime ? [startTime, endTime] : null,
    status: row.status ?? 1,
  })
  modalVisible.value = true
}

async function save() {
  if (saving.value) return
  if (!editing.activityName.trim()) {
    message.warning('请填写关联组件名称')
    return
  }
  const [startTime, endTime] = editing.timeRange || []
  if (startTime && endTime && startTime >= endTime) {
    message.warning('结束时间必须晚于开始时间')
    return
  }
  const payload = {
    activityName: editing.activityName.trim(),
    description: editing.description?.trim() || null,
    startTime: fromDateTime(startTime),
    endTime: fromDateTime(endTime),
    status: editing.status,
  }
  if (isEdit.value) payload.id = editing.id
  saving.value = true
  try {
    if (isEdit.value) {
      await blogApi.updateRelation(payload)
      message.success('关联组件已更新')
    } else {
      await blogApi.createRelation(payload)
      message.success('创建成功')
    }
    modalVisible.value = false
    await loadData()
  } catch (e) {
    message.error(e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

function confirmToggleStatus(row) {
  const disable = row.status !== 0
  dialog.warning({
    title: disable ? '禁用关联组件' : '启用关联组件',
    content: `确定${disable ? '禁用' : '启用'}关联组件「${row.activityName || row.relationCode}」吗？`,
    positiveText: disable ? '禁用' : '启用',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.setRelationStatus(row.id, disable ? 0 : 1)
        message.success(disable ? '关联组件已禁用' : '关联组件已启用')
        await loadData()
      } catch (e) {
        message.error(e.message || '操作失败')
      }
    },
  })
}

function confirmDelete(row) {
  dialog.warning({
    title: '删除关联组件',
    content: `确定删除关联组件「${row.activityName || row.relationCode}」吗？该组件下的用户关联关系将一并删除。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.deleteRelation(row.id)
        message.success('关联组件已删除')
        if (activeActivity.value?.id === row.id) drawerVisible.value = false
        await loadData()
      } catch (e) {
        message.error(e.message || '删除失败')
      }
    },
  })
}

/* ==================== 关联关系查询与解除 ==================== */
const drawerVisible = ref(false)
const activeActivity = ref(null)
const recordsLoading = ref(false)
const records = ref([])
const recordUserKeyword = ref('')

async function loadRecords() {
  if (!activeActivity.value) return
  recordsLoading.value = true
  try {
    records.value = (await blogApi.listRelationRecords(
      activeActivity.value.id,
      recordUserKeyword.value?.trim() || undefined,
    )) || []
  } catch (e) {
    message.error(e.message || '加载关联关系失败')
  } finally {
    recordsLoading.value = false
  }
}

function openRecords(row) {
  activeActivity.value = row
  recordUserKeyword.value = ''
  drawerVisible.value = true
  loadRecords()
}

async function copyUserId(id) {
  if (!id) return
  try {
    await navigator.clipboard.writeText(String(id))
    message.success('用户 ID 已复制')
  } catch {
    message.warning('复制失败，请手动选择复制')
  }
}

/** 关系列表用户列：昵称与可复制的业务 ID 并排展示 */
function userCell(nickname, id) {
  const text = id || '-'
  return h('div', { class: 'relation-user-cell' }, [
    h('span', { class: 'relation-user-name', title: nickname || text }, nickname || '未知用户'),
    id
      ? h('div', { class: 'relation-user-id' }, [
          h('code', { title: text }, text),
          h(NButton, {
            size: 'tiny',
            quaternary: true,
            title: '复制用户 ID',
            onClick: () => copyUserId(id),
          }, { icon: () => h(NIcon, { component: CopyOutline }) }),
        ])
      : null,
  ])
}

function confirmDeleteRecord(row) {
  dialog.warning({
    title: '解除关联关系',
    content: `确定解除「${row.userNickname || row.userId}」与「${row.targetUserNickname || row.targetUserId}」的关联关系吗？`,
    positiveText: '解除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.deleteRelationRecord(activeActivity.value.id, row.userId, row.targetUserId)
        message.success('关联关系已解除')
        await loadRecords()
      } catch (e) {
        message.error(e.message || '操作失败')
      }
    },
  })
}

const recordColumns = [
  {
    title: '发起方用户',
    key: 'userId',
    render: (row) => userCell(row.userNickname, row.userId),
  },
  {
    title: '目标用户',
    key: 'targetUserId',
    render: (row) => userCell(row.targetUserNickname, row.targetUserId),
  },
  {
    title: '备注',
    key: 'remark',
    render: (row) => cellText(row.remark, 160),
  },
  {
    title: '建立时间',
    key: 'createTime',
    render: (row) => formatTime(row.createTime),
  },
  {
    title: '操作',
    key: 'actions',
    render: (row) => h(NButton, { size: 'tiny', quaternary: true, type: 'error', onClick: () => confirmDeleteRecord(row) },
      { default: () => '解除' }),
  },
]

const columns = [
  {
    title: '关联组件',
    key: 'activityName',
    render: (row) => h('div', null, [
      h('div', { style: 'font-weight:600;' }, cellText(row.activityName || '-', 220)),
      h('code', { style: 'font-size:12px;color:var(--text-3);' }, row.relationCode),
    ]),
  },
  {
    title: '活动介绍',
    key: 'description',
    render: (row) => cellText(row.description, 220),
  },
  {
    title: '有效期',
    key: 'startTime',
    render: (row) => (!row.startTime && !row.endTime ? '长期有效' : cellText(`${formatTime(row.startTime)} ~ ${formatTime(row.endTime)}`, 280)),
  },
  {
    title: '状态',
    key: 'status',
    render: (row) => h(NSwitch, {
      size: 'small',
      value: row.status === 1,
      'on-update:value': () => confirmToggleStatus(row),
    }),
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
      default: () => [
        h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openRecords(row) },
          { default: () => '查看关联' }),
        h(NButton, { size: 'tiny', quaternary: true, onClick: () => openEdit(row) },
          { default: () => '编辑' }),
        h(NButton, { size: 'tiny', quaternary: true, type: 'error', onClick: () => confirmDelete(row) },
          { default: () => '删除' }),
      ],
    }),
  },
]

onMounted(loadData)
</script>

<template>
  <div class="page">
    <PageHeader title="关联管理" description="配置关联组件有效期与活动介绍，用于好友、关注等用户间关联关系">
      <template #actions>
        <n-button type="primary" @click="openCreate">
          <template #icon>
            <n-icon :component="AddOutline" />
          </template>
          新建关联组件
        </n-button>
      </template>
    </PageHeader>

    <n-card :bordered="false" class="page-card">
      <div class="toolbar">
        <n-input
          v-model:value="keyword"
          placeholder="搜索组件名称或组件编码"
          clearable
          style="width: 260px"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <n-select v-model:value="statusFilter" :options="STATUS_OPTIONS" style="width: 130px" @update:value="handleSearch" />
        <n-button type="primary" @click="handleSearch">
          <template #icon>
            <n-icon :component="SearchOutline" />
          </template>
          查询
        </n-button>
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
        :data="activities"
        :loading="loading"
        :row-key="(row) => row.id"
        :bordered="false"
        :single-line="false"
      />
    </n-card>

    <!-- 关联关系查询抽屉 -->
    <n-drawer v-model:show="drawerVisible" :width="860" placement="right">
      <n-drawer-content :title="`关联关系 · ${activeActivity?.activityName || activeActivity?.relationCode || ''}`" closable>
        <div class="toolbar">
          <n-input
            v-model:value="recordUserKeyword"
            placeholder="输入用户 ID，查其全部关联"
            clearable
            style="width: 260px"
            @keyup.enter="loadRecords"
            @clear="loadRecords"
          />
          <n-button type="primary" @click="loadRecords">查询</n-button>
          <span class="tab-hint">组件编码：<code>{{ activeActivity?.relationCode }}</code></span>
          <n-tooltip trigger="hover">
            <template #trigger>
              <n-button quaternary circle @click="loadRecords">
                <template #icon>
                  <n-icon :component="RefreshOutline" />
                </template>
              </n-button>
            </template>
            刷新列表
          </n-tooltip>
        </div>
        <n-data-table
          :columns="recordColumns"
          :data="records"
          :loading="recordsLoading"
          :row-key="(row) => row.id"
          :bordered="false"
          :single-line="false"
        />
      </n-drawer-content>
    </n-drawer>

    <n-modal
      v-model:show="modalVisible"
      preset="card"
      :title="isEdit ? '编辑关联组件' : '新建关联组件'"
      style="width: min(780px, 94vw)"
      :bordered="false"
    >
      <n-form label-placement="top">
        <div class="form-grid">
          <n-form-item label="组件名称" required>
            <n-input v-model:value="editing.activityName" placeholder="例如：好友关系" maxlength="128" />
          </n-form-item>
          <n-form-item label="有效期">
            <n-date-picker v-model:value="editing.timeRange" type="datetimerange" clearable style="width: 100%" />
          </n-form-item>
        </div>
        <n-form-item label="状态">
          <n-switch v-model:value="editing.status" :checked-value="1" :unchecked-value="0" />
        </n-form-item>
        <n-form-item label="活动介绍（Markdown）">
          <MdEditor
            v-model="editing.description"
            :theme="app.dark ? 'dark' : 'light'"
            language="zh-CN"
            preview-theme="github"
            code-theme="atom"
            :toolbars-exclude="['github', 'save', 'previewOnly']"
            style="height: 340px"
          />
        </n-form-item>
      </n-form>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="modalVisible = false">取消</n-button>
          <n-button type="primary" :loading="saving" @click="save">保存</n-button>
        </div>
      </template>
    </n-modal>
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

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

.tab-hint {
  font-size: 13px;
  color: var(--text-3);
  margin-right: auto;
}

.relation-user-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.relation-user-name {
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 220px;
}

.relation-user-id {
  display: flex;
  align-items: center;
  gap: 2px;
  color: var(--text-3);
}

.relation-user-id code {
  font-size: 12px;
  cursor: text;
  user-select: all;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

@media (max-width: 640px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
