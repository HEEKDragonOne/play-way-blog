<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NCascader,
  NDatePicker,
  NForm,
  NFormItem,
  NGrid,
  NGridItem,
  NIcon,
  NInput,
  NInputNumber,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
  useMessage,
} from 'naive-ui'
import {
  ArrowBackOutline,
  CheckmarkOutline,
  CloudUploadOutline,
} from '@vicons/ionicons5'
import { MdEditor } from 'md-editor-v3'
import 'md-editor-v3/lib/style.css'
import dayjs from 'dayjs'
import PageHeader from '@/components/PageHeader.vue'
import ImageUpload from '@/components/ImageUpload.vue'
import { blogApi, uploadImage, resolveImageUrl } from '@/api/blog'
import { useAppStore } from '@/stores/app'
import { useContentStore, toIdArray } from '@/stores/content'

const route = useRoute()
const router = useRouter()
const app = useAppStore()
const content = useContentStore()
const message = useMessage()

const isEdit = computed(() => Boolean(route.params.id))
const loading = ref(false)

// 分类/标签下拉选项按需加载（文章详情走独立接口）
Promise.all([content.loadCategories(), content.loadTags()])

// 新建文章的初始阅读量随机取 10~100，用户可自行调整；编辑已有文章时走真实值，不受影响
function randomBaseViews() {
  return Math.floor(Math.random() * 91) + 10
}

function blankForm() {
  return {
    id: '',
    ltUuid: '',
    title: '',
    excerpt: '',
    categoryIds: [],
    tagIds: [],
    indexImg: '',
    bannerImg: '/img/default.png',
    sticky: false,
    categoryBar: false,
    status: 'draft',
    views: randomBaseViews(),
    date: dayjs().format('YYYY-MM-DD HH:mm:ss'),
    content: '',
  }
}

const form = reactive(blankForm())

/**
 * 根据后端 ArticleVO 填充表单，只接收编辑时需要的字段。
 */
function applyDetail(vo) {
  form.id = String(vo.ltUuid)
  form.ltUuid = String(vo.ltUuid)
  form.title = vo.title || ''
  form.excerpt = vo.excerpt || ''
  form.content = vo.content || ''
  form.indexImg = vo.indexImg || ''
  form.bannerImg = vo.bannerImg || '/img/default.png'
  form.sticky = vo.top === 1
  form.categoryBar = vo.categoryBar === 1
  form.status = toStatusText(vo.status)
  form.views = vo.baseViews ?? 0
  form.date = (vo.publishTime || vo.createTime || '').slice(0, 19) || dayjs().format('YYYY-MM-DD HH:mm:ss')
  form.categoryIds = toIdArray(vo.categoryIds)
  form.tagIds = toIdArray(vo.tagIds)
}

function toStatusText(status) {
  const map = { 0: 'draft', 1: 'unpublished', 2: 'published', 3: 'offline' }
  return map[status] || 'draft'
}

function applyCached(cached) {
  form.id = cached.id || ''
  form.ltUuid = cached.ltUuid || ''
  form.title = cached.title || ''
  form.excerpt = cached.excerpt || ''
  form.content = cached.content || ''
  form.indexImg = cached.indexImg || ''
  form.bannerImg = cached.bannerImg || '/img/default.png'
  form.sticky = Boolean(cached.sticky)
  form.categoryBar = Boolean(cached.categoryBar)
  form.status = cached.status || 'draft'
  form.views = cached.views ?? 0
  form.date = (cached.date || '').slice(0, 19) || dayjs().format('YYYY-MM-DD HH:mm:ss')
  form.categoryIds = toIdArray(cached.categoryIds)
  form.tagIds = toIdArray(cached.tagIds)
}

async function loadArticle() {
  // 新建时直接用空白表单
  if (!route.params.id) {
    Object.assign(form, blankForm())
    return
  }
  loading.value = true
  try {
    // 先从 store 缓存里找（列表页加载过的文章可直接复用）
    const cached = content.getArticle(route.params.id)
    if (cached && cached.content) {
      applyCached(cached)
      return
    }
    // 缓存缺失或 content 为空时，调后端详情接口确保拿到完整正文
    const vo = await blogApi.getArticle(route.params.id)
    applyDetail(vo)
  } catch (error) {
    // 失败时保留页面，提示用户手动返回或重试；不再自动跳走造成"空白"
    message.error(`加载文章失败：${error.message}（请确认后端已启动，或返回列表重试）`)
  } finally {
    loading.value = false
  }
}

