<template>
  <PageLayout
    title="文件柜"
    :banner="banners.cabinet"
    :height="bannerHeights.cabinet"
    :mask-alpha="bannerMaskAlpha"
    :sidebar-enabled="false"
    :show-scroll-down="false"
  >
    <div class="cabinet-wrap">
      <n-card class="cabinet-card" size="large">
        <div class="cabinet-head">
          <h2>墨水文件柜</h2>
          <p>寄一件文件或一段文字，生成口令；对方凭口令自取，到期或取完自动失效。</p>
        </div>

        <n-tabs v-model:value="activeTab" type="line" animated justify-content="space-evenly">
          <n-tab-pane name="send" tab="寄件">
            <div class="cabinet-body">
              <div class="mode-switch">
                <n-button
                  :type="sendMode === 'file' ? 'primary' : 'default'"
                  :ghost="sendMode !== 'file'"
                  @click="sendMode = 'file'"
                >寄文件</n-button>
                <n-button
                  :type="sendMode === 'text' ? 'primary' : 'default'"
                  :ghost="sendMode !== 'text'"
                  @click="sendMode = 'text'"
                >寄文本</n-button>
              </div>

              <div v-if="!result">
                <n-alert v-if="!auth.configLoaded" type="info" show-icon title="正在加载文件柜配置…" />
                <n-alert
                  v-else-if="!sharingEnabled"
                  type="warning"
                  show-icon
                  title="文件柜分享暂未开放"
                  description="当前仅支持凭口令取件，寄件功能已由管理员关闭。"
                />
                <n-alert
                  v-else-if="needLoginToShare"
                  type="info"
                  show-icon
                  title="请先登录后再寄件"
                >
                  <template #action>
                    <n-button size="small" type="primary" @click="goLogin">去登录</n-button>
                  </template>
                </n-alert>
                <template v-else>
                <div
                  v-if="sendMode === 'file'"
                  class="drop-zone"
                  :class="{ 'drop-zone-active': dragging }"
                  @dragover.prevent="dragging = true"
                  @dragleave.prevent="dragging = false"
                  @drop.prevent="onDrop"
                  @click="triggerFile"
                >
                  <input
                    ref="fileInput"
                    type="file"
                    class="file-input"
                    @change="onFileChange"
                  />
                  <div class="drop-icon">↑</div>
                  <div class="drop-title">{{ selectedFile ? selectedFile.name : '点击选择，或把文件拖到这里' }}</div>
                  <div class="drop-hint">
                    {{ selectedFile ? formatSize(selectedFile.size) : '支持拖拽、粘贴，单个文件不超过 50MB' }}
                  </div>
                </div>

                <div v-else class="text-area">
                  <n-input
                    v-model:value="textForm.title"
                    placeholder="给这段内容起个标题（可选）"
                    maxlength="120"
                  />
                  <n-input
                    v-model:value="textForm.text"
                    type="textarea"
                    placeholder="粘贴或输入要分享的文字，不超过 100KB"
                    :autosize="{ minRows: 7, maxRows: 16 }"
                    show-count
                  />
                </div>

                <div class="options-row">
                  <div class="option-item">
                    <label>有效期</label>
                    <n-select
                      v-model:value="expireHours"
                      :options="expireOptions"
                      size="small"
                    />
                  </div>
                  <div class="option-item">
                    <label>取件次数</label>
                    <n-select
                      v-model:value="maxViews"
                      :options="viewOptions"
                      size="small"
                    />
                  </div>
                </div>

                <n-button
                  type="primary"
                  block
                  size="large"
                  class="cabinet-submit"
                  :loading="sending"
                  :disabled="sendMode === 'file' && !selectedFile"
                  @click="submitSend"
                >
                  {{ sendMode === 'file' ? '投递文件，生成口令' : '投递文字，生成口令' }}
                </n-button>
                </template>
              </div>

              <div v-else class="result-box">
                <div class="result-label">投递成功，把口令交给对方</div>
                <div class="result-code">{{ result.code }}</div>
                <div class="result-meta">
                  {{ result.title }} · {{ formatSize(result.fileSize) }} ·
                  {{ result.expireTime ? `有效期至 ${formatTime(result.expireTime)}` : '永久有效' }} ·
                  {{ result.maxViews ? `限取 ${result.maxViews} 次` : '不限次数' }}
                </div>
                <div class="share-link">{{ shareLink }}</div>
                <div class="result-actions">
                  <n-button size="small" type="primary" @click="copyText(result.code)">复制口令</n-button>
                  <n-button size="small" @click="copyText(shareLink)">复制取件链接</n-button>
                  <n-button size="small" quaternary @click="openPickup(result.code)">去取件</n-button>
                </div>
                <n-button text class="result-again" @click="resetSend">继续寄件</n-button>
              </div>
            </div>
          </n-tab-pane>

          <n-tab-pane name="pickup" tab="取件">
            <div class="cabinet-body">
              <div class="pickup-form">
                <n-input
                  v-model:value="pickupCode"
                  placeholder="输入 6 位取件口令"
                  maxlength="6"
                  clearable
                  class="pickup-input"
                  @keyup.enter="lookup()"
                  @input="onCodeInput"
                />
                <n-button type="primary" :loading="looking" @click="lookup()">查询包裹</n-button>
              </div>

              <div v-if="info" class="pickup-info">
                <div class="info-title">{{ info.title }}</div>
                <div class="info-grid">
                  <span>类型：{{ info.contentType === 'FILE' ? '文件' : '文本' }}</span>
                  <span>大小：{{ formatSize(info.fileSize) }}</span>
                  <span>投递时间：{{ formatTime(info.createTime) }}</span>
                  <span>寄件人：{{ info.nickname || '匿名用户' }}</span>
                  <span>有效期：{{ info.expireTime ? formatTime(info.expireTime) : '永久有效' }}</span>
                  <span>
                    取件进度：{{ info.views }}
                    {{ info.maxViews ? `/ ${info.maxViews} 次` : '次（不限）' }}
                  </span>
                </div>

                <div v-if="isUnavailable" class="info-invalid">{{ unavailableReason }}</div>
                <div v-else class="info-actions">
                  <n-button
                    v-if="info.contentType === 'FILE'"
                    type="primary"
                    :loading="downloading"
                    @click="downloadFile"
                  >下载文件</n-button>
                  <template v-else>
                    <n-button type="primary" :loading="downloading" @click="readText">查看内容</n-button>
                    <n-button v-if="textContent" @click="copyText(textContent)">复制内容</n-button>
                  </template>
                </div>

                <div v-if="textContent !== ''" class="text-preview">{{ textContent }}</div>
              </div>
            </div>
          </n-tab-pane>
        </n-tabs>
      </n-card>
    </div>
  </PageLayout>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NAlert,
  NButton,
  NCard,
  NInput,
  NSelect,
  NTabPane,
  NTabs,
  useMessage,
} from 'naive-ui'
import PageLayout from '@/components/PageLayout.vue'
import { banners, bannerHeights, bannerMaskAlpha } from '@/config/site'
import { cabinetApi } from '@/api/blog'
import { useAuthStore } from '@/stores/auth'
import { usePageMeta } from '@/composables/usePageMeta'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const auth = useAuthStore()

