<script setup>
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NInputGroup,
  NInputNumber,
  NModal,
  NSelect,
  NSpace,
  NSwitch,
  NTabPane,
  NTabs,
  NTag,
  NTooltip,
  useDialog,
  useMessage,
} from 'naive-ui'
import { AddOutline, GiftOutline, RefreshOutline, SearchOutline } from '@vicons/ionicons5'
import PageHeader from '@/components/PageHeader.vue'
import ImageUpload from '@/components/ImageUpload.vue'
import { blogApi, resolveImageUrl } from '@/api/blog'

const dialog = useDialog()
const message = useMessage()

const loading = ref(false)
const records = ref([])
const allGoods = ref([])
const keyword = ref('')
const statusFilter = ref(null)

const PRIZE_TYPES = [
  { label: '积分', value: 'POINTS', tagType: 'warning' },
  { label: '优惠券', value: 'COUPON', tagType: 'success' },
  { label: '实物', value: 'PHYSICAL', tagType: 'info' },
  { label: '虚拟物品', value: 'VIRTUAL', tagType: 'primary' },
  { label: '谢谢参与', value: 'THANKS', tagType: 'default' },
]
const TYPE_MAP = Object.fromEntries(PRIZE_TYPES.map((item) => [item.value, item]))
const STATUS_OPTIONS = [
  { label: '全部状态', value: null },
  { label: '启用', value: 1 },
  { label: '禁用', value: 0 },
]

const modalVisible = ref(false)
const saving = ref(false)
const isEdit = computed(() => Boolean(editing.id))
const editing = reactive({
  id: null,
  businessCode: null,
  goodsName: '',
  goodsType: 'POINTS',
  goodsValue: 1,
  icon: '',
  iconUnclaimed: '',
  iconClaimed: '',
  iconPending: '',
  description: '',
})

function resetForm() {
  Object.assign(editing, {
    id: null,
    businessCode: null,
    goodsName: '',
    goodsType: 'POINTS',
    goodsValue: 1,
    icon: '',
    iconUnclaimed: '',
    iconClaimed: '',
    iconPending: '',
    description: '',
  })
}

function openCreate() {
  resetForm()
  modalVisible.value = true
}

function openEdit(row) {
  Object.assign(editing, {
    id: row.id,
    businessCode: row.businessCode || null,
    goodsName: row.goodsName || '',
    goodsType: row.goodsType || 'POINTS',
    goodsValue: row.goodsValue ?? 1,
    icon: row.icon || '',
    iconUnclaimed: row.iconUnclaimed || '',
    iconClaimed: row.iconClaimed || '',
    iconPending: row.iconPending || '',
    description: row.description || '',
  })
  modalVisible.value = true
}

async function loadAllGoods() {
  allGoods.value = (await blogApi.listGoods()) || []
}

