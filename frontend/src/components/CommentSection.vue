<template>
  <section class="comment-section">
    <h2 class="comment-title">
      <i class="iconfont icon-comment" aria-hidden="true"></i>
      评论 <span class="comment-count">({{ comments.length }})</span>
    </h2>

    <!-- 评论列表 -->
    <div v-if="comments.length" class="comment-list">
      <div v-for="item in rootComments" :key="item.id" class="comment-thread">
        <div class="comment-item">
          <div class="comment-avatar" :class="{ 'user-profile-trigger': item.userId }" @click="openProfile(item, $event)">
            <span class="comment-avatar-fallback">{{ (item.nickname || '匿').slice(0, 1).toUpperCase() }}</span>
            <img
              v-if="avatarSrc(item)"
              :src="avatarSrc(item)"
              :alt="item.nickname || '匿名'"
              class="comment-avatar-img"
              @error="onAvatarError"
            />
          </div>
          <div class="comment-body">
            <div class="comment-meta">
              <span class="comment-name" :class="{ 'user-profile-trigger': item.userId }" @click="openProfile(item, $event)">{{ item.nickname || '匿名' }}</span>
              <span class="comment-time">{{ formatTime(item.createTime) }}</span>
            </div>
            <p class="comment-content">{{ item.content }}</p>
            <button type="button" class="comment-reply-btn" @click="openReply(item, item)">回复</button>
          </div>
        </div>

        <!-- 楼中楼 -->
        <div v-if="repliesOf(item.id).length" class="comment-children">
          <div v-for="child in repliesOf(item.id)" :key="child.id" class="comment-item">
            <div class="comment-avatar comment-avatar-sm" :class="{ 'user-profile-trigger': child.userId }" @click="openProfile(child, $event)">
              <span class="comment-avatar-fallback">{{ (child.nickname || '匿').slice(0, 1).toUpperCase() }}</span>
              <img
                v-if="avatarSrc(child)"
                :src="avatarSrc(child)"
                :alt="child.nickname || '匿名'"
                class="comment-avatar-img"
                @error="onAvatarError"
              />
            </div>
            <div class="comment-body">
              <div class="comment-meta">
                <span class="comment-name" :class="{ 'user-profile-trigger': child.userId }" @click="openProfile(child, $event)">{{ child.nickname || '匿名' }}</span>
                <span v-if="replyTargetName(child)" class="comment-reply-to">回复 @{{ replyTargetName(child) }}</span>
                <span class="comment-time">{{ formatTime(child.createTime) }}</span>
              </div>
              <p class="comment-content">{{ child.content }}</p>
              <button type="button" class="comment-reply-btn" @click="openReply(item, child)">回复</button>
            </div>
          </div>
        </div>
      </div>
    </div>
    <div v-else class="comment-empty">还没有评论，来抢占沙发吧～</div>

    <!-- 未开启匿名评论且未登录：显示去登录浮窗 -->
    <div v-if="mustLogin" class="comment-login-panel">
      <i class="iconfont icon-user-fill" aria-hidden="true"></i>
      <div class="comment-login-text">
        <div class="comment-login-title">登录后参与评论</div>
        <div class="comment-login-desc">当前站点未开启匿名评论，请先登录后再发表</div>
      </div>
      <router-link :to="loginRoute" class="comment-login-btn">去登录</router-link>
    </div>

    <!-- 发表评论 -->
    <form v-else class="comment-form" @submit.prevent="submit">
      <div class="comment-form-title">
        <span>发表评论</span>
        <span v-if="isLogin" class="comment-identity">
          <i class="iconfont icon-user-fill"></i>
          {{ auth.displayName }}
        </span>
        <span v-if="replying" class="comment-replying">
          正在回复 @{{ replying.nickname || '匿名' }}
          <button type="button" class="comment-cancel-reply" @click="cancelReply">取消</button>
        </span>
      </div>
      <!-- 仅匿名评论（且未登录）显示昵称/邮箱；昵称统一为匿名用户，不接受用户输入 -->
      <div v-if="showGuestFields" class="comment-fields">
        <input class="comment-input" type="text" :value="ANONYMOUS_NICKNAME" readonly title="匿名评论统一显示为匿名用户" />
        <input v-model="form.email" class="comment-input" type="email" maxlength="128" placeholder="邮箱（选填）" />
      </div>
      <textarea
        ref="textareaRef"
        v-model="form.content"
        class="comment-textarea"
        maxlength="1000"
        rows="4"
        placeholder="写下你的评论…"
      ></textarea>
      <div ref="emojiAreaRef" class="comment-emoji-bar">
        <button
          type="button"
          class="comment-emoji-toggle"
          :class="{ active: emojiOpen }"
          @click="emojiOpen = !emojiOpen"
        >
          <span class="comment-emoji-face">😊</span> 表情
        </button>
        <span class="comment-hint comment-emoji-hint">点击表情插入到光标处</span>
        <div v-if="emojiOpen" class="comment-emoji-panel">
          <div v-for="group in emojiGroups" :key="group.name" class="comment-emoji-group">
            <div class="comment-emoji-group-title">{{ group.name }}</div>
            <div class="comment-emoji-grid">
              <button
                v-for="emoji in group.items"
                :key="emoji"
                type="button"
                class="comment-emoji-item"
                :title="emoji"
                @click="insertEmoji(emoji)"
              >{{ emoji }}</button>
            </div>
          </div>
        </div>
      </div>
      <div class="comment-form-footer">
        <span class="comment-hint">评论需审核通过后展示</span>
        <button type="submit" class="comment-submit" :disabled="submitting">
          {{ submitting ? '提交中…' : '提交评论' }}
        </button>
      </div>
    </form>
  </section>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useMessage } from 'naive-ui'