usePageMeta('文件柜', '凭口令寄件与取件')

/** 与后端限制保持一致：文件 50MB、文本 100KB（UTF-8 字节） */
const MAX_FILE_BYTES = 50 * 1024 * 1024
const MAX_TEXT_BYTES = 100 * 1024

const activeTab = ref('send')
const sendMode = ref('file')
const expireHours = ref(24)
const maxViews = ref(1)
const sending = ref(false)
const dragging = ref(false)
const selectedFile = ref(null)
const fileInput = ref(null)
const result = ref(null)
const textForm = reactive({ title: '', text: '' })

const pickupCode = ref('')
const looking = ref(false)
const downloading = ref(false)
const info = ref(null)
const textContent = ref('')
const lastLoadedCode = ref('')

const expireOptions = [
  { label: '1 小时', value: 1 },
  { label: '1 天', value: 24 },
  { label: '7 天', value: 168 },
  { label: '30 天', value: 720 },
  { label: '永久', value: 0 },
]

const viewOptions = [
  { label: '1 次', value: 1 },
  { label: '5 次', value: 5 },
  { label: '10 次', value: 10 },
  { label: '不限', value: 0 },
]

const shareLink = computed(() => {
  if (!result.value) return ''
  return `${window.location.origin}/cabinet/?code=${result.value.code}`
})

const unavailableReason = computed(() => {
  if (!info.value) return ''
  if (info.value.status === 0) return '该分享已被管理员停用，无法继续取件。'
  if (info.value.expired || info.value.exhausted) return '该包裹已过期或已取完，无法继续取件。'
  return ''
})

const isUnavailable = computed(() => Boolean(unavailableReason.value))

const sharingEnabled = computed(() => auth.config?.cabinetEnabled !== false)
const needLoginToShare = computed(() => auth.config?.cabinetAnonymous === false && !auth.isLogin)

