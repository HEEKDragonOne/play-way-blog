<script setup>
import { computed, onMounted, reactive, watch } from 'vue'
import {
  NAlert,
  NButton,
  NCard,
  NDatePicker,
  NDivider,
  NForm,
  NFormItem,
  NGrid,
  NGridItem,
  NIcon,
  NInput,
  NInputNumber,
  NSelect,
  NSwitch,
  NTabPane,
  NTabs,
  useDialog,
  useMessage,
} from 'naive-ui'
import {
  CheckmarkOutline,
  CloudDownloadOutline,
  RefreshOutline,
  SaveOutline,
} from '@vicons/ionicons5'
import dayjs from 'dayjs'
import { MdEditor } from 'md-editor-v3'
import 'md-editor-v3/lib/style.css'
import PageHeader from '@/components/PageHeader.vue'
import ImageUpload from '@/components/ImageUpload.vue'
import { uploadImage, resolveImageUrl } from '@/api/blog'
import { useContentStore } from '@/stores/content'
import { useAppStore } from '@/stores/app'

const content = useContentStore()
const app = useAppStore()
const message = useMessage()
const dialog = useDialog()

const form = reactive({})

const bannerFields = [
  { key: 'home', label: '首页' },
  { key: 'article', label: '文章详情' },
  { key: 'archive', label: '归档' },
  { key: 'category', label: '分类' },
  { key: 'tag', label: '标签' },
  { key: 'about', label: '关于' },
  { key: 'links', label: '友链' },
  { key: 'page', label: '普通页面' },
  { key: '404', label: '404 页面' },
]

/** 各模块 Banner 默认图，后台未配置时兜底 */
function defaultBannerImages() {
  return bannerFields.reduce((acc, field) => {
    acc[field.key] = '/img/default.jpg'
    return acc
  }, {})
}

