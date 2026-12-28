<script setup>
import { computed, h, onMounted, reactive, ref, watch } from 'vue'
import {
  NAlert,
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
import { blogApi } from '@/api/blog'

const dialog = useDialog()
const message = useMessage()

const loading = ref(false)
const pools = ref([])
const goodsList = ref([])
const keyword = ref('')
const statusFilter = ref(null)

const STATUS_OPTIONS = [
  { label: '全部状态', value: null },
  { label: '启用', value: 1 },
  { label: '禁用', value: 0 },
]
const LIMIT_SCOPE_OPTIONS = [
  { label: '每用户', value: 'USER' },
  { label: '该规则', value: 'RULE' },
  { label: '该奖品定义', value: 'GOODS' },
]
const LIMIT_PERIOD_OPTIONS = [
  { label: '累计', value: 'TOTAL' },
  { label: '每天', value: 'DAY' },
  { label: '每周', value: 'WEEK' },
  { label: '每月', value: 'MONTH' },
]
const GUARANTEE_SCOPE_OPTIONS = [
  { label: '全部参与用户累计', value: 'ALL' },
  { label: '每个用户累计', value: 'USER' },
]
const RECEIVE_OPTIONS = [
  { label: '中奖即发', value: 0 },
  { label: '手动领取', value: 1 },
]
const GOODS_TYPE_MAP = {
  POINTS: { label: '积分', tagType: 'warning' },
  COUPON: { label: '优惠券', tagType: 'success' },
  PHYSICAL: { label: '实物', tagType: 'info' },
  VIRTUAL: { label: '虚拟物品', tagType: 'primary' },
  THANKS: { label: '谢谢参与', tagType: 'default' },
}

const thanksGoodsCode = computed(() =>
  goodsList.value.find((item) => item.goodsType === 'THANKS')?.goodsCode || null
)
const goodsByCode = computed(() => Object.fromEntries(goodsList.value.map((item) => [item.goodsCode, item])))
const goodsOptions = computed(() =>
  goodsList.value
    .filter((item) => item.goodsType !== 'THANKS' && item.status === 1)
    .map((item) => ({ label: `${item.goodsName} (${item.goodsCode})`, value: item.goodsCode }))
)
const allGoodsOptions = computed(() =>
  goodsList.value.map((item) => ({ label: `${item.goodsName} (${item.goodsCode})`, value: item.goodsCode }))
)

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

function cellText(value, maxWidth = 200) {
  const text = value == null || value === '' ? '-' : String(value)
  return h('div', {
    title: text,
    style: `max-width:${maxWidth}px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;`,
  }, text)
}

function numberText(value, digits = 2) {
  if (value === null || value === undefined || value === '') return '-'
  const num = Number(value)
  return Number.isNaN(num) ? String(value) : num.toFixed(digits)
}

async function loadData() {
  loading.value = true
  try {
    const params = {
      keyword: keyword.value?.trim() || undefined,
      status: statusFilter.value ?? undefined,
    }
    const [poolData, goodsData] = await Promise.all([blogApi.listPools(params), blogApi.listGoods()])
    pools.value = poolData || []
    goodsList.value = goodsData || []
  } catch (e) {
    message.error(e.message || '加载奖池列表失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  loadData()
}

/* ==================== 奖池新建 / 编辑 ==================== */
const poolModalVisible = ref(false)
const poolSaving = ref(false)
const poolEditing = reactive({ id: null, businessCode: null, poolCode: null, poolName: '', timeRange: null, status: 1 })
const isPoolEdit = computed(() => Boolean(poolEditing.id))

function resetPoolForm() {
  Object.assign(poolEditing, { id: null, businessCode: null, poolCode: null, poolName: '', timeRange: null, status: 1 })
}

function openCreatePool() {
  resetPoolForm()
  poolModalVisible.value = true
}

function openEditPool(row) {
  const startTime = toDateTime(row.startTime)
  const endTime = toDateTime(row.endTime)
  Object.assign(poolEditing, {
    id: row.id,
    businessCode: row.businessCode || null,
    poolCode: row.poolCode || null,
    poolName: row.poolName || '',
    timeRange: startTime || endTime ? [startTime, endTime] : null,
    status: row.status ?? 1,
  })
  poolModalVisible.value = true
}

async function savePool() {
  if (!poolEditing.poolName.trim() || poolSaving.value) {
    message.warning('请填写奖池名称')
    return
  }
  const [startTime, endTime] = poolEditing.timeRange || []
  if (startTime && endTime && startTime >= endTime) {
    message.warning('结束时间必须晚于开始时间')
    return
  }
  const payload = {
    businessCode: poolEditing.businessCode,
    poolName: poolEditing.poolName.trim(),
    startTime: fromDateTime(startTime),
    endTime: fromDateTime(endTime),
    status: poolEditing.status,
  }
  if (isPoolEdit.value) {
    payload.id = poolEditing.id
    payload.poolCode = poolEditing.poolCode
  }
  poolSaving.value = true
  try {
    if (isPoolEdit.value) {
      await blogApi.updatePool(payload)
      message.success('奖池已更新')
    } else {
      await blogApi.createPool(payload)
      message.success('创建成功')
    }
    poolModalVisible.value = false
    await loadData()
  } catch (e) {
    message.error(e.message || '保存失败')
  } finally {
    poolSaving.value = false
  }
}

function confirmTogglePoolStatus(row) {
  const disable = row.status !== 0
  dialog.warning({
    title: disable ? '禁用奖池' : '启用奖池',
    content: `确定${disable ? '禁用' : '启用'}奖池「${row.poolName || row.poolCode}」吗？`,
    positiveText: disable ? '禁用' : '启用',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.setPoolStatus(row.id, disable ? 0 : 1)
        message.success(disable ? '奖池已禁用' : '奖池已启用')
        await loadData()
      } catch (e) {
        message.error(e.message || '操作失败')
      }
    },
  })
}

function confirmDeletePool(row) {
  dialog.warning({
    title: '删除奖池',
    content: `确定删除奖池「${row.poolName || row.poolCode}」吗？该奖池下的全部规则将一并删除，历史发奖记录保留。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.deletePool(row.id)
        message.success('奖池已删除')
        if (activePool.value?.id === row.id) {
          drawerVisible.value = false
        }
        await loadData()
      } catch (e) {
        message.error(e.message || '删除失败')
      }
    },
  })
}

const poolColumns = [
  {
    title: '奖池',
    key: 'poolName',
    render: (row) => h('div', null, [
      h('div', { style: 'font-weight:600;' }, cellText(row.poolName || '-', 220)),
      h('code', { style: 'font-size:12px;color:var(--text-3);' }, row.poolCode),
    ]),
  },
  {
    title: '有效期',
    key: 'startTime',
    render: (row) => {
      if (!row.startTime && !row.endTime) return '长期有效'
      return cellText(`${formatTime(row.startTime)} ~ ${formatTime(row.endTime)}`, 280)
    },
  },
  {
    title: '状态',
    key: 'status',
    render: (row) =>
      h(NSwitch, {
        size: 'small',
        value: row.status === 1,
        'on-update:value': () => confirmTogglePoolStatus(row),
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
            { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openRules(row) },
            { default: () => '配置规则' },
          ),
          h(
            NButton,
            { size: 'tiny', quaternary: true, onClick: () => tryDraw(row) },
            { default: () => '试抽' },
          ),
          h(
            NButton,
            { size: 'tiny', quaternary: true, onClick: () => openEditPool(row) },
            { default: () => '编辑' },
          ),
          h(
            NButton,
            { size: 'tiny', quaternary: true, type: 'error', onClick: () => confirmDeletePool(row) },
            { default: () => '删除' },
          ),
        ],
      }),
  },
]

/* ==================== 奖池规则配置 ==================== */
const drawerVisible = ref(false)
const activePool = ref(null)
const rulesLoading = ref(false)
const rules = ref([])
const drawLoading = ref(false)

const isFallbackRule = (rule) =>
  rule?.fallback === true
  || rule?.goodsType === 'THANKS'
  || (Boolean(thanksGoodsCode.value) && thanksGoodsCode.value === rule?.goodsCode)
  || goodsByCode.value[rule?.goodsCode]?.goodsType === 'THANKS'
  || String(rule?.goodsCode || '').trim().toLowerCase() === 'thanks'
const userRules = computed(() => rules.value.filter((rule) => !isFallbackRule(rule) && rule.status === 1))
const usedProbability = computed(() =>
  userRules.value.reduce((sum, rule) => sum + (Number(rule.probability) || 0), 0)
)
const fallbackProbability = computed(() => Math.max(0, Number((100 - usedProbability.value).toFixed(2))))

const availableGoodsOptions = computed(() => {
  const usedCodes = new Set(rules.value.filter((rule) => !isFallbackRule(rule)).map((rule) => rule.goodsCode))
  const currentCode = isRuleEdit.value ? ruleEditing.goodsCode : null
  return goodsOptions.value.filter((opt) => !usedCodes.has(opt.value) || opt.value === currentCode)
})

/**
 * 归一化规则列表：谢谢参与为系统固定兜底规则，
 * 状态强制启用、概率按 100 - 其他启用规则概率之和动态计算，并固定排在末尾
 */
function normalizeRules(list) {
  const used = list.reduce((sum, rule) => {
    if (isFallbackRule(rule) || rule.status !== 1) return sum
    return sum + (Number(rule.probability) || 0)
  }, 0)
  const dynamicFallback = Math.max(0, Number((100 - used).toFixed(2)))
  return list
    .map((rule) => (isFallbackRule(rule) ? { ...rule, probability: dynamicFallback, status: 1 } : rule))
    .sort((a, b) => Number(isFallbackRule(a)) - Number(isFallbackRule(b)))
}

async function loadRules() {
  if (!activePool.value) return
  rulesLoading.value = true
  try {
    rules.value = normalizeRules((await blogApi.listPoolRules(activePool.value.id)) || [])
  } catch (e) {
    message.error(e.message || '加载规则失败')
  } finally {
    rulesLoading.value = false
  }
}

async function openRules(row) {
  activePool.value = row
  drawerVisible.value = true
  await loadRules()
}

async function tryDraw(row) {
  drawLoading.value = true
  try {
    const selected = await blogApi.tryDrawPool(row.id)
    const goods = goodsByCode.value[selected?.goodsCode]
    const label = selected?.fallback || selected?.goodsType === 'THANKS'
      ? '谢谢参与'
      : (goods ? `${goods.goodsName} (${selected.goodsCode})` : (selected?.goodsCode || '-'))
    message.success(`试抽结果：${label} · 概率 ${numberText(selected?.probability)}%`)
  } catch (e) {
    message.error(e.message || '试抽失败')
  } finally {
    drawLoading.value = false
  }
}

const ruleModalVisible = ref(false)
const ruleSaving = ref(false)
const isRuleEdit = computed(() => Boolean(ruleEditing.id))
const ruleEditing = reactive({
  id: null,
  businessCode: null,
  goodsCode: null,
  probability: null,
  stock: -1,
  sendQuantity: 1,
  limitScope: null,
  limitPeriod: null,
  limitCount: null,
  guaranteeScope: null,
  guaranteeCount: null,
  needReceive: 0,
  clearLimit: false,
  clearGuarantee: false,
  status: 1,
})

function resetRuleForm() {
  Object.assign(ruleEditing, {
    id: null,
    businessCode: null,
    goodsCode: null,
    probability: null,
    stock: -1,
    sendQuantity: 1,
    limitScope: null,
    limitPeriod: null,
    limitCount: null,
    guaranteeScope: null,
    guaranteeCount: null,
    needReceive: 0,
    clearLimit: false,
    clearGuarantee: false,
    status: 1,
  })
}

function openCreateRule() {
  resetRuleForm()
  ruleModalVisible.value = true
}

function openEditRule(row) {
  if (isFallbackRule(row)) {
    message.warning('系统默认「谢谢参与」规则不可修改')
    return
  }
  Object.assign(ruleEditing, {
    id: row.id,
    businessCode: row.businessCode || null,
    goodsCode: row.goodsCode,
    probability: Number(row.probability),
    stock: row.stock ?? -1,
    sendQuantity: row.sendQuantity ?? 1,
    limitScope: row.limitScope || null,
    limitPeriod: row.limitPeriod || null,
    limitCount: row.limitCount ?? null,
    guaranteeScope: row.guaranteeScope || null,
    guaranteeCount: row.guaranteeCount ?? null,
    needReceive: row.needReceive ?? 0,
    clearLimit: false,
    clearGuarantee: false,
    status: row.status ?? 1,
  })
  ruleModalVisible.value = true
}

function clearLimitFields() {
  ruleEditing.clearLimit = true
  ruleEditing.limitScope = null
  ruleEditing.limitPeriod = null
  ruleEditing.limitCount = null
}

function clearGuaranteeFields() {
  ruleEditing.clearGuarantee = true
  ruleEditing.guaranteeScope = null
  ruleEditing.guaranteeCount = null
}

// 清空后再重新填写时，复位清空标志，避免新值被忽略
watch(
  () => [ruleEditing.limitScope, ruleEditing.limitPeriod, ruleEditing.limitCount],
  (values) => {
    if (values.some((v) => v !== null && v !== undefined && v !== '')) ruleEditing.clearLimit = false
  },
)
watch(
  () => [ruleEditing.guaranteeScope, ruleEditing.guaranteeCount],
  (values) => {
    if (values.some((v) => v !== null && v !== undefined && v !== '')) ruleEditing.clearGuarantee = false
  },
)

function onStockInput(value) {
  const text = String(value ?? '').trim()
  if (text === '' || text === '-1') {
    ruleEditing.stock = -1
    return
  }
  const num = Number(text)
  if (Number.isInteger(num) && num >= 0) {
    ruleEditing.stock = num
  }
}

function validateRuleForm() {
  if (!ruleEditing.goodsCode) {
    message.warning('请选择奖品')
    return false
  }
  const prob = Number(ruleEditing.probability)
  if (!ruleEditing.probability || Number.isNaN(prob) || prob <= 0 || prob > 100) {
    message.warning('中奖概率必须大于 0 且不超过 100')
    return false
  }
  if (!isRuleEdit.value && prob > fallbackProbability.value + 0.0001) {
    message.warning(`剩余可配置概率仅 ${fallbackProbability.value}%，请先调整其他规则`)
    return false
  }
  if (ruleEditing.stock !== -1 && (ruleEditing.stock === null || ruleEditing.stock < 0)) {
    message.warning('库存需为不限制或非负整数')
    return false
  }
  const sendQuantity = Number(ruleEditing.sendQuantity)
  if (!Number.isInteger(sendQuantity) || sendQuantity < 1) {
    message.warning('每次发放数量必须为正整数')
    return false
  }
  const limitFields = [ruleEditing.limitScope, ruleEditing.limitPeriod, ruleEditing.limitCount]
  const limitCountFilled = limitFields.filter((v) => v !== null && v !== undefined && v !== '').length
  if (limitCountFilled > 0 && limitCountFilled !== 3) {
    message.warning('数量限制需同时选择维度、周期并填写数量，或全部留空')
    return false
  }
  const guaranteeFields = [ruleEditing.guaranteeScope, ruleEditing.guaranteeCount]
  const guaranteeCountFilled = guaranteeFields.filter((v) => v !== null && v !== undefined && v !== '').length
  if (guaranteeCountFilled > 0 && guaranteeCountFilled !== 2) {
    message.warning('保底抽奖次数需同时选择统计范围并填写次数，或全部留空')
    return false
  }
  return true
}

async function saveRule() {
  if (!validateRuleForm() || ruleSaving.value) return
  const payload = {
    businessCode: isRuleEdit.value ? ruleEditing.businessCode : activePool.value?.businessCode,
    probability: Number(ruleEditing.probability),
    stock: ruleEditing.stock,
    sendQuantity: Number(ruleEditing.sendQuantity),
    status: ruleEditing.status,
    limitScope: ruleEditing.limitScope,
    limitPeriod: ruleEditing.limitPeriod,
    limitCount: ruleEditing.limitCount,
    guaranteeScope: ruleEditing.guaranteeScope,
    guaranteeCount: ruleEditing.guaranteeCount,
    needReceive: ruleEditing.needReceive,
    clearLimit: ruleEditing.clearLimit,
    clearGuarantee: ruleEditing.clearGuarantee,
  }
  if (isRuleEdit.value) {
    payload.id = ruleEditing.id
  } else {
    payload.goodsCode = ruleEditing.goodsCode
  }
  ruleSaving.value = true
  try {
    if (isRuleEdit.value) {
      await blogApi.updatePoolRule(payload)
      message.success('规则已更新')
    } else {
      await blogApi.addPoolRule(activePool.value.id, payload)
      message.success('规则已添加')
    }
    ruleModalVisible.value = false
    await Promise.all([loadRules(), loadData()])
  } catch (e) {
    message.error(e.message || '保存失败')
  } finally {
    ruleSaving.value = false
  }
}

function confirmDeleteRule(row) {
  if (isFallbackRule(row)) {
    message.warning('系统默认「谢谢参与」规则不可删除')
    return
  }
  dialog.warning({
    title: '删除奖品规则',
    content: `确定删除奖品「${goodsByCode.value[row.goodsCode]?.goodsName || row.goodsCode}」的规则吗？其概率将归谢谢参与兜底。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.deletePoolRule(row.id)
        message.success('规则已删除')
        await Promise.all([loadRules(), loadData()])
      } catch (e) {
        message.error(e.message || '删除失败')
      }
    },
  })
}

