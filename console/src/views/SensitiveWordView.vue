<script setup>
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NDivider,
  NForm,
  NFormItem,
  NInput,
  NModal,
  NSpace,
  NStatistic,
  NSwitch,
  NTag,
  useDialog,
  useMessage,
} from 'naive-ui'
import {
  AddOutline,
  CheckmarkCircleOutline,
  CloseCircleOutline,
  RefreshOutline,
  ShieldOutline,
} from '@vicons/ionicons5'
import PageHeader from '@/components/PageHeader.vue'
import { blogApi } from '@/api/blog'

const dialog = useDialog()
const message = useMessage()

// 已有分类（供新增/编辑/导入下拉选择，也可直接输入新类型）
const categories = ref([])
const categoryOptions = computed(() => categories.value.map((c) => ({ label: c, value: c })))
const NO_CATEGORY = '__UNCATEGORIZED__'
const filterCategoryOptions = computed(() => [
  { label: '未分类', value: NO_CATEGORY },
  ...categoryOptions.value,
])

async function loadCategories() {
  try {
    categories.value = await blogApi.sensitiveWordCategories()
  } catch {
    categories.value = []
  }
}
onMounted(loadCategories)

const loading = ref(false)
const rows = ref([])
const stats = reactive({ black: 0, white: 0 })
const keyword = ref('')
const activeType = ref('BLACK')
const onlyEnabled = ref(false)
const filterCategory = ref(null)

onMounted(loadData)

function switchType(type) {
  activeType.value = type
  loadData()
}

async function reloadEngine() {
  try {
    await blogApi.reloadSensitiveWords()
    message.success('词库已刷新，立即生效')
  } catch (e) {
    message.error(e.message)
  }
}

// ===== 新增 / 编辑弹窗 =====
const modalVisible = ref(false)
const saving = ref(false)
const editing = reactive({ id: null, word: '', wordType: 'BLACK', category: null, enabled: true, remark: '' })
const isEdit = computed(() => Boolean(editing.id))

function openCreate() {
  Object.assign(editing, { id: null, word: '', wordType: activeType.value, category: null, enabled: true, remark: '' })
  modalVisible.value = true
}

function openEdit(row) {
  Object.assign(editing, {
    id: row.id,
    word: row.word,
    wordType: row.wordType,
    category: row.category || null,
    enabled: row.enabled,
    remark: row.remark || '',
  })
  modalVisible.value = true
}

async function save() {
  if (!editing.word || !editing.word.trim()) {
    message.warning('请输入词内容')
    return
  }
  saving.value = true
  try {
    const payload = {
      word: editing.word.trim(),
      wordType: editing.wordType,
      category: editing.category || null,
      enabled: editing.enabled,
      remark: editing.remark || null,
    }
    if (isEdit.value) {
      await blogApi.updateSensitiveWord(editing.id, payload)
      message.success('已更新，需点击「刷新词库」后生效')
    } else {
      await blogApi.createSensitiveWord(payload)
      message.success('已新增，需点击「刷新词库」后生效')
    }
    modalVisible.value = false
    await loadData()
  } catch (error) {
    message.error(error.message)
  } finally {
    saving.value = false
  }
}

async function toggleEnabled(row, enabled) {
  try {
    await blogApi.toggleSensitiveWord(row.id, enabled)
    row.enabled = enabled
    message.success((enabled ? '已启用' : '已停用') + '，需点击「刷新词库」后生效')
  } catch (error) {
    message.error(error.message)
  }
}

// 一键启用/停用当前名单类型下的全部词（黑白名单分开）
function confirmSetAll(enabled) {
  const typeName = activeType.value === 'BLACK' ? '黑名单' : '白名单'
  dialog.warning({
    title: enabled ? '全部启用' : '全部停用',
    content: `确定将${typeName}下的全部词${enabled ? '启用' : '停用'}吗？变更後需点击「刷新词库」才会生效。`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        const count = await blogApi.setAllSensitiveWordsEnabled(activeType.value, enabled)
        message.success(`已${enabled ? '启用' : '停用'} ${count} 个词，需点击「刷新词库」后生效`)
        await loadData()
      } catch (error) {
        message.error(error.message)
      }
    },
  })
}