watch(() => route.params.id, loadArticle, { immediate: true })

const categoryTree = computed(() => {
  const build = (parentId) =>
    content.categories
      .filter((item) => item.parentId === parentId)
      .map((item) => {
        const children = build(item.id)
        return {
          label: item.name,
          value: item.id,
          ...(children.length ? { children } : {}),
        }
      })
  return build(null)
})

const tagOptions = computed(() =>
  content.tags.map((item) => ({ label: item.name, value: item.id })),
)

/**
 * n-cascader 为单选，写入的是叶子节点 id（单值）；而 ArticleBO.categoryIds 需要数组。
 * 这里做代理：显示时取路径末端的叶子 id，选中时展开为「根 → 叶」完整路径，
 * 保证父分类的文章数与层级路径都正确。
 */
const categoryValue = computed({
  get() {
    const ids = toIdArray(form.categoryIds)
    if (!ids.length) return null
    const exists = new Set(content.categories.map((item) => item.id))
    // 取路径末端（叶子）：优先取存在于分类树中的最后一个 id
    for (let i = ids.length - 1; i >= 0; i -= 1) {
      if (exists.has(ids[i])) return ids[i]
    }
    return null
  },
  set(value) {
    if (value == null) {
      form.categoryIds = []
      return
    }
    const byId = new Map(content.categories.map((item) => [item.id, item]))
    const path = []
    const seen = new Set()
    let current = byId.get(value)
    while (current && !seen.has(current.id)) {
      seen.add(current.id)
      path.unshift(current.id)
      current = current.parentId == null ? null : byId.get(current.parentId)
    }
    form.categoryIds = path.length ? path : [value]
  },
})

const STATUS_LABELS = {
  draft: '草稿',
  unpublished: '未发布',
  published: '已发布',
  offline: '已下架',
}

const statusLabel = computed(() => STATUS_LABELS[form.status] || '草稿')

function validate() {
  if (!form.title.trim()) {
    message.warning('请填写文章标题')
    return false
  }
  if (!form.content.trim()) {
    message.warning('请填写文章内容')
    return false
  }
  return true
}

async function save(status) {
  if (!validate()) return
  const result = await content.saveArticle({
    ...form,
    status,
    date: form.date || dayjs().format('YYYY-MM-DD HH:mm:ss'),
  })
  if (result.ok) {
    message.success(status === 'published' ? '文章已发布' : '文章已保存')
    router.push('/articles')
  } else {
    message.error(result.message)
  }
}

/**
 * md-editor 正文图片上传：逐张上传到 MinIO，完成后把可访问 URL 回填到编辑器。
 */
async function onUploadImg(files, callback) {
  try {
    const urls = await Promise.all(
      Array.from(files).map(async (file) => {
        const result = await uploadImage(file)
        return resolveImageUrl(result.url || result.objectKey)
      }),
    )
    callback(urls)
    message.success(`已上传 ${urls.length} 张图片`)
  } catch (error) {
    message.error(`图片上传失败：${error.message}`)
  }
}

const toolbarExclude = ['github', 'save', 'previewOnly']
</script>