function formatLimit(row) {
  if (!row.limitScope || !row.limitPeriod || !row.limitCount) return '不限'
  const scope = LIMIT_SCOPE_OPTIONS.find((item) => item.value === row.limitScope)?.label || row.limitScope
  const period = LIMIT_PERIOD_OPTIONS.find((item) => item.value === row.limitPeriod)?.label || row.limitPeriod
  return `${scope} · ${period} · ${row.limitCount}次`
}

function formatGuarantee(row) {
  if (!row.guaranteeScope || !row.guaranteeCount) return '无保底'
  const scope = GUARANTEE_SCOPE_OPTIONS.find((item) => item.value === row.guaranteeScope)?.label || row.guaranteeScope
  return `${scope} · ${row.guaranteeCount}次`
}

const ruleColumns = [
  {
    title: '奖品',
    key: 'goodsCode',
    render: (row) => {
      const goods = goodsByCode.value[row.goodsCode]
      const meta = GOODS_TYPE_MAP[row.goodsType || goods?.goodsType] || { label: row.goodsType, tagType: 'default' }
      return h('div', null, [
        h(NSpace, { align: 'center', size: 6 }, {
          default: () => [
            h('span', { style: 'font-weight:600;' }, cellText(goods?.goodsName || row.goodsCode, 160)),
            h(NTag, { size: 'tiny', bordered: false, type: meta.tagType }, { default: () => meta.label }),
          ],
        }),
        h('code', { style: 'font-size:12px;color:var(--text-3);' }, row.goodsCode),
      ])
    },
  },
  {
    title: '概率',
    key: 'probability',
    render: (row) => {
      const fallback = isFallbackRule(row)
      const prob = fallback ? fallbackProbability.value : row.probability
      return h(NSpace, { align: 'center', size: 6 }, {
        default: () => [
          h('span', { style: 'font-weight:600;' }, `${numberText(prob)}%`),
          fallback
            ? h(NTooltip, null, {
                trigger: () => h(NTag, { size: 'tiny', bordered: false, type: 'default' }, { default: () => '动态兜底' }),
                default: () => '按 100% 减去其他启用规则概率之和自动计算，不可修改',
              })
            : null,
        ],
      })
    },
  },
  {
    title: '库存（剩余/总）',
    key: 'remainStock',
    render: (row) => (row.remainStock === -1 || row.stock === -1)
      ? '不限制'
      : `${row.remainStock ?? '-'} / ${row.stock ?? '-'}`,
  },
  {
    title: '每次发放',
    key: 'sendQuantity',
    render: (row) => `× ${row.sendQuantity ?? 1}`,
  },
  {
    title: '数量限制',
    key: 'limitScope',
    render: (row) => cellText(formatLimit(row), 180),
  },
  {
    title: '保底抽奖次数',
    key: 'guaranteeScope',
    render: (row) => cellText(formatGuarantee(row), 180),
  },
  {
    title: '领取方式',
    key: 'needReceive',
    render: (row) => {
      const needReceive = isFallbackRule(row) ? 0 : (row.needReceive ?? 0)
      return h(NTag, { size: 'small', bordered: false, type: needReceive === 1 ? 'warning' : 'default' },
        { default: () => (needReceive === 1 ? '手动领取' : '中奖即发') })
    },
  },
  {
    title: '状态',
    key: 'status',
    render: (row) =>
      isFallbackRule(row)
        ? h(NTag, { size: 'small', bordered: false, type: 'success' }, { default: () => '启用 · 系统固定' })
        : h(NTag, { size: 'small', bordered: false, type: row.status === 1 ? 'success' : 'default' },
          { default: () => (row.status === 1 ? '启用' : '禁用') }),
  },
  {
    title: '操作',
    key: 'actions',
    render: (row) => {
      if (isFallbackRule(row)) {
        return h('span', { style: 'font-size:12px;color:var(--text-3);' }, '系统默认')
      }
      return h(NSpace, { size: 4 }, {
        default: () => [
          h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openEditRule(row) },
            { default: () => '编辑' }),
          h(NButton, { size: 'tiny', quaternary: true, type: 'error', onClick: () => confirmDeleteRule(row) },
            { default: () => '删除' }),
        ],
      })
    },
  },
]