async function loadData() {
  loading.value = true
  try {
    records.value = (await blogApi.listGoods({
      keyword: keyword.value?.trim() || undefined,
      status: statusFilter.value ?? undefined,
    })) || []
  } catch (e) {
    message.error(e.message || '加载道具列表失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  loadData()
}

function validateForm() {
  if (!editing.goodsName.trim()) {
    message.warning('请填写道具名称')
    return false
  }
  if (!editing.goodsType) {
    message.warning('请选择道具类型')
    return false
  }
  if (editing.goodsValue === null || editing.goodsValue === undefined || editing.goodsValue < 1) {
    message.warning('发放数量必须为正整数')
    return false
  }
  return true
}

async function save() {
  if (!validateForm() || saving.value) return
  const payload = {
    id: editing.id,
    businessCode: editing.businessCode,
    goodsName: editing.goodsName.trim(),
    goodsType: editing.goodsType,
    goodsValue: editing.goodsValue,
    icon: editing.icon.trim() || null,
    iconUnclaimed: editing.iconUnclaimed.trim() || null,
    iconClaimed: editing.iconClaimed.trim() || null,
    iconPending: editing.iconPending.trim() || null,
    description: editing.description.trim() || null,
  }
  saving.value = true
  try {
    if (isEdit.value) {
      await blogApi.updateGoods(payload)
      message.success('道具已更新')
    } else {
      await blogApi.createGoods(payload)
      message.success('道具已创建')
    }
    modalVisible.value = false
    await Promise.all([loadAllGoods(), loadData()])
  } catch (e) {
    message.error(e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

function confirmToggleStatus(row) {
  const disable = row.status !== 0
  dialog.warning({
    title: disable ? '禁用道具' : '启用道具',
    content: `确定${disable ? '禁用' : '启用'}道具「${row.goodsName}」吗？`,
    positiveText: disable ? '禁用' : '启用',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.setGoodsStatus(row.id, disable ? 0 : 1)
        message.success(disable ? '道具已禁用' : '道具已启用')
        await Promise.all([loadAllGoods(), loadData()])
      } catch (e) {
        message.error(e.message || '操作失败')
      }
    },
  })
}

function confirmDelete(row) {
  dialog.warning({
    title: '删除道具',
    content: `确定删除道具「${row.goodsName}」（${row.goodsCode}）吗？删除后不可恢复。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.deleteGoods(row.id)
        message.success('道具已删除')
        await Promise.all([loadAllGoods(), loadData()])
      } catch (e) {
        message.error(e.message || '删除失败')
      }
    },
  })
}

function formatValue(row) {
  if (row.goodsValue === null || row.goodsValue === undefined) return '-'
  return `× ${row.goodsValue}`
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : '-'
}

// 道具获取/消耗记录与发放统计（同一张记录表）
const activeTab = ref('goods')
const statsLoading = ref(false)
const stats = ref([])
const recordsLoading = ref(false)
const goodsRecords = ref([])
const recordFilter = reactive({ goodsCode: null, userId: '', changeType: null })
const goodsOptions = computed(() =>
  allGoods.value.map((row) => ({ label: `${row.goodsName} (${row.goodsCode})`, value: row.goodsCode }))
)
const goodsNameByCode = computed(() =>
  Object.fromEntries(allGoods.value.map((row) => [row.goodsCode, row.goodsName]))
)
const CHANGE_TYPE_OPTIONS = [
  { label: '全部类型', value: null },
  { label: '获取（发放）', value: 'ACQUIRE' },
  { label: '消耗', value: 'CONSUME' },
]
const TYPE_OPTIONS = CHANGE_TYPE_OPTIONS.filter((item) => item.value !== null)

async function loadStats() {
  statsLoading.value = true
  try {
    stats.value = (await blogApi.getGoodsIssueStats()) || []
  } catch (e) {
    message.error(e.message || '加载发放统计失败')
  } finally {
    statsLoading.value = false
  }
}

async function loadGoodsRecords() {
  recordsLoading.value = true
  try {
    goodsRecords.value = (await blogApi.listGoodsRecords({
      goodsCode: recordFilter.goodsCode,
      userId: recordFilter.userId.trim(),
      changeType: recordFilter.changeType,
      limit: 200,
    })) || []
  } catch (e) {
    message.error(e.message || '加载道具记录失败')
  } finally {
    recordsLoading.value = false
  }
}

function handleTabChange(name) {
  if (name === 'stats') loadStats()
  else if (name === 'records') loadGoodsRecords()
}

const recordModalVisible = ref(false)
const recordSaving = ref(false)
const recordForm = reactive({ goodsCode: null, userId: '', changeType: 'ACQUIRE', quantity: 1, source: '', remark: '' })
function openRecord() {
  Object.assign(recordForm, { goodsCode: null, userId: '', changeType: 'ACQUIRE', quantity: 1, source: '', remark: '' })
  recordModalVisible.value = true
}
async function saveRecord() {
  if (!recordForm.goodsCode || !recordForm.userId.trim() || !recordForm.source.trim() || recordSaving.value) {
    message.warning('请填写奖品、用户ID与来源/去向')
    return
  }
  if (recordForm.source.trim().length > 128) {
    message.warning('来源/去向不能超过128个字符')
    return
  }
  const quantity = Number(recordForm.quantity)
  if (!Number.isInteger(quantity) || quantity < 1) {
    message.warning('变动数量必须为正整数')
    return
  }
  recordSaving.value = true
  try {
    await blogApi.createGoodsRecord({
      businessCode: allGoods.value.find((item) => item.goodsCode === recordForm.goodsCode)?.businessCode,
      goodsCode: recordForm.goodsCode,
      userId: recordForm.userId.trim(),
      changeType: recordForm.changeType,
      quantity,
      source: recordForm.source.trim(),
      remark: recordForm.remark.trim() || null,
    })
    message.success('道具记录已登记')
    recordModalVisible.value = false
    await Promise.all([loadGoodsRecords(), loadStats()])
  } catch (e) {
    message.error(e.message || '登记失败')
  } finally {
    recordSaving.value = false
  }
}

function renderIcon(url, size = 30) {
  const src = resolveImageUrl(url)
  if (!src) {
    return h(NIcon, { size, component: GiftOutline, color: '#a0a4ad' })
  }
  return h('img', {
    src,
    alt: '',
    style: `width:${size}px;height:${size}px;object-fit:contain;border-radius:6px;`,
  })
}

function cellText(value, maxWidth = 200) {
  const text = value == null || value === '' ? '-' : String(value)
  return h('div', {
    title: text,
    style: `max-width:${maxWidth}px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;`,
  }, text)
}

const columns = [
  {
    title: '道具',
    key: 'goodsName',
    render: (row) =>
      h(NSpace, { align: 'center', size: 10 }, {
        default: () => [
          renderIcon(row.icon || row.iconUnclaimed),
          h('div', null, [
            h('div', { style: 'font-weight:600;' }, row.goodsName),
            row.description ? cellText(row.description, 220) : null,
          ]),
        ],
      }),
  },
  {
    title: '道具编码',
    key: 'goodsCode',
    render: (row) => h('code', { style: 'font-size:12px;' }, row.goodsCode || '-'),
  },
  {
    title: '类型',
    key: 'goodsType',
    render: (row) => {
      const meta = TYPE_MAP[row.goodsType] || { label: row.goodsType, tagType: 'default' }
      return h(NTag, { size: 'small', bordered: false, type: meta.tagType }, { default: () => meta.label })
    },
  },
  {
    title: '发放数量',
    key: 'goodsValue',
    render: (row) => formatValue(row),
  },
  {
    title: '状态',
    key: 'status',
    render: (row) =>
      h(NSwitch, {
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
    render: (row) =>
      h(NSpace, { size: 4 }, {
        default: () => [
          h(
            NButton,
            { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openEdit(row) },
            { default: () => '编辑' },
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

const statsColumns = [
  { title: '道具', key: 'goodsName', render: (row) => h('div', null, [
    cellText(row.goodsName, 200),
    row.goodsCode ? h('div', { style: 'font-size:12px;color:var(--text-3);' }, row.goodsCode) : null,
  ]) },
  { title: '发放笔数', key: 'acquireCount', render: (row) => row.acquireCount ?? 0 },
  { title: '已发放数量', key: 'acquireQuantity', render: (row) => h('span', { style: 'color:var(--success);font-weight:600;' }, row.acquireQuantity ?? 0) },
  { title: '已消耗数量', key: 'consumeQuantity', render: (row) => row.consumeQuantity ?? 0 },
  { title: '净数量', key: 'netQuantity', render: (row) => h('span', { style: 'color:var(--brand);font-weight:600;' }, row.netQuantity ?? 0) },
]

const recordColumns = [
  { title: '时间', key: 'createTime', render: (row) => formatTime(row.createTime) },
  { title: '奖品', key: 'goodsCode', render: (row) => {
    const name = goodsNameByCode.value[row.goodsCode]
    return cellText(name ? `${name} (${row.goodsCode})` : row.goodsCode, 200)
  } },
  { title: '用户ID', key: 'userId', render: (row) => h('code', { style: 'font-size:12px;' }, row.userId || '-') },
  { title: '类型', key: 'changeType', render: (row) => {
    const acquire = row.changeType === 'ACQUIRE'
    return h(NTag, { size: 'small', bordered: false, type: acquire ? 'success' : 'warning' },
      { default: () => (acquire ? '获取（发放）' : '消耗') })
  } },
  { title: '数量', key: 'quantity', render: (row) => row.quantity ?? 0 },
  { title: '来源/去向', key: 'source', render: (row) => cellText(row.source, 200) },
  { title: '备注', key: 'remark', render: (row) => cellText(row.remark, 200) },
]

onMounted(async () => {
  await Promise.all([loadAllGoods(), loadData()])
})
</script>

<template>
  <div class="page">
    <PageHeader title="道具管理" description="维护营销活动中的奖品与道具定义，业务编码由服务端统一绑定当前项目">
      <template #actions>
        <n-button type="primary" @click="openCreate">
          <template #icon>
            <n-icon :component="AddOutline" />
          </template>
          新建道具
        </n-button>
      </template>
    </PageHeader>

    <n-tabs v-model:value="activeTab" type="line" animated @update:value="handleTabChange">
      <n-tab-pane name="goods" tab="道具列表">
        <n-card :bordered="false" class="page-card">
          <div class="toolbar">
            <n-input-group>
              <n-input
                v-model:value="keyword"
                placeholder="搜索道具名称、编码或描述"
                clearable
                style="width: 260px"
                @keyup.enter="handleSearch"
                @clear="handleSearch"
              />
            </n-input-group>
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
            :data="records"
            :loading="loading"
            :row-key="(row) => row.id"
            :bordered="false"
            :single-line="false"
          />
        </n-card>
      </n-tab-pane>

      <n-tab-pane name="stats" tab="发放统计">
        <n-card :bordered="false" class="page-card">
          <div class="toolbar">
            <span class="tab-hint">按道具汇总获取（发放）与消耗数量，来源于同一张道具记录表</span>
            <n-tooltip trigger="hover">
              <template #trigger>
                <n-button quaternary circle @click="loadStats">
                  <template #icon>
                    <n-icon :component="RefreshOutline" />
                  </template>
                </n-button>
              </template>
              刷新统计
            </n-tooltip>
          </div>
          <n-data-table
            :columns="statsColumns"
            :data="stats"
            :loading="statsLoading"
            :row-key="(row) => row.goodsCode || row.goodsName"
            :bordered="false"
            :single-line="false"
          />
        </n-card>
      </n-tab-pane>

      <n-tab-pane name="records" tab="道具记录">
        <n-card :bordered="false" class="page-card">
          <div class="toolbar">
            <n-select v-model:value="recordFilter.goodsCode" :options="goodsOptions" placeholder="全部道具" clearable style="width: 180px" />
            <n-select v-model:value="recordFilter.changeType" :options="CHANGE_TYPE_OPTIONS" style="width: 140px" />
            <n-input v-model:value="recordFilter.userId" placeholder="用户ID" clearable style="width: 160px" />
            <n-button type="primary" quaternary @click="loadGoodsRecords">查询</n-button>
            <n-button type="primary" size="small" @click="openRecord">登记记录</n-button>
          </div>
          <n-data-table
            :columns="recordColumns"
            :data="goodsRecords"
            :loading="recordsLoading"
            :row-key="(row) => row.id"
            :bordered="false"
            :single-line="false"
          />
        </n-card>
      </n-tab-pane>
    </n-tabs>

    <n-modal
      v-model:show="modalVisible"
      preset="card"
      :title="isEdit ? '编辑道具' : '新建道具'"
      style="width: min(580px, 94vw)"
      :bordered="false"
    >
      <n-form label-placement="top">
        <div class="form-grid">
          <n-form-item label="道具名称" required>
            <n-input v-model:value="editing.goodsName" placeholder="例如：10积分" maxlength="128" />
          </n-form-item>
          <n-form-item label="道具类型" required>
            <n-select v-model:value="editing.goodsType" :options="PRIZE_TYPES" />
          </n-form-item>
          <n-form-item label="每次发放数量" required>
            <n-input-number
              v-model:value="editing.goodsValue"
              :min="1"
              :show-button="false"
              placeholder="正整数，默认 1"
              style="width: 100%"
            />
          </n-form-item>
          <n-form-item label="主图标">
            <ImageUpload v-model="editing.icon" :width="64" :height="64" :max-size-mb="2" placeholder="点击上传道具图标" />
          </n-form-item>
        </div>

        <div class="form-section">三态图标（可选，用于领奖前后展示不同样式）</div>
        <div class="form-grid">
          <n-form-item label="未领取图标">
            <ImageUpload v-model="editing.iconUnclaimed" :width="56" :height="56" :max-size-mb="2" placeholder="点击上传图标" />
          </n-form-item>
          <n-form-item label="已领取图标">
            <ImageUpload v-model="editing.iconClaimed" :width="56" :height="56" :max-size-mb="2" placeholder="点击上传图标" />
          </n-form-item>
          <n-form-item label="待领取图标">
            <ImageUpload v-model="editing.iconPending" :width="56" :height="56" :max-size-mb="2" placeholder="点击上传图标" />
          </n-form-item>
        </div>

        <n-form-item label="道具描述">
          <n-input
            v-model:value="editing.description"
            type="textarea"
            :autosize="{ minRows: 2, maxRows: 4 }"
            placeholder="可选，简要说明道具用途"
            maxlength="1000"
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

    <n-modal v-model:show="recordModalVisible" preset="card" title="登记道具获取/消耗记录" style="width: min(500px, 94vw)" :bordered="false">
      <n-form label-placement="top">
        <div class="form-grid">
          <n-form-item label="奖品" required>
            <n-select v-model:value="recordForm.goodsCode" :options="goodsOptions" placeholder="请选择奖品" />
          </n-form-item>
          <n-form-item label="用户ID" required>
            <n-input v-model:value="recordForm.userId" placeholder="用户ID" />
          </n-form-item>
          <n-form-item label="变动类型" required>
            <n-select v-model:value="recordForm.changeType" :options="TYPE_OPTIONS" />
          </n-form-item>
          <n-form-item label="变动数量" required>
            <n-input-number v-model:value="recordForm.quantity" :min="1" style="width: 100%" />
          </n-form-item>
          <n-form-item label="来源/去向" required>
            <n-input v-model:value="recordForm.source" maxlength="128" show-count placeholder="由调用方传入，最长128字符" />
          </n-form-item>
        </div>
        <n-form-item label="备注">
          <n-input v-model:value="recordForm.remark" placeholder="可选" />
        </n-form-item>
      </n-form>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="recordModalVisible = false">取消</n-button>
          <n-button type="primary" :loading="recordSaving" @click="saveRecord">登记</n-button>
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

.form-section {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-3);
  padding: 6px 0 10px;
  margin-top: 2px;
  border-top: 1px solid var(--border);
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
