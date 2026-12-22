<script setup>
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  NAvatar,
  NButton,
  NCard,
  NDataTable,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NModal,
  NSpace,
  useDialog,
  useMessage,
} from 'naive-ui'
import { AddOutline } from '@vicons/ionicons5'
import PageHeader from '@/components/PageHeader.vue'
import ImageUpload from '@/components/ImageUpload.vue'
import { resolveImageUrl } from '@/api/blog'
import { useContentStore } from '@/stores/content'

const content = useContentStore()
const dialog = useDialog()
const message = useMessage()

onMounted(() => content.loadLinks())

const modalVisible = ref(false)
const editing = reactive({ id: '', title: '', intro: '', link: '', avatar: '/img/avatar.png' })
const isEdit = computed(() => Boolean(editing.id))

function openCreate() {
  Object.assign(editing, { id: '', title: '', intro: '', link: '', avatar: '/img/avatar.png' })
  modalVisible.value = true
}

function openEdit(row) {
  Object.assign(editing, {
    id: row.id,
    title: row.title,
    intro: row.intro || '',
    link: row.link,
    avatar: row.avatar || '/img/avatar.png',
  })
  modalVisible.value = true
}

async function save() {
  const result = await content.saveLink({ ...editing })
  if (!result.ok) {
    message.error(result.message)
    return
  }
  message.success(isEdit.value ? '友链已更新' : '友链已添加')
  modalVisible.value = false
}

function confirmDelete(row) {
  dialog.warning({
    title: '删除友链',
    content: `确定删除「${row.title}」吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      const result = await content.deleteLink(row.id)
      if (!result.ok) {
        message.error(result.message)
      } else {
        message.success('友链已删除')
      }
    },
  })
}

const columns = [
  {
    title: '站点',
    key: 'title',
    minWidth: 240,
    render: (row) =>
      h('div', { style: 'display:flex;align-items:center;gap:12px' }, [
        h(NAvatar, { round: true, size: 38, src: resolveImageUrl(row.avatar) }),
        h('div', null, [
          h('div', { class: 'table-title' }, row.title),
          h('div', { class: 'table-subtitle' }, row.intro || '暂无描述'),
        ]),
      ]),
  },
  {
    title: '链接',
    key: 'link',
    render: (row) =>
      h(
        'a',
        { href: row.link, target: '_blank', rel: 'noopener noreferrer', style: 'color:var(--brand)' },
        row.link,
      ),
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
    <PageHeader title="友链管理" description="维护前台友链页展示的站点信息">
      <template #actions>
        <n-button type="primary" @click="openCreate">
          <template #icon>
            <n-icon :component="AddOutline" />
          </template>
          添加友链
        </n-button>
      </template>
    </PageHeader>

    <n-card :bordered="false" class="page-card">
      <n-data-table
        :columns="columns"
        :data="content.links"
        :row-key="(row) => row.id"
        :bordered="false"
        :single-line="false"
      />
    </n-card>

    <n-modal
      v-model:show="modalVisible"
      preset="card"
      :title="isEdit ? '编辑友链' : '添加友链'"
      style="width: min(520px, 92vw)"
      :bordered="false"
    >
      <n-form label-placement="top">
        <n-form-item label="站点名称" required>
          <n-input v-model:value="editing.title" placeholder="例如：Vue.js" />
        </n-form-item>
        <n-form-item label="站点链接" required>
          <n-input v-model:value="editing.link" placeholder="https://example.com" />
        </n-form-item>
        <n-form-item label="一句话介绍">
          <n-input v-model:value="editing.intro" placeholder="渐进式 JavaScript 框架" />
        </n-form-item>
        <n-form-item label="头像 / Logo">
          <ImageUpload v-model="editing.avatar" shape="round" :width="72" placeholder="上传到 MinIO 对象存储" />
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
