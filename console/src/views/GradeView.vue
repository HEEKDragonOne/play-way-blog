<script setup>
import { computed, h, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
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
  NInput,
  NInputNumber,
  NModal,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
  NTooltip,
  useDialog,
  useMessage,
} from 'naive-ui'
import { AddOutline, RefreshOutline, SearchOutline } from '@vicons/ionicons5'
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
    activities.value = (await blogApi.listGrades({
      keyword: keyword.value?.trim() || undefined,
      status: statusFilter.value ?? undefined,
    })) || []
  } catch (e) {
    message.error(e.message || '加载等级组件失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  loadData()
}

/* ==================== 等级组件新建 / 编辑 ==================== */
const activityModalVisible = ref(false)
const activitySaving = ref(false)
const activityEditing = reactive({ id: null, businessCode: null, activityName: '', description: '', timeRange: null, status: 1 })
const isActivityEdit = computed(() => Boolean(activityEditing.id))

function resetActivityForm() {
  Object.assign(activityEditing, { id: null, businessCode: null, activityName: '', description: '', timeRange: null, status: 1 })
}

function openCreateActivity() {
  resetActivityForm()
  activityModalVisible.value = true
}

function openEditActivity(row) {
  const startTime = toDateTime(row.startTime)
  const endTime = toDateTime(row.endTime)
  Object.assign(activityEditing, {
    id: row.id,
    businessCode: row.businessCode || null,
    activityName: row.activityName || '',
    description: row.description || '',
    timeRange: startTime || endTime ? [startTime, endTime] : null,
    status: row.status ?? 1,
  })
  activityModalVisible.value = true
}

async function saveActivity() {
  if (!activityEditing.activityName.trim() || activitySaving.value) {
    message.warning('请填写活动名称')
    return
  }
  const [startTime, endTime] = activityEditing.timeRange || []
  if (startTime && endTime && startTime >= endTime) {
    message.warning('结束时间必须晚于开始时间')
    return
  }
  const payload = {
    businessCode: activityEditing.businessCode,
    activityName: activityEditing.activityName.trim(),
    description: activityEditing.description?.trim() || null,
    startTime: fromDateTime(startTime),
    endTime: fromDateTime(endTime),
    status: activityEditing.status,
  }
  if (isActivityEdit.value) {
    payload.id = activityEditing.id
  }
  activitySaving.value = true
  try {
    if (isActivityEdit.value) {
      await blogApi.updateGrade(payload)
      message.success('等级组件已更新')
    } else {
      await blogApi.createGrade(payload)
      message.success('创建成功')
    }
    activityModalVisible.value = false
    await loadData()
  } catch (e) {
    message.error(e.message || '保存失败')
  } finally {
    activitySaving.value = false
  }
}

function confirmToggleActivityStatus(row) {
  const disable = row.status !== 0
  dialog.warning({
    title: disable ? '禁用等级组件' : '启用等级组件',
    content: `确定${disable ? '禁用' : '启用'}等级组件「${row.activityName || row.gradeCode}」吗？`,
    positiveText: disable ? '禁用' : '启用',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.setGradeStatus(row.id, disable ? 0 : 1)
        message.success(disable ? '等级组件已禁用' : '等级组件已启用')
        await loadData()
      } catch (e) {
        message.error(e.message || '操作失败')
      }
    },
  })
}