<template>
  <div class="page">
    <PageHeader :title="isEdit ? '编辑文章' : '新建文章'" :description="isEdit ? '修改现有文章内容与元信息' : '撰写新的博客内容'">
      <template #actions>
        <n-button quaternary @click="router.push('/articles')">
          <template #icon>
            <n-icon :component="ArrowBackOutline" />
          </template>
          返回列表
        </n-button>
        <n-button @click="save('draft')">
          <template #icon>
            <n-icon :component="CloudUploadOutline" />
          </template>
          保存草稿
        </n-button>
        <n-button type="primary" @click="save('published')">
          <template #icon>
            <n-icon :component="CheckmarkOutline" />
          </template>
          发布文章
        </n-button>
      </template>
    </PageHeader>

    <n-grid :cols="24" :x-gap="16" :y-gap="16" responsive="screen" item-responsive>
      <n-grid-item span="24 l:17">
        <n-card :bordered="false" class="page-card" :content-style="{ position: 'relative' }">
          <n-form label-placement="top" :show-feedback="false">
            <n-form-item label="标题">
              <n-input
                v-model:value="form.title"
                size="large"
                placeholder="输入一个清晰、有吸引力的标题"
              />
            </n-form-item>
            <n-form-item label="摘要">
              <n-input
                v-model:value="form.excerpt"
                type="textarea"
                :autosize="{ minRows: 2, maxRows: 4 }"
                maxlength="200"
                show-count
                placeholder="用于首页卡片与 SEO 描述"
              />
            </n-form-item>
          </n-form>
          <div class="editor-label">
            <span>正文</span>
            <n-tag size="small" :bordered="false" :type="form.status === 'published' ? 'success' : 'warning'">
              {{ statusLabel }}
            </n-tag>
          </div>
          <n-spin :show="loading">
            <MdEditor
              v-model="form.content"
              :theme="app.dark ? 'dark' : 'light'"
              language="zh-CN"
              preview-theme="github"
              code-theme="atom"
              :toolbars-exclude="toolbarExclude"
              :on-upload-img="onUploadImg"
              style="height: 60vh; min-height: 480px"
            />
          </n-spin>
        </n-card>
      </n-grid-item>

      <n-grid-item span="24 l:7">
        <div class="side-stack">
          <n-card title="发布设置" :bordered="false" class="page-card">
            <n-form label-placement="top">
              <n-form-item label="发布状态">
                <n-select
                  v-model:value="form.status"
                  :options="[
                    { label: '草稿', value: 'draft' },
                    { label: '未发布', value: 'unpublished' },
                    { label: '已发布', value: 'published' },
                    { label: '已下架', value: 'offline' },
                  ]"
                />
              </n-form-item>
              <n-form-item label="发布时间">
                <n-date-picker
                  v-model:formatted-value="form.date"
                  type="datetime"
                  value-format="yyyy-MM-dd HH:mm:ss"
                  clearable
                  style="width: 100%"
                />
              </n-form-item>
              <n-form-item label="基础阅读量" :show-feedback="false">
                <n-input-number
                  v-model:value="form.views"
                  :min="0"
                  :step="1"
                  placeholder="初始阅读量，展示时叠加真实浏览量"
                  style="width: 100%"
                />
              </n-form-item>
              <n-form-item label="分类">
                <n-cascader
                  v-model:value="categoryValue"
                  :options="categoryTree"
                  clearable
                  separator=" / "
                  placeholder="选择多级分类"
                />
              </n-form-item>
              <n-form-item label="标签">
                <n-select
                  v-model:value="form.tagIds"
                  multiple
                  filterable
                  :options="tagOptions"
                  placeholder="选择标签"
                  :max-tag-count="3"
                />
              </n-form-item>
              <div class="switch-row">
                <div>
                  <strong>置顶文章</strong>
                  <p>在首页列表中优先展示</p>
                </div>
                <n-switch v-model:value="form.sticky" />
              </div>
              <div class="switch-row">
                <div>
                  <strong>显示分类栏</strong>
                  <p>文章详情页左侧分类栏</p>
                </div>
                <n-switch v-model:value="form.categoryBar" />
              </div>
            </n-form>
          </n-card>

          <n-card title="封面与横幅" :bordered="false" class="page-card">
            <n-form label-placement="top">
              <n-form-item label="列表封面">
                <ImageUpload v-model="form.indexImg" placeholder="上传到 MinIO 对象存储" :width="150" :height="100" />
              </n-form-item>
              <n-form-item label="详情横幅">
                <ImageUpload v-model="form.bannerImg" placeholder="上传到 MinIO 对象存储" :width="150" :height="84" />
              </n-form-item>
            </n-form>
          </n-card>
        </div>
      </n-grid-item>
    </n-grid>
  </div>
</template>

<style scoped>
.editor-label {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 6px 0 10px;
  font-size: 13px;
  font-weight: 500;
}

.side-stack {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 0;
  border-top: 1px solid var(--border);
}

.switch-row strong {
  font-size: 13px;
  font-weight: 500;
}

.switch-row p {
  margin: 3px 0 0;
  font-size: 12px;
  color: var(--text-3);
}

.image-preview {
  width: 100%;
  height: 96px;
  margin-top: 10px;
  border-radius: 8px;
  object-fit: cover;
  border: 1px solid var(--border);
}

.image-preview.banner {
  height: 80px;
}
</style>