import { blogApi, resolveImageUrl } from '@/api/blog'
import { useAuthStore } from '@/stores/auth'
import { useUiStore } from '@/stores/ui'

// 表情分组：全部为 Unicode 字符，随正文一起提交，后端与 Laya 审核无需改动
const emojiGroups = [
  { name: '笑脸', items: ['😀', '😃', '😄', '😁', '😆', '😅', '😂', '🤣', '😊', '😇', '🙂', '🙃', '😉', '😍', '🥰', '😘'] },
  { name: '心情', items: ['😋', '😜', '🤪', '🤔', '🤨', '😐', '😑', '😶', '😏', '😒', '😔', '😢', '😭', '😤', '😡', '🤯'] },
  { name: '手势', items: ['👍', '👎', '👏', '🙌', '🤝', '🙏', '💪', '👌', '✌️', '🤞', '👋', '🤙', '☝️', '✍️', '👊', '🤟'] },
  { name: '爱心', items: ['❤️', '🧡', '💛', '💚', '💙', '💜', '🖤', '💕', '💞', '💖', '💗', '💓', '💝', '💯', '🔥', '✨'] },
  { name: '万物', items: ['🌸', '🌹', '🍀', '🌈', '☀️', '🌙', '⭐', '🎉', '🎊', '🍉', '🍺', '☕', '🐶', '🐱', '👀', '💡'] },
]

const props = defineProps({
  ltUuid: { type: String, default: '' },
})

const route = useRoute()
const message = useMessage()
const auth = useAuthStore()
const ui = useUiStore()
const comments = ref([])
const loading = ref(false)
const submitting = ref(false)
const replying = ref(null)
// 匿名评论统一昵称，不由用户输入、也不提交给后端
const ANONYMOUS_NICKNAME = '匿名用户'
const form = reactive({ email: '', content: '' })
const textareaRef = ref(null)
const emojiAreaRef = ref(null)
const emojiOpen = ref(false)

// 把表情插入到输入框当前光标处；无光标信息时追加到末尾
async function insertEmoji(emoji) {
  // 选一个即收起面板，用户需要时再点「表情」按钮重新展开
  emojiOpen.value = false
  const el = textareaRef.value
  const text = form.content || ''
  if (!el) {
    form.content = text + emoji
    return
  }
  const start = el.selectionStart ?? text.length
  const end = el.selectionEnd ?? start
  const next = text.slice(0, start) + emoji + text.slice(end)
  // 遵守 textarea 的 maxlength=1000，超出部分截断，避免绕过长度限制
  form.content = next.slice(0, 1000)
  await nextTick()
  const caret = Math.min(start + emoji.length, form.content.length)
  el.focus()
  el.setSelectionRange(caret, caret)
}

// 点击面板外部时收起表情面板
function onDocumentClick(e) {
  if (emojiOpen.value && emojiAreaRef.value && !emojiAreaRef.value.contains(e.target)) {
    emojiOpen.value = false
  }
}

const isLogin = computed(() => auth.isLogin)
const anonymousEnabled = computed(() => !!auth.config.commentAnonymous)
// 关闭匿名评论且未登录 -> 必须登录
const mustLogin = computed(() => !anonymousEnabled.value && !isLogin.value)
// 仅匿名评论且未登录时才展示游客信息填写项（登录用户一律用账号信息）
const showGuestFields = computed(() => anonymousEnabled.value && !isLogin.value)
const loginRoute = computed(() => ({
  path: '/login',
  query: { redirect: route.fullPath },
}))

const rootComments = computed(() => comments.value.filter((c) => !c.parentId || c.parentId === 0))

function repliesOf(parentId) {
  return comments.value.filter((c) => c.parentId === parentId)
}

function replyTargetName(child) {
  if (!child.replyId) return ''
  const target = comments.value.find((c) => c.id === child.replyId)
  return target?.nickname || ''
}