function confirmDeleteActivity(row) {
  dialog.warning({
    title: '删除等级组件',
    content: `确定删除等级组件「${row.activityName || row.gradeCode}」吗？该组件下的等级项与用户等级记录将一并删除。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.deleteGrade(row.id)
        message.success('等级组件已删除')
        if (activeActivity.value?.id === row.id) {
          drawerVisible.value = false
        }
        await loadData()
      } catch (e) {
        message.error(e.message || '删除失败')
      }
    },
  })
}

const activityColumns = [
  {
    title: '等级组件',
    key: 'activityName',
    render: (row) => h('div', null, [
      h('div', { style: 'font-weight:600;' }, cellText(row.activityName || '-', 220)),
      h('code', { style: 'font-size:12px;color:var(--text-3);' }, row.gradeCode),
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
      'on-update:value': () => confirmToggleActivityStatus(row),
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
        h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openLevels(row) },
          { default: () => '配置等级' }),
        h(NButton, { size: 'tiny', quaternary: true, onClick: () => openEditActivity(row) },
          { default: () => '编辑' }),
        h(NButton, { size: 'tiny', quaternary: true, type: 'error', onClick: () => confirmDeleteActivity(row) },
          { default: () => '删除' }),
      ],
    }),
  },
]

/* ==================== 等级项配置 ==================== */
const drawerVisible = ref(false)
const activeActivity = ref(null)
const levelsLoading = ref(false)
const levels = ref([])
const POOL_OPTION_LIMIT = 10
const poolCodeOptions = ref([])
const extraPoolOptions = ref([])
const poolSearchLoading = ref(false)
const awardPoolOptions = computed(() => {
  const merged = new Map()
  for (const option of [...poolCodeOptions.value, ...extraPoolOptions.value]) {
    merged.set(option.value, option)
  }
  return Array.from(merged.values())
})

let poolSearchTimer = null
let poolSearchSeq = 0

function normalizePoolOption(item) {
  return {
    label: `${item.poolName || item.poolCode} (${item.poolCode})`,
    value: item.poolCode,
  }
}

async function fetchAwardPools(keyword = '') {
  const seq = ++poolSearchSeq
  poolSearchLoading.value = true
  try {
    const list = (await blogApi.searchAwardPools(keyword.trim(), POOL_OPTION_LIMIT)) || []
    if (seq === poolSearchSeq) {
      poolCodeOptions.value = list.map(normalizePoolOption)
    }
  } catch (e) {
    if (seq === poolSearchSeq) {
      poolCodeOptions.value = []
    }
  } finally {
    if (seq === poolSearchSeq) {
      poolSearchLoading.value = false
    }
  }
}

function handlePoolSearch(query) {
  if (poolSearchTimer) clearTimeout(poolSearchTimer)
  extraPoolOptions.value = []
  poolSearchTimer = setTimeout(() => fetchAwardPools(query || ''), 300)
}

function handlePoolFocus() {
  if (poolSearchTimer) clearTimeout(poolSearchTimer)
  if (!poolCodeOptions.value.length) {
    fetchAwardPools('')
  }
}

onBeforeUnmount(() => {
  if (poolSearchTimer) clearTimeout(poolSearchTimer)
})

async function loadLevels() {
  if (!activeActivity.value) return
  levelsLoading.value = true
  try {
    levels.value = (await blogApi.listGradeLevels(activeActivity.value.id)) || []
  } catch (e) {
    message.error(e.message || '加载等级项失败')
  } finally {
    levelsLoading.value = false
  }
}

async function openLevels(row) {
  activeActivity.value = row
  drawerVisible.value = true
  await loadLevels()
}

const levelModalVisible = ref(false)
const levelSaving = ref(false)
const isLevelEdit = computed(() => Boolean(levelEditing.id))
const levelEditing = reactive({
  id: null,
  businessCode: null,
  levelId: null,
  levelCode: '',
  levelName: '',
  requiredScore: 0,
  awardPoolCode: null,
})

function resetLevelForm() {
  Object.assign(levelEditing, {
    id: null,
    businessCode: null,
    levelId: null,
    levelCode: '',
    levelName: '',
    requiredScore: 0,
    awardPoolCode: null,
  })
}

function openCreateLevel() {
  resetLevelForm()
  extraPoolOptions.value = []
  const maxLevel = levels.value.reduce((max, row) => Math.max(max, Number(row.levelId) || 0), 0)
  levelEditing.levelId = maxLevel + 1
  levelEditing.requiredScore = levels.value.length
    ? Math.max(...levels.value.map((row) => Number(row.requiredScore) || 0)) + 100
    : 0
  levelModalVisible.value = true
  fetchAwardPools('')
}

function openEditLevel(row) {
  Object.assign(levelEditing, {
    id: row.id,
    businessCode: row.businessCode || null,
    levelId: row.levelId,
    levelCode: row.levelCode || '',
    levelName: row.levelName || '',
    requiredScore: row.requiredScore ?? 0,
    awardPoolCode: row.awardPoolCode || null,
  })
  levelModalVisible.value = true
  fetchAwardPools('').then(() => {
    extraPoolOptions.value = row.awardPoolCode && !awardPoolOptions.value.some((opt) => opt.value === row.awardPoolCode)
      ? [{ label: `${row.awardPoolCode}（奖池已停用或删除）`, value: row.awardPoolCode }]
      : []
  })
}

async function saveLevel() {
  if (levelSaving.value) return
  if (!isLevelEdit.value && (!Number.isInteger(levelEditing.levelId) || levelEditing.levelId < 1)) {
    message.warning('等级 ID 必须为从 1 开始的正整数')
    return
  }
  if (!levelEditing.levelName?.trim()) {
    message.warning('请填写等级名称')
    return
  }
  if (levelEditing.requiredScore === null || levelEditing.requiredScore === undefined || levelEditing.requiredScore < 0) {
    message.warning('所需累计经验值不能为负数')
    return
  }
  const payload = {
    businessCode: isLevelEdit.value ? levelEditing.businessCode : activeActivity.value?.businessCode,
    levelCode: levelEditing.levelCode?.trim() || null,
    levelName: levelEditing.levelName.trim(),
    requiredScore: levelEditing.requiredScore,
    awardPoolCode: levelEditing.awardPoolCode || null,
  }
  if (isLevelEdit.value) {
    payload.id = levelEditing.id
  } else {
    payload.levelId = levelEditing.levelId
  }
  levelSaving.value = true
  try {
    if (isLevelEdit.value) {
      await blogApi.updateGradeLevel(payload)
      message.success('等级项已更新')
    } else {
      await blogApi.addGradeLevel(activeActivity.value.id, payload)
      message.success('等级项已添加')
    }
    levelModalVisible.value = false
    await loadLevels()
  } catch (e) {
    message.error(e.message || '保存失败')
  } finally {
    levelSaving.value = false
  }
}

function confirmDeleteLevel(row) {
  dialog.warning({
    title: '删除等级项',
    content: `确定删除「${row.levelName}（等级 ${row.levelId}）」吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.deleteGradeLevel(row.id)
        message.success('等级项已删除')
        await loadLevels()
      } catch (e) {
        message.error(e.message || '删除失败')
      }
    },
  })
}

