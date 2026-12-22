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
  NModal,
  NSelect,
  NSpace,
  NTag,
  useDialog,
  useMessage,
} from 'naive-ui'
import {
  AddOutline,
  FolderOpenOutline,
} from '@vicons/ionicons5'
import PageHeader from '@/components/PageHeader.vue'
import { useContentStore } from '@/stores/content'

const content = useContentStore()
const dialog = useDialog()
const message = useMessage()

onMounted(() => {
  // 分类列表 + 各类文章数（文章数基于文章数据计算）
  Promise.all([content.loadCategories(), content.loadArticles()])
})

const modalVisible = ref(false)
const editing = reactive({
  id: '',
  name: '',
  parentId: null,
  description: '',
})

const isEdit = computed(() => Boolean(editing.id))

const orderedCategories = computed(() => {
  const rows = []
  const walk = (parentId, depth) => {
    content.categories
      .filter((item) => item.parentId === parentId)
      .forEach((item) => {
        rows.push({ ...item, depth })
        walk(item.id, depth + 1)
      })
  }
  walk(null, 0)
  return rows
})

function fullPath(category) {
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

const parentOptions = computed(() => {
  const excluded = editing.id
    ? new Set(content.categoryIdsWithChildren(editing.id))
    : new Set()
  return content.categories
    .filter((item) => !excluded.has(item.id))
    .map((item) => ({ label: fullPath(item), value: item.id }))
})

function openCreate() {
  Object.assign(editing, { id: '', name: '', parentId: null, description: '' })
  modalVisible.value = true
}

function openEdit(row) {
  Object.assign(editing, {
    id: row.id,
    name: row.name,
    parentId: row.parentId,
    description: row.description || '',
  })
  modalVisible.value = true
}

async function save() {
  const result = await content.saveCategory({ ...editing })
  if (!result.ok) {
    message.error(result.message)
    return
  }
  message.success(isEdit.value ? '分类已更新' : '分类已创建')
  modalVisible.value = false
}

function confirmDelete(row) {
  dialog.warning({
    title: '删除分类',
    content: `确定删除分类「${row.name}」吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      const result = await content.deleteCategory(row.id)
      if (!result.ok) {
        message.warning(result.message)
      } else {
        message.success('分类已删除')
      }
    },
  })
}

const columns = [
  {
    title: '分类名称',
    key: 'name',
    minWidth: 220,
    render: (row) =>
      h(
        'div',
        { style: `display:flex;align-items:center;padding-left:${row.depth * 20}px` },
        [
          h(NIcon, { component: FolderOpenOutline, size: 16, color: '#f2a65a' }),
          h('span', { style: 'margin-left:8px;font-weight:500' }, row.name),
        ],
      ),
  },
  {
    title: '父级',
    key: 'parentId',
    width: 160,
    render: (row) => {
      if (!row.parentId) return '一级分类'
      const parent = content.categories.find((item) => item.id === row.parentId)
      return parent ? fullPath(parent) : '-'
    },
  },
  {
    title: '文章数',
    key: 'count',
    width: 110,
    render: (row) =>
      h(
        NTag,
        { size: 'small', bordered: false, type: content.articleCountByCategory(row.id) ? 'info' : 'default' },
        { default: () => `${content.articleCountByCategory(row.id)} 篇` },
      ),
  },
  {
    title: '描述',
    key: 'description',
    render: (row) => row.description || '-',
  },
  {
    title: '操作',
    key: 'actions',
    width: 150,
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
</script>

<template>
  <div class="page">
    <PageHeader title="分类管理" description="按层级组织文章分类，前台分类页会同步展示">
      <template #actions>
        <n-button type="primary" @click="openCreate">
          <template #icon>
            <n-icon :component="AddOutline" />
          </template>
          新建分类
        </n-button>
      </template>
    </PageHeader>

    <n-card :bordered="false" class="page-card">
      <n-data-table
        :columns="columns"
        :data="orderedCategories"
        :row-key="(row) => row.id"
        :bordered="false"
        :single-line="false"
      />
    </n-card>

    <n-modal
      v-model:show="modalVisible"
      preset="card"
      :title="isEdit ? '编辑分类' : '新建分类'"
      style="width: min(520px, 92vw)"
      :bordered="false"
    >
      <n-form label-placement="top">
        <n-form-item label="分类名称" required>
          <n-input v-model:value="editing.name" placeholder="例如：前端" @keyup.enter="save" />
        </n-form-item>
        <n-form-item label="父级分类">
          <n-select
            v-model:value="editing.parentId"
            :options="parentOptions"
            clearable
            placeholder="留空表示一级分类"
          />
        </n-form-item>
        <n-form-item label="描述">
          <n-input
            v-model:value="editing.description"
            type="textarea"
            :autosize="{ minRows: 2, maxRows: 4 }"
            placeholder="用于分类页描述"
          />
        </n-form-item>
      </n-form>
      <template #footer>
        <div class="modal-footer">
          <n-button @click="modalVisible = false">取消</n-button>
          <n-button type="primary" @click="save">保存</n-button>
        </div>
      </template>
    </n-modal>
  </div>
</template>

<style scoped>
.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