function formatTime(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 16)
}

/** 评论者头像地址：游客无头像返回空串，由首字母占位兜底 */
function avatarSrc(item) {
  return resolveImageUrl(item?.avatar || '')
}

/** 头像图片加载失败（404/损坏）时隐藏图片，露出底层首字母占位 */
function onAvatarError(e) {
  if (e && e.target) e.target.style.display = 'none'
}

/** 点击登录用户的头像或昵称查看资料；游客评论无 userId，不弹窗 */
function openProfile(item, event) {
  if (!item?.userId) return
  const rect = event?.currentTarget?.getBoundingClientRect?.()
  ui.openUserProfile({
    userId: String(item.userId),
    nickname: item.nickname,
    avatar: item.avatar,
    anchorRect: rect ? { left: rect.left, top: rect.top, right: rect.right, bottom: rect.bottom } : null,
  })
}

// 请求序号：切换文章时快速连续加载，只让最后一次请求的结果生效，避免旧文章评论覆盖新文章
let loadSeq = 0
async function loadComments() {
  const uuid = props.ltUuid
  const seq = ++loadSeq
  if (!uuid) {
    comments.value = []
    return
  }
  loading.value = true
  try {
    const list = (await blogApi.listComments(uuid)) || []
    if (seq === loadSeq) comments.value = list
  } catch {
    // 评论加载失败不阻塞正文
    if (seq === loadSeq) comments.value = []
  } finally {
    if (seq === loadSeq) loading.value = false
  }
}

function openReply(root, target) {
  replying.value = { root, target }
  form.content = ''
}

function cancelReply() {
  replying.value = null
}

async function submit() {
  if (mustLogin.value) {
    message.warning('请先登录后再评论')
    return
  }
  if (!form.content.trim()) {
    message.warning('请填写评论内容')
    return
  }
  submitting.value = true
  try {
    const payload = {
      ltUuid: props.ltUuid,
      content: form.content.trim(),
      parentId: replying.value ? replying.value.root.id : 0,
      replyId: replying.value && replying.value.target.id !== replying.value.root.id
        ? replying.value.target.id
        : 0,
    }
    if (!isLogin.value) {
      // 昵称不提交：匿名评论由服务端写死为「匿名用户」，不接受前端传值
      payload.email = form.email.trim() || undefined
    }
    await blogApi.submitComment(payload)
    form.content = ''
    replying.value = null
    message.success('评论已提交，审核通过后展示')
  } catch (error) {
    message.error(error.message || '评论提交失败')
  } finally {
    submitting.value = false
  }
}

// 上一篇/下一篇复用同一个 ArticleView 组件，仅路由参数变化，CommentSection 不会重新挂载。
// 监听文章 ltUuid 变化：清空旧评论、取消回复态，再加载新文章的评论。
watch(
  () => props.ltUuid,
  (uuid, oldUuid) => {
    if (uuid === oldUuid) return
    comments.value = []
    replying.value = null
    form.content = ''
    loadComments()
  },
)

onMounted(() => {
  auth.loadConfig()
  loadComments()
  document.addEventListener('click', onDocumentClick)
})

onBeforeUnmount(() => {
  document.removeEventListener('click', onDocumentClick)
})
</script>

