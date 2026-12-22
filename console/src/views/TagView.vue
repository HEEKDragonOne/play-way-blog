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
  NSpace,
  NTag,
  useDialog,
  useMessage,
} from 'naive-ui'
import { AddOutline, PricetagsOutline } from '@vicons/ionicons5'
import PageHeader from '@/components/PageHeader.vue'
import { useContentStore } from '@/stores/content'

const content = useContentStore()
const dialog = useDialog()
const message = useMessage()

onMounted(() => {
  // 标签列表 + 各标签文章数（文章数基于文章数据计算）
  Promise.all([content.loadTags(), content.loadArticles()])
})

const modalVisible = ref(false)
const editing = reactive({ id: '', name: '' })
const isEdit = computed(() => Boolean(editing.id))

function openCreate() {
  Object.assign(editing, { id: '', name: '' })
  modalVisible.value = true
}

function openEdit(row) {
  Object.assign(editing, { id: row.id, name: row.name })
  modalVisible.value = true
}

async function save() {
  const result = await content.saveTag({ ...editing })
  if (!result.ok) {
    message.error(result.message)
    return
  }
  message.success(isEdit.value ? '标签已更新' : '标签已创建')
  modalVisible.value = false
}

function confirmDelete(row) {
  dialog.warning({
    title: '删除标签',
    content: `确定删除标签「${row.name}」吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      const result = await content.deleteTag(row.id)
      if (!result.ok) {
        message.warning(result.message)
      } else {
        message.success('标签已删除')
      }
    },
  })
}

const columns = [
  {
    title: '标签',
    key: 'name',
    render: (row) =>
      h(NSpace, { size: 8, align: 'center' }, {
        default: () => [
          h(NIcon, { component: PricetagsOutline, size: 16, color: '#8b7cf6' }),
          h(NTag, { size: 'small', bordered: false, type: 'info' }, { default: () => row.name }),
        ],
      }),
  },
  {
    title: '文章数',
    key: 'count',
    width: 140,
    render: (row) => `${content.articleCountByTag(row.id)} 篇`,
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
    <PageHeader title="标签管理" description="维护文章关键词，前台标签页与文章卡片会引用这些标签">
      <template #actions>
        <n-button type="primary" @click="openCreate">
          <template #icon>
            <n-icon :component="AddOutline" />
          </template>
          新建标签
        </n-button>
      </template>
    </PageHeader>

    <n-card :bordered="false" class="page-card">
      <n-data-table
        :columns="columns"
        :data="content.tags"
        :row-key="(row) => row.id"
        :bordered="false"
        :single-line="false"
      />
    </n-card>

    <n-modal
      v-model:show="modalVisible"
      preset="card"
      :title="isEdit ? '编辑标签' : '新建标签'"
      style="width: min(420px, 92vw)"
      :bordered="false"
    >
      <n-form label-placement="top">
        <n-form-item label="标签名称" required>
          <n-input v-model:value="editing.name" placeholder="例如：Vue" @keyup.enter="save" />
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
