<template>
  <Teleport to="body">
    <div
      v-if="visible"
      ref="popoverRef"
      class="user-profile-popover"
      :style="popoverStyle"
      role="dialog"
      aria-label="用户资料"
      @click.stop
    >
      <button type="button" class="user-profile-close" aria-label="关闭" @click="close">×</button>
      <div class="user-profile-head">
        <div class="user-profile-avatar">
          <span class="user-profile-avatar-fallback">{{ (profile.nickname || '匿').slice(0, 1).toUpperCase() }}</span>
          <img
            v-if="avatarSrc"
            :src="avatarSrc"
            :alt="profile.nickname || '用户'"
            class="user-profile-avatar-img"
            @error="onAvatarError"
          />
        </div>
        <div class="user-profile-ident">
          <div class="user-profile-name">{{ profile.nickname || '匿名用户' }}</div>
          <div class="user-profile-stats">
            <span><strong>{{ follow.followingCount }}</strong> 关注</span>
            <span><strong>{{ follow.followerCount }}</strong> 粉丝</span>
          </div>
        </div>
        <button
          v-if="!isSelf"
          type="button"
          class="user-profile-follow-btn"
          :class="{ followed: follow.followed }"
          :disabled="followLoading"
          @click="toggleFollow"
        >
          {{ followLoading ? '处理中…' : (follow.followed ? '已关注' : '关注') }}
        </button>
      </div>
      <div v-if="loading" class="user-profile-tip">加载中…</div>
      <div v-else-if="error" class="user-profile-tip user-profile-error">{{ error }}</div>
    </div>
  </Teleport>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useMessage } from 'naive-ui'
import { blogApi, resolveImageUrl } from '@/api/blog'
import { useAuthStore } from '@/stores/auth'
import { useUiStore } from '@/stores/ui'

const router = useRouter()
const message = useMessage()
const auth = useAuthStore()
const ui = useUiStore()

const MARGIN = 8
const GAP = 8
const visible = ref(false)
const popoverRef = ref(null)
const anchorRect = ref(null)
const position = ref({ left: 0, top: 0, ready: false })
const userId = ref('')
const profile = ref({ nickname: '', avatar: '' })
const follow = ref({ followerCount: 0, followingCount: 0, followed: false })
const loading = ref(false)
const error = ref('')
const followLoading = ref(false)
let loadSeq = 0
let suppressOutsideClick = false

const avatarSrc = computed(() => resolveImageUrl(profile.value.avatar || ''))
const isSelf = computed(() => !!auth.user?.userId && String(auth.user.userId) === userId.value)
const popoverStyle = computed(() => ({
  left: `${position.value.left}px`,
  top: `${position.value.top}px`,
  visibility: position.value.ready ? 'visible' : 'hidden',
}))

function updatePosition() {
  const anchor = anchorRect.value
  if (!anchor) return
  const el = popoverRef.value
  const width = el?.offsetWidth || 300
  const height = el?.offsetHeight || 110
  const vw = window.innerWidth
  const vh = window.innerHeight
  let left = Math.min(Math.max(MARGIN, anchor.left), Math.max(MARGIN, vw - width - MARGIN))
  let top = anchor.bottom + GAP
  if (top + height > vh - MARGIN) {
    const above = anchor.top - height - GAP
    top = above >= MARGIN ? above : Math.max(MARGIN, vh - height - MARGIN)
  }
  position.value = { left, top, ready: true }
}

watch(
  () => ui.profileTarget,
  (target) => {
    if (!target || !target.userId) {
      visible.value = false
      return
    }
    userId.value = String(target.userId)
    profile.value = { nickname: target.nickname || '', avatar: target.avatar || '' }
    follow.value = { followerCount: 0, followingCount: 0, followed: false }
    error.value = ''
    anchorRect.value = target.anchorRect || null
    position.value = { left: 0, top: 0, ready: false }
    visible.value = true
    suppressOutsideClick = true
    requestAnimationFrame(() => { suppressOutsideClick = false })
    nextTick(updatePosition)
    loadDetail()
  },
  { immediate: true },
)

function close() {
  ui.closeUserProfile()
}

