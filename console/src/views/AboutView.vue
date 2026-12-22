<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import {
  NAvatar,
  NButton,
  NCard,
  NForm,
  NFormItem,
  NGrid,
  NGridItem,
  NIcon,
  NInput,
  NSelect,
  useMessage,
} from 'naive-ui'
import { AddOutline, CheckmarkOutline, OpenOutline, ReorderFourOutline, TrashOutline } from '@vicons/ionicons5'
import { MdEditor } from 'md-editor-v3'
import 'md-editor-v3/lib/style.css'
import PageHeader from '@/components/PageHeader.vue'
import ImageUpload from '@/components/ImageUpload.vue'
import { frontendUrl } from '@/config/site'
import { resolveImageUrl } from '@/api/blog'
import { useAppStore } from '@/stores/app'
import { useContentStore } from '@/stores/content'

const app = useAppStore()
const content = useContentStore()
const message = useMessage()

const form = reactive({ id: null, avatar: '/img/avatar.png', name: '墨水记忆', intro: '', content: '', icons: [] })

onMounted(() => content.loadPages())
// 页面数据到达后再填充表单，避免按需加载时表单为空
watch(
  () => content.about,
  (about) => {
    if (about && about.id) Object.assign(form, JSON.parse(JSON.stringify(about)))
  },
  { immediate: true },
)

const socialOptions = [
  { label: 'GitHub', value: 'GitHub' },
  { label: 'Gitee', value: 'Gitee' },
  { label: 'GitLab', value: 'GitLab' },
  { label: '邮箱', value: 'Email' },
  { label: 'RSS', value: 'RSS' },
  { label: '微信', value: 'WeChat' },
  { label: '微博', value: 'Weibo' },
  { label: 'QQ', value: 'QQ' },
  { label: '抖音', value: 'Douyin' },
  { label: '哔哩哔哩', value: 'Bilibili' },
  { label: '小红书', value: 'Xiaohongshu' },
  { label: '知乎', value: 'Zhihu' },
  { label: '掘金', value: 'Juejin' },
  { label: 'CSDN', value: 'CSDN' },
  { label: '网易云音乐', value: 'NetEaseCloudMusic' },
  { label: '豆瓣', value: 'Douban' },
  { label: 'Twitter / X', value: 'Twitter' },
  { label: 'Facebook', value: 'Facebook' },
  { label: 'Telegram', value: 'Telegram' },
  { label: 'YouTube', value: 'YouTube' },
  { label: 'LinkedIn', value: 'LinkedIn' },
  { label: 'Instagram', value: 'Instagram' },
  { label: '网站', value: 'Website' },
]

function addSocial() {
  form.icons.push({ id: `social-${Date.now()}`, type: 'Website', link: '' })
}

function removeSocial(index) {
  form.icons.splice(index, 1)
}

/** 社交链接拖拽排序：改变数组顺序即可，保存时按 index 写入 sort */
const dragIndex = ref(null)

function onDragStart(index) {
  dragIndex.value = index
}

function onDragOver(event) {
  // 允许放置，否则 drop 不会触发
  event.preventDefault()
}

function onDrop(index) {
  const from = dragIndex.value
  if (from == null || from === index) {
    dragIndex.value = null
    return
  }
  const [moved] = form.icons.splice(from, 1)
  form.icons.splice(index, 0, moved)
  dragIndex.value = null
}

function onDragEnd() {
  dragIndex.value = null
}

async function save() {
  const result = await content.updateAbout({ ...form, icons: JSON.parse(JSON.stringify(form.icons)) })
  if (!result.ok) {
    message.error(result.message)
    return
  }
  message.success('关于页面已保存')
}

function openFrontend() {
  // 前台地址由 config/site.js 按当前访问地址自动推导，无需配置
  window.open(frontendUrl('/about/'), '_blank', 'noopener')
}
</script>

