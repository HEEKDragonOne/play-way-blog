<script setup>
import { computed, h, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NDataTable,
  NIcon,
  NInput,
  NSelect,
  NSpace,
  NTag,
  useDialog,
  useMessage,
} from 'naive-ui'
import {
  AddOutline,
  CloudUploadOutline,
  CreateOutline,
  SearchOutline,
  TrashOutline,
} from '@vicons/ionicons5'
import dayjs from 'dayjs'
import PageHeader from '@/components/PageHeader.vue'
import { blogApi, resolveImageUrl } from '@/api/blog'
import { useContentStore } from '@/stores/content'

const router = useRouter()
const content = useContentStore()
const dialog = useDialog()
const message = useMessage()

const fileInput = ref(null)
const importing = ref(false)

function openImport() {
  fileInput.value?.click()
}

/** 去掉 YAML 值外的引号 */
function unquote(value) {
  let text = String(value ?? '').trim()
  if (
    (text.startsWith('"') && text.endsWith('"')) ||
    (text.startsWith("'") && text.endsWith("'"))
  ) {
    text = text.slice(1, -1)
  }
  return text
}

/** 解析标量或 [a, b] 形式的行内数组 */
function parseScalar(raw) {
  let text = String(raw ?? '').trim()
  if (!text) return ''
  text = text.replace(/\s+#.*$/, '').trim()
  if (text.startsWith('[') && text.endsWith(']')) {
    return text.slice(1, -1).split(',').map(unquote).filter(Boolean)
  }
  return unquote(text)
}

function toStringArray(value) {
  if (Array.isArray(value)) return value.map(unquote).filter(Boolean)
  return String(value ?? '')
    .split(/[,，]/)
    .map(unquote)
    .filter(Boolean)
}

/** 解析文章开头的 YAML front matter，无 front matter 时整篇都作为正文 */
function parseFrontMatter(text) {
  const normalized = String(text ?? '').replace(/^\uFEFF/, '').replace(/\r\n?/g, '\n')
  const match = /^---\s*\n([\s\S]*?)\n---\s*(?:\n|$)/.exec(normalized)
  if (!match) return { meta: {}, body: normalized }

  const meta = {}
  const lines = match[1].split('\n')
  for (let i = 0; i < lines.length; i++) {
    const line = lines[i]
    if (!line.trim() || /^\s*#/.test(line)) continue
    const pair = /^([A-Za-z_][\w-]*)\s*:\s*(.*)$/.exec(line)
    if (!pair) continue
    const key = pair[1].toLowerCase().replace(/[_-]/g, '')
    const raw = pair[2].trim()
    if (raw) {
      meta[key] = parseScalar(raw)
      continue
    }
    const values = []
    let next = i + 1
    while (next < lines.length && /^\s*-\s+/.test(lines[next])) {
      values.push(unquote(lines[next].replace(/^\s*-\s+/, '')))
      next++
    }
    meta[key] = values.length ? values : ''
    i = next - 1
  }
  return { meta, body: normalized.slice(match[0].length) }
}

function firstHeading(text) {
  const match = /^#\s+(.+)$/m.exec(text)
  return match ? unquote(match[1]) : ''
}

function firstExcerpt(text) {
  for (const line of text.split('\n')) {
    const raw = line.trim()
    if (!raw || /^#/.test(raw) || /^---$/.test(raw)) continue
    const plain = raw
      .replace(/^>\s?/, '')
      .replace(/!\[[^\]]*\]\([^)]*\)/g, '')
      .replace(/\[([^\]]+)\]\([^)]*\)/g, '$1')
      .replace(/[*_`~]/g, '')
      .trim()
    if (plain) return plain.slice(0, 180)
  }
  return ''
}

function normalizeDate(value, fileName, lastModified) {
  let candidate = String(value ?? '').trim()
  if (!candidate) {
    const match = /^(\d{4}-\d{2}-\d{2})/.exec(fileName)
    if (match) candidate = match[1]
  }
  const date = candidate ? dayjs(candidate) : dayjs(lastModified || undefined)
  return date.isValid() ? date.format('YYYY-MM-DD HH:mm:ss') : dayjs().format('YYYY-MM-DD HH:mm:ss')
}

function normalizeStatus(value) {
  const text = String(value ?? '').toLowerCase()
  if (['publish', 'published', '发布', '已发布'].includes(text)) return 'published'
  if (['unpublished', '未发布'].includes(text)) return 'unpublished'
  if (['offline', '下架', '已下架'].includes(text)) return 'offline'
  return 'draft'
}

function toBool(value, fallback = false) {
  if (value === undefined || value === null || value === '') return fallback
  if (typeof value === 'boolean') return value
  return ['true', '1', 'yes', 'y', '是'].includes(String(value).toLowerCase())
}

function parseMarkdownArticle(text, fileName, lastModified) {
  const { meta, body } = parseFrontMatter(text)
  const content = body.trim()
  return {
    title: unquote(meta.title || meta.name || firstHeading(content) || fileName.replace(/\.markdown$|\.md$/i, '')),
    content,
    excerpt: unquote(meta.excerpt || meta.description || meta.summary || firstExcerpt(content)),
    date: normalizeDate(meta.date || meta.publishdate || meta.published || meta.updated, fileName, lastModified),
    categories: toStringArray(meta.categories || meta.category),
    tags: toStringArray(meta.tags || meta.tag),
    indexImg: unquote(meta.indeximg || meta.cover || meta.image || meta.thumbnail || ''),
    bannerImg: unquote(meta.bannerimg || ''),
    author: unquote(meta.author || ''),
    sticky: toBool(meta.sticky ?? meta.top),
    categoryBar: toBool(meta.categorybar),
    status: normalizeStatus(meta.status || meta.state),
  }
}

/** 按「父 / 子」路径确保分类存在，返回最后一层的 ID */
async function ensureCategoryPath(path, categories) {
  let parentId = 0
  let lastId = null
  let created = false
  for (const name of String(path ?? '').split('/').map((item) => item.trim()).filter(Boolean)) {
    let found = categories.find(
      (item) => item.name === name && Number(item.parentId || 0) === Number(parentId || 0),
    )
    if (!found) {
      const id = await blogApi.createCategory({ name, parentId, description: '', sort: 0 })
      found = { id: Number(id), name, parentId }
      categories.push(found)
      created = true
    }
    lastId = found.id
    parentId = found.id
  }
  return { id: lastId, created }
}

async function ensureTag(name, tags) {
  const trimmed = String(name ?? '').trim()
  if (!trimmed) return { id: null, created: false }
  let found = tags.find((item) => item.name === trimmed)
  if (!found) {
    const id = await blogApi.createTag({ name: trimmed })
    found = { id: Number(id), name: trimmed }
    tags.push(found)
    return { id: found.id, created: true }
  }
  return { id: found.id, created: false }
}

async function onImportFiles(event) {
  const files = Array.from(event.target.files || []).filter(
    (file) => /\.(md|markdown)$/i.test(file.name) || file.type === 'text/markdown',
  )
  event.target.value = ''
  if (!files.length) {
    message.warning('请选择 .md 或 .markdown 文件')
    return
  }

  importing.value = true
  const localCategories = [...content.categories]
  const localTags = [...content.tags]
  let taxonomyChanged = false
  let success = 0
  const failures = []

  for (const file of files) {
    try {
      const parsed = parseMarkdownArticle(await file.text(), file.name, file.lastModified)
      if (!parsed.title) throw new Error('未识别到标题')
      if (!parsed.content) throw new Error('正文为空')

      const categoryIds = []
      for (const path of parsed.categories) {
        const result = await ensureCategoryPath(path, localCategories)
        if (result.created) taxonomyChanged = true
        if (result.id != null) categoryIds.push(result.id)
      }
      const tagIds = []
      for (const name of parsed.tags) {
        const result = await ensureTag(name, localTags)
        if (result.created) taxonomyChanged = true
        if (result.id != null) tagIds.push(result.id)
      }

      const result = await content.saveArticle({
        title: parsed.title,
        excerpt: parsed.excerpt,
        content: parsed.content,
        categoryIds,
        tagIds,
        indexImg: parsed.indexImg,
        bannerImg: parsed.bannerImg || '/img/default.png',
        author: parsed.author,
        sticky: parsed.sticky,
        categoryBar: parsed.categoryBar,
        status: parsed.status,
        date: parsed.date,
      })
      if (!result.ok) throw new Error(result.message || '保存失败')
      success++
    } catch (error) {
      failures.push(`${file.name}：${error?.message || error}`)
    }
  }

  if (taxonomyChanged) {
    await Promise.all([content.loadCategories(true), content.loadTags(true)])
  }
  await content.loadArticles(true)
  importing.value = false

  if (success) message.success(`已导入 ${success} 篇`)
  if (failures.length) {
    console.error('[Markdown 导入失败]', failures)
    message.error(`${failures.length} 个文件导入失败，详情见控制台`)
  }
}

onMounted(() => {
  // 列表需展示分类路径与标签名，按需加载文章/分类/标签
  Promise.all([content.loadArticles(), content.loadCategories(), content.loadTags()])
})

const keyword = ref('')
const categoryFilter = ref(null)
const statusFilter = ref(null)

const statusOptions = [
  { label: '草稿', value: 'draft' },
  { label: '未发布', value: 'unpublished' },
  { label: '已发布', value: 'published' },
  { label: '已下架', value: 'offline' },
]

const STATUS_LABELS = {
  draft: '草稿',
  unpublished: '未发布',
  published: '已发布',
  offline: '已下架',
}

const STATUS_TYPES = {
  draft: 'warning',
  unpublished: 'info',
  published: 'success',
  offline: 'error',
}

function categoryPathOf(category) {
  const names = [category.name]
  let parentId = category.parentId
  while (parentId) {
    const parent = content.categories.find((item) => item.id === parentId)
    if (!parent) break
    names.unshift(parent.name)
    parentId = parent.parentId
  }
  return names.join(' / ')
}

const categoryOptions = computed(() =>
  content.categories.map((item) => ({
    label: categoryPathOf(item),
    value: item.id,
  })),
)

const filteredArticles = computed(() =>
  content.sortedArticles.filter((article) => {
    const text = keyword.value.trim().toLowerCase()
    const matchKeyword =
      !text ||
      article.title.toLowerCase().includes(text) ||
      article.ltUuid.includes(text) ||
      (article.excerpt || '').toLowerCase().includes(text)
    const matchCategory =
      !categoryFilter.value || (article.categoryIds || []).includes(categoryFilter.value)
    const matchStatus = !statusFilter.value || article.status === statusFilter.value
    return matchKeyword && matchCategory && matchStatus
  }),
)

const pagination = reactive({
  page: 1,
  pageSize: 10,
  showSizePicker: true,
  pageSizes: [10, 20, 50],
  onChange: (page) => {
    pagination.page = page
  },
  onUpdatePageSize: (size) => {
    pagination.pageSize = size
    pagination.page = 1
  },
})

function resetFilters() {
  keyword.value = ''
  categoryFilter.value = null
  statusFilter.value = null
  pagination.page = 1
}

function confirmDelete(article) {
  dialog.warning({
    title: '删除文章',
    content: `确定删除《${article.title}》吗？此操作不可恢复。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      const result = await content.deleteArticle(article.id)
      if (!result.ok) {
        message.error(result.message)
      } else {
        message.success('文章已删除')
      }
    },
  })
}