<style scoped>
.comment-section {
  margin: 32px 0 8px;
  color: var(--text-color);
}
.comment-title {
  font-size: 1.4rem;
  margin: 0 0 20px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--line-color);
  color: var(--post-heading-color);
}
.comment-title .iconfont {
  font-size: 1.3rem;
  margin-right: 6px;
}
.comment-count {
  font-size: 1rem;
  color: var(--sec-text-color);
}
.comment-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.comment-thread {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.comment-item {
  display: flex;
  gap: 12px;
}
.comment-avatar {
  position: relative;
  flex: 0 0 40px;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: var(--link-hover-bg-color);
  color: var(--sec-text-color);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  overflow: hidden;
}
.comment-avatar-sm {
  flex-basis: 32px;
  width: 32px;
  height: 32px;
  font-size: 0.85rem;
}
/* 首字母占位在底层；头像图片绝对定位覆盖，加载失败时隐藏图片自然回退 */
.comment-avatar-fallback {
  line-height: 1;
}
.comment-avatar-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 50%;
}
.comment-body {
  flex: 1;
  min-width: 0;
}
.comment-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 4px;
}
.comment-name {
  font-weight: 600;
  color: var(--post-heading-color);
}
.user-profile-trigger {
  cursor: pointer;
}
.user-profile-trigger:hover {
  color: var(--post-link-color);
}
.comment-reply-to {
  color: var(--post-link-color);
  font-size: 0.85rem;
}
.comment-time {
  font-size: 0.8rem;
  color: var(--sec-text-color);
}
.comment-content {
  margin: 0;
  line-height: 1.7;
  color: var(--post-text-color);
  white-space: pre-wrap;
  word-break: break-word;
}
.comment-reply-btn {
  margin-top: 6px;
  padding: 0;
  border: none;
  background: none;
  color: var(--sec-text-color);
  font-size: 0.8rem;
  cursor: pointer;
}
.comment-reply-btn:hover {
  color: var(--post-link-color);
}
.comment-children {
  margin-left: 52px;
  padding-left: 14px;
  border-left: 2px solid var(--line-color);
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.comment-empty {
  padding: 24px;
  text-align: center;
  color: var(--sec-text-color);
  background: var(--link-hover-bg-color);
  border-radius: 6px;
}
.comment-login-panel {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 28px;
  padding: 20px 22px;
  border: 1px solid var(--line-color);
  border-radius: 8px;
  background: var(--board-bg-color);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);
}
.comment-login-panel > .iconfont {
  font-size: 1.8rem;
  color: var(--post-link-color);
}
.comment-login-text {
  flex: 1;
}
.comment-login-title {
  font-weight: 600;
  color: var(--post-heading-color);
}
.comment-login-desc {
  margin-top: 4px;
  font-size: 0.8rem;
  color: var(--sec-text-color);
}
.comment-login-btn {
  flex-shrink: 0;
  padding: 8px 22px;
  border-radius: 4px;
  background: var(--post-link-color);
  color: #fff;
  text-decoration: none;
}
.comment-login-btn:hover {
  background: var(--link-hover-color);
}
.comment-form {
  margin-top: 28px;
  padding: 20px;
  border: 1px solid var(--line-color);
  border-radius: 6px;
  background: var(--board-bg-color);
}
.comment-form-title {
  font-size: 1rem;
  font-weight: 600;
  margin-bottom: 14px;
  color: var(--post-heading-color);
}
.comment-identity {
  margin-left: 10px;
  font-size: 0.8rem;
  font-weight: 400;
  color: var(--post-link-color);
}
.comment-identity .iconfont {
  margin-right: 4px;
}
.comment-replying {
  margin-left: 10px;
  font-size: 0.8rem;
  font-weight: 400;
  color: var(--sec-text-color);
}
.comment-cancel-reply {
  margin-left: 6px;
  border: none;
  background: none;
  color: var(--post-link-color);
  cursor: pointer;
}
.comment-fields {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 10px;
}
.comment-input,
.comment-textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 8px 12px;
  border: 1px solid var(--line-color);
  border-radius: 4px;
  background: var(--body-bg-color);
  color: var(--text-color);
  font: inherit;
  outline: none;
}
.comment-fields .comment-input {
  flex: 1 1 180px;
  width: auto;
}
.comment-input:focus,
.comment-textarea:focus {
  border-color: var(--post-link-color);
}
.comment-textarea {
  resize: vertical;
}
.comment-emoji-bar {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 8px;
}
.comment-emoji-toggle {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border: 1px solid var(--line-color);
  border-radius: 4px;
  background: var(--body-bg-color);
  color: var(--text-color);
  font-size: 0.85rem;
  cursor: pointer;
}
.comment-emoji-toggle:hover,
.comment-emoji-toggle.active {
  border-color: var(--post-link-color);
  color: var(--post-link-color);
}
.comment-emoji-face {
  font-size: 1.1rem;
  line-height: 1;
}
.comment-emoji-hint {
  font-size: 0.75rem;
}
.comment-emoji-panel {
  position: absolute;
  bottom: calc(100% + 8px);
  left: 0;
  z-index: 20;
  width: min(360px, 90vw);
  max-height: 300px;
  overflow-y: auto;
  padding: 10px 12px;
  border: 1px solid var(--line-color);
  border-radius: 8px;
  background: var(--board-bg-color);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.12);
}
.comment-emoji-group + .comment-emoji-group {
  margin-top: 10px;
}
.comment-emoji-group-title {
  margin-bottom: 6px;
  font-size: 0.75rem;
  color: var(--sec-text-color);
}
.comment-emoji-grid {
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 2px;
}
.comment-emoji-item {
  padding: 4px 0;
  border: none;
  border-radius: 4px;
  background: none;
  font-size: 1.25rem;
  line-height: 1.2;
  cursor: pointer;
}
.comment-emoji-item:hover {
  background: var(--link-hover-bg-color);
}
.comment-form-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10px;
}
.comment-hint {
  font-size: 0.8rem;
  color: var(--sec-text-color);
}
.comment-submit {
  padding: 8px 20px;
  border: none;
  border-radius: 4px;
  background: var(--post-link-color);
  color: #fff;
  cursor: pointer;
}
.comment-submit:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.comment-submit:hover:not(:disabled) {
  background: var(--link-hover-color);
}
</style>