function confirmDelete(row) {
  dialog.warning({
    title: '删除敏感词',
    content: `确定删除「${row.word}」吗？删除后需点击「刷新词库」才会生效。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.deleteSensitiveWord(row.id)
        message.success('已删除')
        await loadData()
      } catch (error) {
        message.error(error.message)
      }
    },
  })
}

// 批量导入
const batchVisible = ref(false)
const batching = ref(false)
const importMode = ref('text')
const batchForm = reactive({ wordType: 'BLACK', category: null, text: '', remark: '' })
const txtFile = ref(null)
const fileInputRef = ref(null)

function resetTxtFile() {
  txtFile.value = null
  if (fileInputRef.value) fileInputRef.value.value = ''
}

function openBatch() {
  Object.assign(batchForm, { wordType: 'BLACK', category: null, text: '', remark: '' })
  importMode.value = 'text'
  resetTxtFile()
  batchVisible.value = true
}

function closeBatch() {
  batchVisible.value = false
  resetTxtFile()
}

function onTxtFileChange(event) {
  txtFile.value = event.target.files?.[0] || null
}

async function doBatchImport() {
  if (batching.value) return
  batching.value = true
  try {
    let count
    if (importMode.value === 'txt') {
      if (!txtFile.value) {
        message.warning('请选择 txt 文件')
        return
      }
      count = await blogApi.importSensitiveWordsTxt(txtFile.value, batchForm.wordType, batchForm.category || null, batchForm.remark || null)
    } else {
      const words = batchForm.text
        .split(/[\n,，]/)
        .map((w) => w.trim())
        .filter(Boolean)
      if (!words.length) {
        message.warning('请至少输入一个词')
        return
      }
      count = await blogApi.batchImportSensitiveWords({
        wordType: batchForm.wordType,
        category: batchForm.category || null,
        words,
        remark: batchForm.remark || null,
      })
    }
    message.success(`成功导入 ${count} 个词，需点击「刷新词库」后生效`)
    closeBatch()
    await loadData()
  } catch (error) {
    message.error(error.message)
  } finally {
    batching.value = false
  }
}

// 文本检测
const checkVisible = ref(false)
const checkText = ref('')
const checkResult = ref(null)
const checking = ref(false)

async function doCheck() {
  if (!checkText.value.trim()) {
    message.warning('请输入待检测文本')
    return
  }
  checking.value = true
  try {
    checkResult.value = await blogApi.checkSensitiveText(checkText.value)
  } catch (error) {
    message.error(error.message)
  } finally {
    checking.value = false
  }
}

// 列表加载
async function loadData() {
  loading.value = true
  try {
    const [list, s] = await Promise.all([
      blogApi.listSensitiveWords({
        wordType: activeType.value,
        category: filterCategory.value === NO_CATEGORY ? undefined : filterCategory.value || undefined,
        uncategorized: filterCategory.value === NO_CATEGORY ? true : undefined,
        keyword: keyword.value.trim() || undefined,
        enabledOnly: onlyEnabled.value || undefined,
      }),
      blogApi.sensitiveWordStats(),
    ])
    rows.value = Array.isArray(list) ? list : []
    stats.black = s?.black ?? 0
    stats.white = s?.white ?? 0
  } catch (error) {
    message.error(error.message)
  } finally {
    loading.value = false
  }
}

const columns = [
  { title: '词内容', key: 'word', minWidth: 160, ellipsis: { tooltip: true } },
  {
    title: '类型',
    key: 'wordType',
    width: 100,
    render: (row) =>
      h(
        NTag,
        { size: 'small', bordered: false, type: row.wordType === 'BLACK' ? 'error' : 'success' },
        { default: () => (row.wordType === 'BLACK' ? '黑名单' : '白名单') },
      ),
  },
  {
    title: '分类',
    key: 'category',
    width: 110,
    ellipsis: { tooltip: true },
    render: (row) => (row.category ? h(NTag, { size: 'small', bordered: false }, { default: () => row.category }) : '-'),
  },
  {
    title: '状态',
    key: 'enabled',
    width: 110,
    render: (row) =>
      h(NSwitch, {
        size: 'small',
        value: row.enabled,
        'onUpdate:value': (v) => toggleEnabled(row, v),
      }),
  },
  { title: '备注', key: 'remark', minWidth: 140, ellipsis: { tooltip: true }, render: (row) => row.remark || '-' },
  {
    title: '更新时间',
    key: 'updateTime',
    width: 170,
    render: (row) => (row.updateTime ? String(row.updateTime).replace('T', ' ').slice(0, 19) : '-'),
  },
  {
    title: '操作',
    key: 'actions',
    width: 130,
    render: (row) =>
      h(NSpace, { size: 4 }, {
        default: () => [
          h(NButton, { size: 'tiny', quaternary: true, type: 'primary', onClick: () => openEdit(row) }, { default: () => '编辑' }),
          h(NButton, { size: 'tiny', quaternary: true, type: 'error', onClick: () => confirmDelete(row) }, { default: () => '删除' }),
        ],
      }),
  },
]
</script>

<template>
  <div class="page">
    <PageHeader title="敏感词管理" description="维护黑/白名单词库，变更後需点击「刷新词库」才会生效">
      <template #actions>
        <n-space>
          <n-button secondary @click="checkVisible = true">
            <template #icon><n-icon :component="ShieldOutline" /></template>
            文本检测
          </n-button>
          <n-button secondary @click="reloadEngine">
            <template #icon><n-icon :component="RefreshOutline" /></template>
            刷新词库
          </n-button>
        </n-space>
      </template>
    </PageHeader>

    <n-space size="large" class="stat-row">
      <n-card :bordered="false" class="stat-card">
        <n-statistic label="黑名单" :value="stats.black">
          <template #prefix><n-icon :component="CloseCircleOutline" color="#e8808a" /></template>
        </n-statistic>
      </n-card>
      <n-card :bordered="false" class="stat-card">
        <n-statistic label="白名单" :value="stats.white">
          <template #prefix><n-icon :component="CheckmarkCircleOutline" color="#63e2b7" /></template>
        </n-statistic>
      </n-card>
    </n-space>

    <n-card :bordered="false" class="page-card">
      <div class="toolbar">
        <n-space>
          <n-button
            :type="activeType === 'BLACK' ? 'primary' : 'default'"
            @click="switchType('BLACK')"
          >黑名单</n-button>
          <n-button
            :type="activeType === 'WHITE' ? 'primary' : 'default'"
            @click="switchType('WHITE')"
          >白名单</n-button>
          <n-divider vertical />
          <n-button size="small" type="success" ghost @click="confirmSetAll(true)">全部启用</n-button>
          <n-button size="small" type="warning" ghost @click="confirmSetAll(false)">全部停用</n-button>
        </n-space>
        <n-space>
          <n-input
            v-model:value="keyword"
            placeholder="搜索词内容"
            clearable
            style="width: 200px"
            @keyup.enter="loadData"
          />
          <n-select
            v-model:value="filterCategory"
            :options="filterCategoryOptions"
            placeholder="全部分类"
            clearable
            filterable
            style="width: 140px"
            @update:value="loadData"
          />
          <n-button secondary @click="loadData">查询</n-button>
          <n-checkbox v-model:checked="onlyEnabled" @update:checked="loadData">仅启用</n-checkbox>
          <n-button type="primary" @click="openBatch">批量导入</n-button>
          <n-button type="primary" @click="openCreate">
            <template #icon><n-icon :component="AddOutline" /></template>
            新增
          </n-button>
        </n-space>
      </div>

      <n-data-table
        :columns="columns"
        :data="rows"
        :loading="loading"
        :bordered="false"
        :row-key="(row) => row.id"
        :pagination="{ pageSize: 15, showSizePicker: true, pageSizes: [15, 30, 50] }"
      />
    </n-card>

    <!-- 新增/编辑弹窗 -->
    <n-modal v-model:show="modalVisible" preset="card" :title="isEdit ? '编辑词' : '新增词'" style="width: 460px">
      <n-form label-placement="left" label-width="80">
        <n-form-item label="词内容" required>
          <n-input v-model:value="editing.word" placeholder="输入敏感词或豁免词" />
        </n-form-item>
        <n-form-item label="名单类型">
          <n-radio-group v-model:value="editing.wordType">
            <n-radio value="BLACK">黑名单</n-radio>
            <n-radio value="WHITE">白名单</n-radio>
          </n-radio-group>
        </n-form-item>
        <n-form-item label="分类">
          <n-select
            v-model:value="editing.category"
            :options="categoryOptions"
            placeholder="选择已有分类或输入新分类"
            filterable
            tag
            clearable
          />
        </n-form-item>
        <n-form-item label="启用">
          <n-switch v-model:value="editing.enabled" />
        </n-form-item>
        <n-form-item label="备注">
          <n-input v-model:value="editing.remark" placeholder="来源/说明（可选）" />
        </n-form-item>
      </n-form>
      <template #footer>
        <n-space justify="end">
          <n-button @click="modalVisible = false">取消</n-button>
          <n-button type="primary" :loading="saving" @click="save">保存</n-button>
        </n-space>
      </template>
    </n-modal>

    <!-- 批量导入弹窗 -->
    <n-modal v-model:show="batchVisible" preset="card" title="批量导入" style="width: 520px">
      <n-form label-placement="left" label-width="80">
        <n-form-item label="导入到">
          <n-radio-group v-model:value="batchForm.wordType">
            <n-radio value="BLACK">黑名单</n-radio>
            <n-radio value="WHITE">白名单</n-radio>
          </n-radio-group>
        </n-form-item>
        <n-form-item label="分类">
          <n-select
            v-model:value="batchForm.category"
            :options="categoryOptions"
            placeholder="选择已有分类或输入新分类"
            filterable
            tag
            clearable
          />
        </n-form-item>
        <n-form-item label="导入方式">
          <n-radio-group v-model:value="importMode">
            <n-radio value="text">粘贴文本</n-radio>
            <n-radio value="txt">上传 TXT 文件</n-radio>
          </n-radio-group>
        </n-form-item>
        <n-form-item v-if="importMode === 'text'" label="词列表">
          <n-input
            v-model:value="batchForm.text"
            type="textarea"
            :rows="8"
            placeholder="每行一个词，或用逗号分隔；自动去重去空"
          />
        </n-form-item>
        <n-form-item v-else label="选择文件">
          <div class="txt-upload">
            <input ref="fileInputRef" type="file" accept=".txt,text/plain" @change="onTxtFileChange" />
            <div v-if="txtFile" class="txt-file-name">已选择：{{ txtFile.name }}</div>
            <div v-else class="txt-file-hint">选择 .txt 文件，每行一个词；后端自动去重并跳过已存在的词</div>
          </div>
        </n-form-item>
        <n-form-item label="备注">
          <n-input v-model:value="batchForm.remark" placeholder="可选" />
        </n-form-item>
      </n-form>
      <template #footer>
        <n-space justify="end">
          <n-button :disabled="batching" @click="closeBatch">取消</n-button>
          <n-button type="primary" :loading="batching" :disabled="batching" @click="doBatchImport">导入</n-button>
        </n-space>
      </template>
    </n-modal>

    <!-- 文本检测弹窗 -->
    <n-modal v-model:show="checkVisible" preset="card" title="敏感词文本检测" style="width: 560px">
      <n-form label-placement="top">
        <n-form-item label="待检测文本">
          <n-input v-model:value="checkText" type="textarea" :rows="4" placeholder="输入一段文本，验证是否命中敏感词" />
        </n-form-item>
        <n-button type="primary" :loading="checking" @click="doCheck">开始检测</n-button>
      </n-form>
      <div v-if="checkResult" class="check-result">
        <div class="check-line">是否命中：<strong :class="checkResult.hit ? 'hit' : 'pass'">{{ checkResult.hit ? '命中敏感词' : '未命中' }}</strong></div>
        <div class="check-line">命中词：<span v-if="checkResult.words?.length">{{ checkResult.words.join('、') }}</span><span v-else>无</span></div>
        <div class="check-line">脱敏结果：{{ checkResult.replaced }}</div>
      </div>
      <template #footer>
        <n-space justify="end">
          <n-button @click="checkVisible = false">关闭</n-button>
        </n-space>
      </template>
    </n-modal>
  </div>
</template>

<style scoped>
.stat-row { margin-bottom: 16px; }
.stat-card { flex: 1; min-width: 180px; }
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}
.txt-upload { width: 100%; font-size: 13px; }
.txt-upload input[type='file'] { max-width: 100%; }
.txt-file-name { margin-top: 8px; color: var(--text-1); }
.txt-file-hint { margin-top: 8px; color: var(--text-3); }
.check-result {
  margin-top: 16px;
  padding: 14px;
  border-radius: 8px;
  background: var(--bg-subtle);
  border: 1px solid var(--border);
}
.check-line { padding: 4px 0; font-size: 13px; color: var(--text-2); }
.check-line .hit { color: #e8808a; }
.check-line .pass { color: #63e2b7; }
</style>