onMounted(() => {
  auth.loadConfig()
  auth.fetchCurrent()
  const code = String(route.query.code || '').trim()
  if (code) {
    openPickup(code)
  }
  window.addEventListener('paste', onPaste)
})

onBeforeUnmount(() => {
  window.removeEventListener('paste', onPaste)
})

function triggerFile() {
  fileInput.value?.click()
}

function pickFile(file) {
  if (!file) return
  if (file.size > MAX_FILE_BYTES) {
    message.warning('单个文件不能超过 50MB')
    return
  }
  selectedFile.value = file
}

function onFileChange(event) {
  pickFile(event.target.files?.[0])
}

function onDrop(event) {
  dragging.value = false
  pickFile(event.dataTransfer?.files?.[0])
}

function onPaste(event) {
  if (activeTab.value !== 'send' || sendMode.value !== 'file') return
  const file = Array.from(event.clipboardData?.files || [])[0]
  if (file) {
    if (file.size > MAX_FILE_BYTES) {
      message.warning('单个文件不能超过 50MB')
      return
    }
    selectedFile.value = file
    message.success('已粘贴文件')
  }
}

/** 与后端口令字符集对齐：排除易混淆的 0/O/1/I */
function onCodeInput(value) {
  pickupCode.value = String(value || '').toUpperCase().replace(/[^A-HJ-NP-Z2-9]/g, '')
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

async function submitSend() {
  if (!sharingEnabled.value) {
    message.warning('文件柜分享暂未开放')
    return
  }
  if (needLoginToShare.value) {
    message.warning('请先登录后再分享')
    return
  }
  if (sendMode.value === 'file') {
    if (!selectedFile.value) {
      message.warning('请先选择文件')
      return
    }
    if (selectedFile.value.size > MAX_FILE_BYTES) {
      message.warning('单个文件不能超过 50MB')
      return
    }
  }
  if (sendMode.value === 'text') {
    if (!textForm.text.trim()) {
      message.warning('请输入要分享的内容')
      return
    }
    if (new TextEncoder().encode(textForm.text).length > MAX_TEXT_BYTES) {
      message.warning('文本内容不能超过 100KB')
      return
    }
  }
  sending.value = true
  try {
    result.value = sendMode.value === 'file'
      ? await cabinetApi.uploadFile(selectedFile.value, expireHours.value, maxViews.value)
      : await cabinetApi.shareText({
        text: textForm.text,
        title: textForm.title,
        expireHours: expireHours.value,
        maxViews: maxViews.value,
      })
    message.success('投递成功')
  } catch (error) {
    message.error(error.message || '投递失败')
  } finally {
    sending.value = false
  }
}

function resetSend() {
  result.value = null
  selectedFile.value = null
  textForm.title = ''
  textForm.text = ''
  if (fileInput.value) fileInput.value.value = ''
}

async function lookup(code, keepText = false) {
  // 事件直接绑定时可能传入 MouseEvent / KeyboardEvent，这里只接受字符串口令
  const target = (typeof code === 'string' ? code : pickupCode.value).trim().toUpperCase()
  if (target.length !== 6) {
    message.warning('请输入 6 位取件口令')
    return
  }
  // 以已展示文本对应的口令为准判断是否切换，避免 onCodeInput 提前改写 pickupCode 导致残留
  if (!keepText && lastLoadedCode.value !== target) {
    textContent.value = ''
  }
  pickupCode.value = target
  looking.value = true
  try {
    info.value = await cabinetApi.getInfo(target)
    lastLoadedCode.value = target
  } catch (error) {
    info.value = null
    lastLoadedCode.value = ''
    textContent.value = ''
    message.error(error.message || '查询失败')
  } finally {
    looking.value = false
  }
}

function openPickup(code) {
  activeTab.value = 'pickup'
  lookup(code)
}

async function readText() {
  downloading.value = true
  try {
    const data = await cabinetApi.getText(pickupCode.value)
    // 刷新取件进度但保留刚读到的文本
    await lookup(pickupCode.value, true)
    textContent.value = data.text || ''
  } catch (error) {
    message.error(error.message || '读取失败')
  } finally {
    downloading.value = false
  }
}

async function downloadFile() {
  downloading.value = true
  try {
    const link = document.createElement('a')
    link.href = cabinetApi.downloadUrl(pickupCode.value)
    link.rel = 'noopener'
    document.body.appendChild(link)
    link.click()
    link.remove()
    message.success('已开始下载')
    setTimeout(() => lookup(pickupCode.value), 1200)
  } catch (error) {
    message.error(error.message || '下载失败')
  } finally {
    downloading.value = false
  }
}

async function copyText(text) {
  try {
    await navigator.clipboard.writeText(text)
    message.success('已复制')
  } catch {
    message.warning('复制失败，请手动复制')
  }
}

function formatSize(bytes) {
  if (!bytes || bytes <= 0) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB']
  let value = Number(bytes)
  let index = 0
  while (value >= 1024 && index < units.length - 1) {
    value /= 1024
    index++
  }
  return `${value.toFixed(index === 0 ? 0 : 1)} ${units[index]}`
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}
</script>

<style scoped>
.cabinet-wrap {
  padding: 18px 0 40px;
}
.cabinet-card {
  max-width: 760px;
  margin: 0 auto;
}
.cabinet-head {
  text-align: center;
  margin-bottom: 18px;
}
.cabinet-head h2 {
  margin: 0 0 8px;
  font-size: 1.45rem;
}
.cabinet-head p {
  margin: 0;
  opacity: 0.72;
  font-size: 0.9rem;
}
.cabinet-body {
  padding: 18px 4px 6px;
}
.mode-switch {
  display: flex;
  gap: 10px;
  justify-content: center;
  margin-bottom: 18px;
}
.drop-zone {
  border: 2px dashed var(--line-color, #d9d9d9);
  border-radius: 10px;
  padding: 34px 18px;
  text-align: center;
  cursor: pointer;
  transition: border-color 0.2s, background-color 0.2s;
}
.drop-zone:hover,
.drop-zone-active {
  border-color: var(--link-color, #409eff);
  background: var(--link-hover-bg-color, rgba(64, 158, 255, 0.05));
}
.drop-icon {
  font-size: 1.8rem;
  line-height: 1;
  margin-bottom: 10px;
  opacity: 0.65;
}
.drop-title {
  font-weight: 600;
  word-break: break-all;
}
.drop-hint {
  margin-top: 6px;
  font-size: 0.82rem;
  opacity: 0.65;
}
.file-input {
  display: none;
}
.text-area {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.options-row {
  display: flex;
  gap: 16px;
  margin: 18px 0;
}
.option-item {
  flex: 1;
}
.option-item label {
  display: block;
  margin-bottom: 6px;
  font-size: 0.85rem;
  opacity: 0.78;
}
.cabinet-submit {
  margin-top: 4px;
}
.result-box {
  text-align: center;
  padding: 12px 0;
}
.result-label {
  font-size: 0.9rem;
  opacity: 0.75;
}
.result-code {
  margin: 14px auto;
  font-size: 2.4rem;
  font-weight: 700;
  letter-spacing: 0.3em;
  padding-left: 0.3em;
  color: var(--link-color, #409eff);
}
.result-meta {
  font-size: 0.85rem;
  opacity: 0.75;
}
.share-link {
  margin: 12px auto 18px;
  padding: 8px 12px;
  max-width: 100%;
  overflow: auto;
  white-space: nowrap;
  border-radius: 6px;
  background: var(--link-hover-bg-color, rgba(0, 0, 0, 0.04));
  font-size: 0.82rem;
  text-align: left;
}
.result-actions {
  display: flex;
  gap: 10px;
  justify-content: center;
  flex-wrap: wrap;
}
.result-again {
  margin-top: 14px;
}
.pickup-form {
  display: flex;
  gap: 10px;
}
.pickup-input {
  font-size: 1.1rem;
  letter-spacing: 0.18em;
}
.pickup-info {
  margin-top: 22px;
  padding: 18px;
  border-radius: 8px;
  background: var(--link-hover-bg-color, rgba(0, 0, 0, 0.03));
}
.info-title {
  font-size: 1.1rem;
  font-weight: 600;
  margin-bottom: 12px;
  word-break: break-all;
}
.info-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 8px 16px;
  font-size: 0.86rem;
  opacity: 0.8;
}
.info-invalid {
  margin-top: 16px;
  color: #d03050;
  font-size: 0.9rem;
}
.info-actions {
  display: flex;
  gap: 10px;
  margin-top: 18px;
}
.text-preview {
  margin-top: 16px;
  padding: 14px;
  border-radius: 6px;
  background: var(--board-bg-color, #fff);
  border: 1px solid var(--line-color, #e5e7eb);
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 0.9rem;
  line-height: 1.7;
}
@media (max-width: 640px) {
  .pickup-form {
    flex-direction: column;
  }
  .options-row {
    flex-direction: column;
    gap: 12px;
  }
}
</style>