<template>
  <div class="page">
    <PageHeader title="关于页面" description="维护个人介绍、社交链接与关于页正文">
      <template #actions>
        <n-button quaternary @click="openFrontend">
          <template #icon>
            <n-icon :component="OpenOutline" />
          </template>
          预览前台
        </n-button>
        <n-button type="primary" @click="save">
          <template #icon>
            <n-icon :component="CheckmarkOutline" />
          </template>
          保存页面
        </n-button>
      </template>
    </PageHeader>

    <n-grid :cols="24" :x-gap="16" :y-gap="16" responsive="screen" item-responsive>
      <n-grid-item span="24 l:8">
        <div class="side-stack">
          <n-card :bordered="false" class="page-card">
            <div class="profile-preview">
              <n-avatar round :size="72" :src="resolveImageUrl(form.avatar)" />
              <h3>{{ form.name || '你的名字' }}</h3>
              <p>{{ form.intro || '一句话介绍' }}</p>
            </div>
            <n-form label-placement="top">
              <n-form-item label="头像">
                <ImageUpload v-model="form.avatar" shape="round" :width="84" placeholder="上传到 MinIO 对象存储" />
              </n-form-item>
              <n-form-item label="昵称">
                <n-input v-model:value="form.name" placeholder="墨水记忆" />
              </n-form-item>
              <n-form-item label="一句话介绍">
                <n-input v-model:value="form.intro" placeholder="An elegant theme for Hexo" />
              </n-form-item>
            </n-form>
          </n-card>

          <n-card title="社交链接" :bordered="false" class="page-card">
            <p class="social-tip">拖动左侧手柄调整顺序，前台关注按钮图标取第一项</p>
            <div
              v-for="(item, index) in form.icons"
              :key="item.id"
              class="social-row"
              :class="{ 'is-dragging': dragIndex === index }"
              draggable="true"
              @dragstart="onDragStart(index)"
              @dragover="onDragOver"
              @drop="onDrop(index)"
              @dragend="onDragEnd"
            >
              <n-icon :component="ReorderFourOutline" class="drag-handle" title="拖动排序" />
              <n-select
                v-model:value="item.type"
                :options="socialOptions"
                filterable
                placeholder="选择平台"
                style="width: 160px"
              />
              <n-input v-model:value="item.link" placeholder="链接地址" />
              <n-button quaternary circle type="error" @click="removeSocial(index)">
                <template #icon>
                  <n-icon :component="TrashOutline" />
                </template>
              </n-button>
            </div>
            <n-button dashed block @click="addSocial">
              <template #icon>
                <n-icon :component="AddOutline" />
              </template>
              添加社交链接
            </n-button>
          </n-card>
        </div>
      </n-grid-item>

      <n-grid-item span="24 l:16">
        <n-card title="关于页正文" :bordered="false" class="page-card">
          <MdEditor
            v-model="form.content"
            :theme="app.dark ? 'dark' : 'light'"
            language="zh-CN"
            preview-theme="github"
            code-theme="atom"
            :toolbars-exclude="['github', 'save', 'previewOnly']"
            style="height: 68vh; min-height: 520px"
          />
        </n-card>
      </n-grid-item>
    </n-grid>
  </div>
</template>

<style scoped>
.side-stack {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.profile-preview {
  text-align: center;
  padding: 12px 0 20px;
}

.profile-preview h3 {
  margin: 12px 0 4px;
  font-size: 18px;
}

.profile-preview p {
  margin: 0;
  font-size: 12px;
  color: var(--text-3);
}

.social-tip {
  margin: -4px 0 12px;
  font-size: 12px;
  color: var(--text-3);
}

.social-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
  border-radius: 6px;
  transition: opacity 0.15s, background-color 0.15s;
}

.social-row.is-dragging {
  opacity: 0.4;
  background-color: var(--bg-hover);
}

.drag-handle {
  flex-shrink: 0;
  cursor: grab;
  font-size: 18px;
  color: var(--text-3);
}

.drag-handle:active {
  cursor: grabbing;
}

.social-row :deep(.n-input) {
  flex: 1;
}
</style>