onMounted(loadData)
</script>

<template>
  <div class="page">
    <PageHeader title="奖池管理" description="配置抽奖奖池、奖品概率、库存、每次发放数量、数量限制与保底抽奖次数；创建奖池时自动加入谢谢参与兜底规则">
      <template #actions>
        <n-button type="primary" @click="openCreatePool">
          <template #icon>
            <n-icon :component="AddOutline" />
          </template>
          新建奖池
        </n-button>
      </template>
    </PageHeader>

    <n-card :bordered="false" class="page-card">
      <div class="toolbar">
        <n-input
          v-model:value="keyword"
          placeholder="搜索奖池名称或编码"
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
        :columns="poolColumns"
        :data="pools"
        :loading="loading"
        :row-key="(row) => row.id"
        :bordered="false"
        :single-line="false"
      />
    </n-card>

    <!-- 奖池规则抽屉 -->
    <n-drawer v-model:show="drawerVisible" :width="980" placement="right">
      <n-drawer-content :title="`规则配置 · ${activePool?.poolName || activePool?.poolCode || ''}`" closable>
        <n-alert type="info" :bordered="false" class="rule-hint">
          用户规则概率总和不超过 100%，剩余概率自动归系统默认「谢谢参与」兜底（始终启用、不可修改或删除）；未达到保底抽奖次数的规则不参与抽取，其概率同样归谢谢参与。
          当前已配置 <strong>{{ usedProbability.toFixed(2) }}%</strong>，「谢谢参与」动态概率 <strong>{{ fallbackProbability.toFixed(2) }}%</strong>。
        </n-alert>
        <n-alert v-if="!goodsList.length" type="warning" :bordered="false" class="rule-hint">
          当前未查询到道具定义，页面只能显示奖品编码；系统内置「谢谢参与」不受影响，用户奖品请先在「道具管理」中配置。
        </n-alert>
        <div class="toolbar">
          <span class="tab-hint">奖池编码：<code>{{ activePool?.poolCode }}</code></span>
          <n-button type="primary" size="small" @click="openCreateRule">
            <template #icon>
              <n-icon :component="AddOutline" />
            </template>
            添加奖品规则
          </n-button>
          <n-tooltip trigger="hover">
            <template #trigger>
              <n-button quaternary circle @click="loadRules">
                <template #icon>
                  <n-icon :component="RefreshOutline" />
                </template>
              </n-button>
            </template>
            刷新规则
          </n-tooltip>
        </div>
        <n-data-table
          :columns="ruleColumns"
          :data="rules"
          :loading="rulesLoading"
          :row-key="(row) => row.id"
          :bordered="false"
          :single-line="false"
        />
      </n-drawer-content>
    </n-drawer>

    <!-- 新建 / 编辑奖池 -->
    <n-modal
      v-model:show="poolModalVisible"
      preset="card"
      :title="isPoolEdit ? '编辑奖池' : '新建奖池'"
      style="width: min(560px, 94vw)"
      :bordered="false"
    >
      <n-form label-placement="top">
        <div class="form-grid">
          <n-form-item label="奖池名称" required>
            <n-input v-model:value="poolEditing.poolName" placeholder="例如：每日抽奖" maxlength="128" />
          </n-form-item>
          <n-form-item label="有效期" style="grid-column: 1 / -1">
            <n-date-picker
              v-model:value="poolEditing.timeRange"
              type="datetimerange"
              clearable
              style="width: 100%"
            />
          </n-form-item>
        </div>
        <n-form-item label="状态">
          <n-switch v-model:value="poolEditing.status" :checked-value="1" :unchecked-value="0" />
          <span class="field-hint">关闭后前台无法从该奖池发奖</span>
        </n-form-item>
      </n-form>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="poolModalVisible = false">取消</n-button>
          <n-button type="primary" :loading="poolSaving" @click="savePool">保存</n-button>
        </div>
      </template>
    </n-modal>

    <!-- 新建 / 编辑规则 -->
    <n-modal
      v-model:show="ruleModalVisible"
      preset="card"
      :title="isRuleEdit ? '编辑奖品规则' : '添加奖品规则'"
      style="width: min(680px, 94vw)"
      :bordered="false"
    >
      <n-form label-placement="top">
        <div class="form-grid">
          <n-form-item label="奖品" required>
            <n-select
              v-model:value="ruleEditing.goodsCode"
              :options="availableGoodsOptions"
              :disabled="isRuleEdit"
              placeholder="请选择奖品（来自道具管理）"
              filterable
            />
          </n-form-item>
          <n-form-item label="中奖概率（%）" required>
            <n-input-number
              v-model:value="ruleEditing.probability"
              :min="0.01"
              :max="100"
              :precision="2"
              :step="0.01"
              :show-button="false"
              placeholder="0.01 ~ 100"
              style="width: 100%"
            />
          </n-form-item>
          <n-form-item label="库存">
            <n-input
              :value="ruleEditing.stock === -1 ? '' : String(ruleEditing.stock ?? '')"
              placeholder="不限制"
              @update:value="onStockInput"
            />
          </n-form-item>
          <n-form-item label="每次发放数量" required>
            <n-input-number v-model:value="ruleEditing.sendQuantity" :min="1" :show-button="false" style="width: 100%" />
          </n-form-item>
          <n-form-item label="领取方式">
            <n-select v-model:value="ruleEditing.needReceive" :options="RECEIVE_OPTIONS" />
          </n-form-item>
        </div>

        <div class="form-section">数量限制（全部留空表示不限）</div>
        <div class="form-grid">
          <n-form-item label="限制维度">
            <n-select v-model:value="ruleEditing.limitScope" :options="LIMIT_SCOPE_OPTIONS" clearable placeholder="不限" />
          </n-form-item>
          <n-form-item label="限制周期">
            <n-select v-model:value="ruleEditing.limitPeriod" :options="LIMIT_PERIOD_OPTIONS" clearable placeholder="不限" />
          </n-form-item>
          <n-form-item label="限制数量">
            <n-input-number v-model:value="ruleEditing.limitCount" :min="1" :show-button="false" placeholder="正整数" style="width: 100%" />
          </n-form-item>
          <n-form-item v-if="isRuleEdit" label="清空限制">
            <n-button size="small" quaternary @click="clearLimitFields">清空已配置的数量限制</n-button>
          </n-form-item>
        </div>

        <div class="form-section">保底抽奖次数（全部留空表示无保底）</div>
        <div class="form-grid">
          <n-form-item label="统计范围">
            <n-select v-model:value="ruleEditing.guaranteeScope" :options="GUARANTEE_SCOPE_OPTIONS" clearable placeholder="无保底" />
          </n-form-item>
          <n-form-item label="保底次数">
            <n-input-number v-model:value="ruleEditing.guaranteeCount" :min="1" :show-button="false" placeholder="正整数" style="width: 100%" />
          </n-form-item>
          <n-form-item v-if="isRuleEdit" label="清空保底">
            <n-button size="small" quaternary @click="clearGuaranteeFields">清空已配置的保底次数</n-button>
          </n-form-item>
        </div>
        <div class="field-hint">
          「全部参与用户累计」指奖池内所有用户抽满次数后本规则才参与概率抽取；「每个用户累计」指每个用户各自抽满次数后生效。未达门槛时概率归谢谢参与兜底。
        </div>

        <n-form-item v-if="isRuleEdit" label="状态" style="margin-top: 12px">
          <n-switch v-model:value="ruleEditing.status" :checked-value="1" :unchecked-value="0" />
        </n-form-item>
      </n-form>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="ruleModalVisible = false">取消</n-button>
          <n-button type="primary" :loading="ruleSaving" @click="saveRule">保存</n-button>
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

.field-hint {
  display: block;
  font-size: 12px;
  color: var(--text-3);
  margin-left: 10px;
  line-height: 1.5;
}

.tab-hint {
  font-size: 13px;
  color: var(--text-3);
  margin-right: auto;
}

.rule-hint {
  margin-bottom: 16px;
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