/** 公告 Markdown 编辑器图片上传：上传到 MinIO 后回填可访问 URL */
async function onNoticeUploadImg(files, callback) {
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

/** 鼠标点击飘字默认内容，与前台默认值保持一致 */
const DEFAULT_CLICK_TEXTS = [
  '富强', '民主', '文明', '和谐', '自由', '平等',
  '公正', '法治', '爱国', '敬业', '诚信', '友善',
]

function defaultClickEffects() {
  return {
    fireworksEnabled: false,
    textEnabled: false,
    texts: [...DEFAULT_CLICK_TEXTS],
    randomColor: true,
  }
}

/** 首页右侧信息模块默认值 */
function defaultHomeSidebar() {
  return {
    profileEnabled: true,
    noticeEnabled: true,
    latestEnabled: true,
    statsEnabled: true,
    profileName: '',
    profileSlogan: '',
    noticeText: '人生就像品茗，懂得吃苦，才能回甘啊。',
    followUrl: '/about/',
    latestCount: 5,
    visitors: 0,
  }
}

/** 文字列表在表单里以「一行一个」编辑，保存时转回数组 */
const clickTextsInput = computed({
  get: () => (form.clickEffects?.texts || []).join('\n'),
  set: (value) => {
    form.clickEffects.texts = String(value || '')
      .split(/[\n,，]/)
      .map((item) => item.trim())
      .filter(Boolean)
  },
})

onMounted(() => content.loadSettings())
// 设置数据到达后再填充表单，避免按需加载时表单为空
watch(
  () => content.settings,
  (settings) => {
    if (settings && Object.keys(settings).length) {
      Object.assign(form, JSON.parse(JSON.stringify(settings)))
    }
    // 兼容历史「建站年份」（如 2026）：补全为完整时间，日期控件才能正确显示
    if (/^\d{4}$/.test(String(form.since ?? ''))) {
      form.since = `${form.since}-01-01 00:00:00`
    }
    // bannerImages 可能历史未配置，补齐默认值保证上传控件可用
    form.bannerImages = { ...defaultBannerImages(), ...(form.bannerImages || {}) }
    // backgroundMode 历史未配置时默认顶部横幅模式
    if (form.backgroundMode !== 'fullscreen' && form.backgroundMode !== 'banner') {
      form.backgroundMode = 'banner'
    }
    // clickEffects 历史未配置时补齐默认值，保证开关与输入框可用
    form.clickEffects = { ...defaultClickEffects(), ...(form.clickEffects || {}) }
    // homeSidebar 历史未配置时补齐默认值，保证四个模块开关可用
    form.homeSidebar = { ...defaultHomeSidebar(), ...(form.homeSidebar || {}) }
    // 备案信息历史未配置时补空，保证输入框可用、留空即不展示
    if (form.icp == null) form.icp = ''
    if (form.police == null) form.police = ''
    // 匿名评论默认关闭、注册默认开启（与后端默认值一致）
    if (typeof form.commentAnonymous !== 'boolean') {
      form.commentAnonymous = form.commentAnonymous === 'true' || form.commentAnonymous === 1
    }
    if (typeof form.registerEnabled !== 'boolean') {
      form.registerEnabled = form.registerEnabled == null || form.registerEnabled === 'true' || form.registerEnabled === 1
    }
    // commentAutoModerate（评论自动审核开关）已移至「评论管理」页操作；
    // 此处仍归一化该字段，避免从本页保存整份设置时把它写回成字符串/数字脏值
    if (typeof form.commentAutoModerate !== 'boolean') {
      form.commentAutoModerate = form.commentAutoModerate === 'true' || form.commentAutoModerate === 1
    }
  },
  { immediate: true },
)

async function save() {
  const result = await content.updateSettings(JSON.parse(JSON.stringify(form)))
  if (!result.ok) {
    message.error(result.message)
    return
  }
  message.success('站点设置已保存')
}

function exportJson() {
  const blob = new Blob([content.exportData()], { type: 'application/json;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `墨水记忆-content-${dayjs().format('YYYYMMDD-HHmm')}.json`
  link.click()
  URL.revokeObjectURL(url)
  message.success('数据已导出')
}

function resetData() {
  dialog.warning({
    title: '刷新数据',
    content: '将从后端重新加载文章、分类、标签与设置，当前未保存的修改会丢失。确定继续吗？',
    positiveText: '刷新',
    negativeText: '取消',
    onPositiveClick: async () => {
      await content.resetData()
      Object.assign(form, JSON.parse(JSON.stringify(content.settings)))
      message.success('已从后端刷新数据')
    },
  })
}
</script>

<template>
  <div class="page">
    <PageHeader title="站点设置" description="维护前台基础信息、布局与页脚内容">
      <template #actions>
        <n-button type="primary" @click="save">
          <template #icon>
            <n-icon :component="CheckmarkOutline" />
          </template>
          保存设置
        </n-button>
      </template>
    </PageHeader>

    <n-card :bordered="false" class="page-card">
      <n-tabs type="line" animated>
        <n-tab-pane name="basic" tab="基础信息">
          <n-form label-placement="top" style="max-width: 720px; padding-top: 8px">
            <n-grid :cols="24" :x-gap="16" responsive="screen" item-responsive>
              <n-grid-item span="24 s:12">
                <n-form-item label="站点标题">
                  <n-input v-model:value="form.siteTitle" placeholder="墨水记忆" />
                </n-form-item>
              </n-grid-item>
              <n-grid-item span="24 s:12">
                <n-form-item label="导航栏标题">
                  <n-input v-model:value="form.navbarTitle" placeholder="墨水记忆" />
                </n-form-item>
              </n-grid-item>
              <n-grid-item span="24">
                <n-form-item label="站点副标题 / Slogan">
                  <n-input v-model:value="form.slogan" placeholder="首页 Banner 下的一句话" />
                </n-form-item>
              </n-grid-item>
              <n-grid-item span="24 s:12">
                <n-form-item label="作者">
                  <n-input v-model:value="form.author" />
                </n-form-item>
              </n-grid-item>
              <n-grid-item span="24 s:12">
                <n-form-item label="建站时间">
                  <n-date-picker
                    v-model:formatted-value="form.since"
                    type="datetime"
                    value-format="yyyy-MM-dd HH:mm:ss"
                    clearable
                    style="width: 100%"
                  />
                </n-form-item>
              </n-grid-item>
              <n-grid-item span="24">
                <n-form-item label="站点描述">
                  <n-input
                    v-model:value="form.description"
                    type="textarea"
                    :autosize="{ minRows: 2, maxRows: 4 }"
                  />
                </n-form-item>
              </n-grid-item>
            </n-grid>
          </n-form>
        </n-tab-pane>

        <n-tab-pane name="layout" tab="外观与布局">
          <div class="setting-section">
            <n-alert type="info" :bordered="false" style="margin-bottom: 18px">
              鼠标点击特效：访客在页面空白处点击即可触发；链接、按钮、输入框与桌宠区域不会触发。
            </n-alert>
            <h4 class="section-title">鼠标点击特效</h4>
            <n-form label-placement="left" label-width="140" style="max-width: 720px">
              <n-form-item label="烟花爆炸效果">
                <n-switch v-model:value="form.clickEffects.fireworksEnabled" />
              </n-form-item>
              <n-form-item label="点击显示文字">
                <n-switch v-model:value="form.clickEffects.textEnabled" />
              </n-form-item>
              <n-form-item label="飘字内容">
                <n-input
                  v-model:value="clickTextsInput"
                  type="textarea"
                  :autosize="{ minRows: 3, maxRows: 6 }"
                  placeholder="一行一个，也可用逗号分隔"
                  :disabled="!form.clickEffects.textEnabled"
                />
              </n-form-item>
              <n-form-item label="文字随机颜色">
                <n-switch
                  v-model:value="form.clickEffects.randomColor"
                  :disabled="!form.clickEffects.textEnabled"
                />
              </n-form-item>
            </n-form>
          </div>

          <n-divider />

          <div class="setting-section">
            <h4 class="section-title">首页右侧信息模块</h4>
            <p class="section-hint">仅在首页右侧展示；全部关闭后正文恢复通栏。头像与社交图标复用「关于」页配置。</p>
            <n-form label-placement="left" label-width="140" style="max-width: 720px">
              <n-form-item label="博主卡片">
                <n-switch v-model:value="form.homeSidebar.profileEnabled" />
              </n-form-item>
              <n-form-item label="博主名称">
                <n-input
                  v-model:value="form.homeSidebar.profileName"
                  placeholder="留空使用站点作者"
                  :disabled="!form.homeSidebar.profileEnabled"
                />
              </n-form-item>
              <n-form-item label="博主签名">
                <n-input
                  v-model:value="form.homeSidebar.profileSlogan"
                  placeholder="留空使用站点标语"
                  :disabled="!form.homeSidebar.profileEnabled"
                />
              </n-form-item>
              <n-form-item label="关注按钮链接">
                <n-input
                  v-model:value="form.homeSidebar.followUrl"
                  placeholder="/about/"
                  :disabled="!form.homeSidebar.profileEnabled"
                />
              </n-form-item>

              <n-divider style="margin: 12px 0" />
              <n-form-item label="公告">
                <n-switch v-model:value="form.homeSidebar.noticeEnabled" />
              </n-form-item>
              <n-form-item label="公告内容" :show-feedback="false">
                <div v-if="!form.homeSidebar.noticeEnabled" class="editor-disabled-tip">
                  开启「显示公告」后可编辑
                </div>
                <MdEditor
                  v-else
                  v-model="form.homeSidebar.noticeText"
                  :theme="app.dark ? 'dark' : 'light'"
                  language="zh-CN"
                  preview-theme="github"
                  code-theme="atom"
                  :toolbars-exclude="['save']"
                  :on-upload-img="onNoticeUploadImg"
                  style="height: 260px"
                />
              </n-form-item>

              <n-divider style="margin: 12px 0" />
              <n-form-item label="最热文章">
                <n-switch v-model:value="form.homeSidebar.latestEnabled" />
              </n-form-item>
              <n-form-item label="展示条数">
                <n-input-number
                  v-model:value="form.homeSidebar.latestCount"
                  :min="1"
                  :max="20"
                  :disabled="!form.homeSidebar.latestEnabled"
                />
              </n-form-item>

              <n-divider style="margin: 12px 0" />
              <n-form-item label="网站资讯">
                <n-switch v-model:value="form.homeSidebar.statsEnabled" />
              </n-form-item>
              <n-form-item label="访客基数">
                <n-input-number
                  v-model:value="form.homeSidebar.visitors"
                  :min="0"
                  :disabled="!form.homeSidebar.statsEnabled"
                />
              </n-form-item>
            </n-form>
          </div>

          <n-divider />

          <div class="setting-section">
            <n-alert type="info" :bordered="false" style="margin-bottom: 18px">
              Banner 高度以视口百分比表示；Banner 图片上传后存到对象存储，前台各页面自动使用对应配置。
            </n-alert>

            <n-form label-placement="left" label-width="140" style="max-width: 720px; margin-bottom: 20px">
              <n-form-item label="背景展示模式">
                <n-select
                  v-model:value="form.backgroundMode"
                  :options="[
                    { label: '顶部横幅（图片仅在页面顶部显示）', value: 'banner' },
                    { label: '全屏铺满（图片铺满整屏，内容浮层显示）', value: 'fullscreen' },
                  ]"
                  style="width: 360px"
                />
              </n-form-item>
            </n-form>
            <p class="section-hint" style="margin-top: -12px; margin-bottom: 20px">
              全屏铺满模式下，当前页面配置的图片会铺满整个浏览器窗口；导航栏、卡片、背景色和文字颜色保持原样，不叠加黑色遮罩。文章详情页使用文章自己的封面图。
            </p>

            <n-grid :cols="24" :x-gap="16" :y-gap="8" responsive="screen" item-responsive>
              <n-grid-item v-for="field in bannerFields" :key="`h-${field.key}`" span="24 s:8">
                <n-form-item :label="`${field.label} Banner 高度`" label-placement="top">
                  <n-input-number
                    v-model:value="form.bannerHeights[field.key]"
                    :min="30"
                    :max="100"
                    :step="5"
                    style="width: 100%"
                  >
                    <template #suffix>%</template>
                  </n-input-number>
                </n-form-item>
              </n-grid-item>
            </n-grid>

            <n-divider style="margin: 20px 0" />
            <h4 class="section-title">Banner 图片</h4>
            <p class="section-hint">每个页面可设置独立的顶部图片，上传后自动保存到对象存储并同步到前台。</p>
            <n-grid :cols="24" :x-gap="16" :y-gap="16" responsive="screen" item-responsive>
              <n-grid-item v-for="field in bannerFields" :key="`i-${field.key}`" span="24 s:12 m:8">
                <div class="banner-image-item">
                  <div class="banner-image-label">{{ field.label }}</div>
                  <ImageUpload
                    v-model="form.bannerImages[field.key]"
                    :width="180"
                    :height="100"
                    placeholder="上传 Banner 图"
                  />
                </div>
              </n-grid-item>
            </n-grid>
          </div>

          <n-divider />

          <n-form label-placement="left" label-width="140" style="max-width: 720px">
            <n-form-item label="首页每页文章数">
              <n-input-number v-model:value="form.perPage" :min="1" :max="50" />
            </n-form-item>
            <n-form-item label="深色模式默认值">
              <n-select
                v-model:value="form.darkModeDefault"
                :options="[
                  { label: '跟随系统', value: 'auto' },
                  { label: '浅色', value: 'light' },
                  { label: '深色', value: 'dark' },
                ]"
                style="width: 220px"
              />
            </n-form-item>
            <n-form-item label="文章目录">
              <n-switch v-model:value="form.toc" />
            </n-form-item>
            <n-form-item label="文章左侧分类栏">
              <n-switch v-model:value="form.categoryBar" />
            </n-form-item>
            <n-form-item label="站内搜索">
              <n-switch v-model:value="form.search" />
            </n-form-item>
            <n-form-item label="Banner 视差">
              <n-switch v-model:value="form.parallax" />
            </n-form-item>
            <n-form-item label="开启匿名评论">
              <n-switch v-model:value="form.commentAnonymous" />
              <span class="form-tip">关闭后，未登录用户需登录才能发表评论</span>
            </n-form-item>
            <n-form-item label="开放注册">
              <n-switch v-model:value="form.registerEnabled" />
              <span class="form-tip">关闭后，前台不展示注册入口且不可注册</span>
            </n-form-item>
          </n-form>
        </n-tab-pane>

        <n-tab-pane name="footer" tab="页脚与版权">
          <n-form label-placement="top" style="max-width: 760px; padding-top: 8px">
            <n-form-item label="ICP 备案号">
              <n-input v-model:value="form.icp" placeholder="例如：京ICP备12345678号" />
            </n-form-item>
            <n-form-item label="公安备案号">
              <n-input v-model:value="form.police" placeholder="例如：京公网安备 11010802000000号" />
            </n-form-item>
          </n-form>
        </n-tab-pane>

        <n-tab-pane name="data" tab="数据管理">
          <div class="data-actions">
            <n-card :bordered="false" class="inner-card">
              <h4>导出内容数据</h4>
              <p>导出文章、分类、标签、友链与设置 JSON，可用于备份或同步到前台。</p>
              <n-button secondary type="primary" @click="exportJson">
                <template #icon>
                  <n-icon :component="CloudDownloadOutline" />
                </template>
                导出 JSON
              </n-button>
            </n-card>
            <n-card :bordered="false" class="inner-card">
              <h4>刷新后端数据</h4>
              <p>从后端重新加载文章、分类、标签与设置，当前未保存的修改会丢失。</p>
              <n-button secondary type="error" @click="resetData">
                <template #icon>
                  <n-icon :component="RefreshOutline" />
                </template>
                刷新数据
              </n-button>
            </n-card>
          </div>
          <n-alert type="default" :bordered="false" style="margin-top: 16px">
            当前内容来自后端管理接口 <code>/api/admin</code>，所有修改会实时写入数据库。
          </n-alert>
        </n-tab-pane>
      </n-tabs>
    </n-card>
  </div>
</template>

<style scoped>
.form-tip {
  margin-left: 12px;
  font-size: 12px;
  color: var(--text-3);
}

.section-title {
  margin: 0 0 4px;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-1);
}

.section-hint {
  margin: 0 0 16px;
  font-size: 12px;
  color: var(--text-3);
  line-height: 1.6;
}

.banner-image-item {
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 12px;
}

.banner-image-label {
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 500;
  color: var(--text-2);
}

.data-actions {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.inner-card {
  border: 1px solid var(--border);
  border-radius: 8px;
}

.inner-card h4 {
  margin: 0 0 6px;
  font-size: 15px;
}

.inner-card p {
  margin: 0 0 16px;
  font-size: 12px;
  color: var(--text-3);
  line-height: 1.7;
}

.editor-disabled-tip {
  width: 100%;
  padding: 12px 16px;
  border: 1px dashed var(--border-color, #d9d9d9);
  border-radius: 6px;
  color: var(--text-3, #999);
  font-size: 13px;
}

@media (max-width: 768px) {
  .data-actions {
    grid-template-columns: 1fr;
  }
}
</style>