const columns = [
  {
    title: '封面',
    key: 'indexImg',
    width: 92,
    render: (row) =>
      resolveImageUrl(row.indexImg)
        ? h('img', { src: resolveImageUrl(row.indexImg), class: 'cover-thumb', alt: row.title })
        : h('div', { class: 'cover-thumb cover-placeholder' }, '无图'),
  },
  {
    title: '标题',
    key: 'title',
    width: 300,
    ellipsis: { tooltip: true },
    render: (row) =>
      h('div', { class: 'table-title' }, [
        row.title,
        row.sticky
          ? h(NTag, { size: 'tiny', type: 'info', bordered: false }, { default: () => '置顶' })
          : null,
      ]),
  },
  {
    title: '分类',
    key: 'category',
    width: 140,
    ellipsis: { tooltip: true },
    render: (row) => content.categoryPath(row.categoryIds) || '未分类',
  },
  {
    title: '标签',
    key: 'tags',
    width: 160,
    render: (row) => {
      const names = (row.tagIds || []).map((id) => content.tagName(id)).filter(Boolean)
      const visible = names.slice(0, 2)
      return h(
        NSpace,
        { size: 4 },
        {
          default: () => [
            ...visible.map((name) =>
              h(NTag, { size: 'tiny', bordered: false }, { default: () => name }),
            ),
            names.length > 2
              ? h(NTag, { size: 'tiny', bordered: false }, { default: () => `+${names.length - 2}` })
              : null,
          ],
        },
      )
    },
  },
  {
    title: '状态',
    key: 'status',
    width: 92,
    render: (row) =>
      h(
        NTag,
        {
          size: 'small',
          bordered: false,
          type: STATUS_TYPES[row.status] || 'default',
        },
        { default: () => STATUS_LABELS[row.status] || row.status },
      ),
  },
  {
    title: '更新时间',
    key: 'updated',
    width: 170,
    render: (row) => dayjs(row.updated || row.date).format('YYYY-MM-DD HH:mm:ss'),
  },
  {
    title: '操作',
    key: 'actions',
    width: 120,
    render: (row) =>
      h(NSpace, { size: 4 }, {
        default: () => [
          h(
            NButton,
            {
              size: 'tiny',
              quaternary: true,
              type: 'primary',
              onClick: () => router.push(`/articles/${row.id}/edit`),
            },
            { icon: () => h(NIcon, { component: CreateOutline }), default: () => '编辑' },
          ),
          h(
            NButton,
            {
              size: 'tiny',
              quaternary: true,
              type: 'error',
              onClick: () => confirmDelete(row),
            },
            { icon: () => h(NIcon, { component: TrashOutline }), default: () => '删除' },
          ),
        ],
      }),
  },
]
</script>