const levelColumns = [
  {
    title: '等级 ID',
    key: 'levelId',
  },
  {
    title: '等级编码',
    key: 'levelCode',
    render: (row) => row.levelCode || '-',
  },
  {
    title: '等级名称',
    key: 'levelName',
    render: (row) => cellText(row.levelName || '-', 160),
  },
  {
    title: '所需累计经验',
    key: 'requiredScore',
  },
  {
    title: '升级奖励奖池',
    key: 'awardPoolCode',
    render: (row) => row.awardPoolCode
      ? h(NTag, { size: 'small', bordered: false, type: 'success' }, { default: () => row.awardPoolCode })
      : h('span', { style: 'color:var(--text-3);' }, '不发奖'),
  },
  {
    title: '操作',
    key: 'actions',
    render: (row) => h(NSpace, { size: 4 }, {
      default: () => [
        h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openEditLevel(row) },
          { default: () => '编辑' }),
        h(NButton, { size: 'tiny', quaternary: true, type: 'error', onClick: () => confirmDeleteLevel(row) },
          { default: () => '删除' }),
      ],
    }),
  },
]

onMounted(loadData)
</script>

<template>
  <div class="page">
    <PageHeader title="等级管理" description="配置等级组件有效期与等级阶梯，可为各等级关联奖池作为升级奖励">
      <template #actions>
        <n-button type="primary" @click="openCreateActivity">
          <template #icon>
            <n-icon :component="AddOutline" />
          </template>
          新建等级组件
        </n-button>
      </template>
    </PageHeader>

    <n-card :bordered="false" class="page-card">
      <div class="toolbar">
        <n-input
          v-model:value="keyword"
          placeholder="搜索活动名称或组件编码"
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
        :columns="activityColumns"
        :data="activities"
        :loading="loading"
        :row-key="(row) => row.id"
        :bordered="false"
        :single-line="false"
      />
    </n-card>

    <!-- 等级项配置抽屉 -->
    <n-drawer v-model:show="drawerVisible" :width="880" placement="right">
      <n-drawer-content :title="`等级配置 · ${activeActivity?.activityName || activeActivity?.gradeCode || ''}`" closable>
        <div class="toolbar">
          <span class="tab-hint">组件编码：<code>{{ activeActivity?.gradeCode }}</code></span>
          <n-button type="primary" size="small" @click="openCreateLevel">
            <template #icon>
              <n-icon :component="AddOutline" />
            </template>
            添加等级
          </n-button>
          <n-tooltip trigger="hover">
            <template #trigger>
              <n-button quaternary circle @click="loadLevels">
                <template #icon>
                  <n-icon :component="RefreshOutline" />
                </template>
              </n-button>
            </template>
            刷新等级
          </n-tooltip>
        </div>
        <n-data-table
          :columns="levelColumns"
          :data="levels"
          :loading="levelsLoading"
          :row-key="(row) => row.id"
          :bordered="false"
          :single-line="false"
        />
      </n-drawer-content>
    </n-drawer>

    <!-- 新建 / 编辑等级组件 -->
    <n-modal
      v-model:show="activityModalVisible"
      preset="card"
      :title="isActivityEdit ? '编辑等级组件' : '新建等级组件'"
      style="width: min(780px, 94vw)"
      :bordered="false"
    >
      <n-form label-placement="top">
        <div class="form-grid">
          <n-form-item label="活动名称" required>
            <n-input v-model:value="activityEditing.activityName" placeholder="例如：会员成长等级" maxlength="128" />
          </n-form-item>
          <n-form-item label="有效期" style="grid-column: 1 / -1">
            <n-date-picker
              v-model:value="activityEditing.timeRange"
              type="datetimerange"
              clearable
              style="width: 100%"
            />
          </n-form-item>
        </div>
        <n-form-item label="状态">
          <n-switch v-model:value="activityEditing.status" :checked-value="1" :unchecked-value="0" />
        </n-form-item>
        <n-form-item label="活动介绍（Markdown）">
          <MdEditor
            v-model="activityEditing.description"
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
          <n-button @click="activityModalVisible = false">取消</n-button>
          <n-button type="primary" :loading="activitySaving" @click="saveActivity">保存</n-button>
        </div>
      </template>
    </n-modal>

    <!-- 新建 / 编辑等级项 -->
    <n-modal
      v-model:show="levelModalVisible"
      preset="card"
      :title="isLevelEdit ? '编辑等级项' : '添加等级项'"
      style="width: min(620px, 94vw)"
      :bordered="false"
    >
      <n-form label-placement="top">
        <div class="form-grid">
          <n-form-item label="等级 ID" required>
            <n-input-number
              v-model:value="levelEditing.levelId"
              :min="1"
              :precision="0"
              :show-button="false"
              :disabled="isLevelEdit"
              placeholder="从 1 开始递增"
              style="width: 100%"
            />
          </n-form-item>
          <n-form-item label="等级编码">
            <n-input v-model:value="levelEditing.levelCode" placeholder="例如：L1、Bronze" maxlength="32" />
          </n-form-item>
          <n-form-item label="等级名称" required>
            <n-input v-model:value="levelEditing.levelName" placeholder="例如：青铜会员" maxlength="64" />
          </n-form-item>
          <n-form-item label="所需累计经验" required>
            <n-input-number
              v-model:value="levelEditing.requiredScore"
              :min="0"
              :precision="0"
              :show-button="false"
              style="width: 100%"
            />
          </n-form-item>
          <n-form-item label="升级奖励奖池" style="grid-column: 1 / -1">
            <n-select
              v-model:value="levelEditing.awardPoolCode"
              :options="awardPoolOptions"
              :loading="poolSearchLoading"
              filterable
              remote
              clearable
              placeholder="输入关键字搜索奖池，留空表示不发奖"
              @search="handlePoolSearch"
              @focus="handlePoolFocus"
            />
          </n-form-item>
        </div>
      </n-form>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="levelModalVisible = false">取消</n-button>
          <n-button type="primary" :loading="levelSaving" @click="saveLevel">保存</n-button>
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