function onDocumentClick(e) {
  if (!visible.value || suppressOutsideClick) return
  if (popoverRef.value?.contains(e.target)) return
  close()
}

function onKeydown(e) {
  if (visible.value && e.key === 'Escape') close()
}

function onAvatarError(e) {
  if (e && e.target) e.target.style.display = 'none'
}

async function loadDetail() {
  const uid = userId.value
  const seq = ++loadSeq
  loading.value = true
  try {
    const [user, stats] = await Promise.all([
      blogApi.getUserProfile(uid),
      blogApi.getFollowProfile(uid),
    ])
    if (seq !== loadSeq) return
    if (user) {
      profile.value = {
        nickname: user.nickname || profile.value.nickname,
        avatar: user.avatar || '',
      }
    } else {
      error.value = '用户不存在'
    }
    if (stats) follow.value = stats
  } catch (e) {
    if (seq === loadSeq) error.value = e.message || '资料加载失败'
  } finally {
    if (seq === loadSeq) {
      loading.value = false
      nextTick(updatePosition)
    }
  }
}

async function toggleFollow() {
  if (!auth.isLogin) {
    message.warning('请先登录后再关注用户')
    close()
    router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
    return
  }
  if (!userId.value || followLoading.value) return
  followLoading.value = true
  try {
    if (follow.value.followed) {
      await blogApi.unfollowUser(userId.value)
      follow.value.followed = false
      follow.value.followerCount = Math.max(0, follow.value.followerCount - 1)
      message.success('已取消关注')
    } else {
      await blogApi.followUser(userId.value)
      follow.value.followed = true
      follow.value.followerCount += 1
      message.success('关注成功')
    }
  } catch (e) {
    message.error(e.message || '操作失败')
    await loadDetail()
  } finally {
    followLoading.value = false
  }
}

onMounted(() => {
  document.addEventListener('click', onDocumentClick)
  document.addEventListener('keydown', onKeydown)
  window.addEventListener('resize', close)
  window.addEventListener('scroll', close, true)
})
onBeforeUnmount(() => {
  document.removeEventListener('click', onDocumentClick)
  document.removeEventListener('keydown', onKeydown)
  window.removeEventListener('resize', close)
  window.removeEventListener('scroll', close, true)
})
</script>

<style scoped>
.user-profile-popover {
  position: fixed;
  z-index: 2000;
  width: 300px;
  max-width: calc(100vw - 16px);
  padding: 12px 14px;
  border: 1px solid var(--line-color);
  border-radius: 8px;
  background: var(--board-bg-color);
  color: var(--text-color);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.16);
}
.user-profile-close {
  position: absolute;
  top: 6px;
  right: 8px;
  padding: 0;
  border: none;
  background: none;
  color: var(--sec-text-color);
  font-size: 1.1rem;
  line-height: 1;
  cursor: pointer;
}
.user-profile-close:hover {
  color: var(--text-color);
}
.user-profile-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-right: 14px;
}
.user-profile-avatar {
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
  font-size: 1rem;
  font-weight: 600;
  overflow: hidden;
}
.user-profile-avatar-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 50%;
}
.user-profile-ident {
  flex: 1;
  min-width: 0;
}
.user-profile-name {
  font-size: 0.95rem;
  font-weight: 600;
  color: var(--post-heading-color);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.user-profile-stats {
  display: flex;
  gap: 12px;
  margin-top: 4px;
  font-size: 0.78rem;
  color: var(--sec-text-color);
}
.user-profile-stats strong {
  color: var(--post-heading-color);
}
.user-profile-follow-btn {
  flex-shrink: 0;
  padding: 5px 12px;
  border: 1px solid var(--post-link-color);
  border-radius: 4px;
  background: var(--post-link-color);
  color: #fff;
  font-size: 0.78rem;
  cursor: pointer;
}
.user-profile-follow-btn:hover:not(:disabled) {
  background: var(--link-hover-color);
}
.user-profile-follow-btn.followed {
  border-color: var(--line-color);
  background: transparent;
  color: var(--sec-text-color);
}
.user-profile-follow-btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}
.user-profile-tip {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px solid var(--line-color);
  font-size: 0.78rem;
  color: var(--sec-text-color);
}
.user-profile-error {
  color: #d03050;
}
</style>