<template>
  <div class="page">
    <PageHeader title="文章管理" description="维护博客文章、草稿与发布状态">
      <template #actions>
        <n-button quaternary :loading="importing" @click="openImport">
          <template #icon>
            <n-icon :component="CloudUploadOutline" />
          </template>
          导入 MD
        </n-button>
        <n-button type="primary" @click="router.push('/articles/new')">
          <template #icon>
            <n-icon :component="AddOutline" />
          </template>
          新建文章
        </n-button>
        <input
          ref="fileInput"
          type="file"
          accept=".md,.markdown,text/markdown,text/plain"
          multiple
          class="import-file-input"
          @change="onImportFiles"
        />
      </template>
    </PageHeader>

    <p class="import-hint">
      支持导入 .md / .markdown 文件；可识别 front matter 中的 title、date、categories、tags、excerpt、cover 等字段，分类和标签不存在时会自动创建。
    </p>

    <n-card :bordered="false" class="page-card">
      <div class="filter-bar">
        <n-input
          v-model:value="keyword"
          clearable
          placeholder="搜索标题、业务ID或摘要"
          style="width: 260px"
        >
          <template #prefix>
            <n-icon :component="SearchOutline" />
          </template>
        </n-input>
        <n-select
          v-model:value="categoryFilter"
          clearable
          :options="categoryOptions"
          placeholder="全部分类"
          style="width: 180px"
        />
        <n-select
          v-model:value="statusFilter"
          clearable
          :options="statusOptions"
          placeholder="全部状态"
          style="width: 140px"
        />
        <n-button quaternary @click="resetFilters">重置</n-button>
        <span class="result-count">共 {{ filteredArticles.length }} 篇</span>
      </div>
    </n-card>

    <n-card :bordered="false" class="page-card">
      <n-data-table
        :columns="columns"
        :data="filteredArticles"
        :pagination="pagination"
        :row-key="(row) => row.id"
        :bordered="false"
        :single-line="true"
      />
    </n-card>
  </div>
</template>

<style scoped>
.import-file-input {
  display: none;
}

.import-hint {
  margin: -4px 0 16px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-3);
}

.result-count {
  margin-left: auto;
  font-size: 12px;
  color: var(--text-3);
}

.cover-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  color: var(--text-3);
}

.table-title {
  display: flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>
