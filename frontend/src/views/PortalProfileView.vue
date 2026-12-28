<template>
  <PageLayout title="个人中心" :banner="banners.article" :height="45" :show-scroll-down="false" :sidebar-enabled="false">
    <div class="profile-wrap">
      <n-card v-if="!auth.isLogin" size="large">
        <n-empty description="请先登录">
          <template #extra>
            <n-button type="primary" @click="router.push('/login')">去登录</n-button>
          </template>
        </n-empty>
      </n-card>

      <template v-else>
        <n-card size="large" class="profile-card">
          <div class="profile-head">
            <div class="avatar-uploader" :class="{ 'is-uploading': avatarUploading }" title="点击更换头像" @click="openAvatarPicker">
              <img
                v-if="avatarUrl"
                :src="avatarUrl"
                class="profile-avatar-img"
                alt="头像"
                @error="onAvatarError"
              />
              <n-avatar v-else round :size="64">
                {{ (displayName || 'U').slice(0, 1).toUpperCase() }}
              </n-avatar>
              <button
                type="button"
                class="avatar-edit-btn"
                :disabled="avatarUploading"
                title="更换头像"
                @click.stop="openAvatarPicker"
              >
                <i class="iconfont icon-image" v-if="!avatarUploading"></i>
                <span v-else class="avatar-spinner"></span>
              </button>
              <input
                ref="avatarInput"
                type="file"
                accept="image/jpeg,image/png,image/webp"
                class="avatar-file-input"
                @change="onAvatarChange"
              />
            </div>
            <div class="profile-info">
              <div class="profile-name-row">
                <template v-if="editingName">
                  <n-input
                    v-model:value="draftName"
                    size="small"
                    maxlength="20"
                    show-count
                    class="name-input"
                    placeholder="请输入用户名"
                    @keyup.enter="saveName"
                  />
                  <n-button size="small" type="primary" :loading="nameSaving" @click="saveName">保存</n-button>
                  <n-button size="small" quaternary @click="cancelEditName">取消</n-button>
                </template>
                <template v-else>
                  <div class="profile-name">{{ displayName }}</div>
                  <n-button size="tiny" quaternary title="修改用户名" @click="startEditName">修改</n-button>
                </template>
              </div>
              <div v-if="cooldownText" class="name-cooldown">{{ cooldownText }}</div>
              <div class="profile-email">{{ auth.user?.email }}</div>
              <!-- 用户 ID（ltuuid）+ 复制图标 -->
              <div class="profile-id" title="点击复制用户 ID">
                <span class="profile-id-value">{{ auth.user?.userId || '—' }}</span>
                <n-button size="tiny" quaternary title="复制用户 ID" @click="copyId">
                  <i class="iconfont icon-copy"></i>
                </n-button>
              </div>
            </div>
            <n-button class="logout-btn" @click="doLogout">退出登录</n-button>
          </div>

          <div v-if="auth.user?.grade" class="grade-section">
            <div class="section-title">等级进度</div>
            <UserGradeProgress :grade="auth.user.grade" />
          </div>

          <n-divider />

          <div class="section-title">账号安全</div>
          <div class="security-row">
            <div>
              <div class="security-label">登录密码</div>
              <div class="security-desc">
                {{ auth.user?.passwordSet ? '已设置，可使用邮箱+密码登录' : '尚未设置，当前仅支持验证码登录' }}
              </div>
            </div>
            <n-button
              type="primary"
              size="small"
              @click="router.push({ path: '/set-password', query: { redirect: '/profile' } })"
            >
              {{ auth.user?.passwordSet ? '修改密码' : '设置密码' }}
            </n-button>
          </div>
        </n-card>
      </template>
    </div>
  </PageLayout>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { NAvatar, NButton, NCard, NDivider, NEmpty, NInput, useMessage } from 'naive-ui'
import PageLayout from '@/components/PageLayout.vue'
import UserGradeProgress from '@/components/UserGradeProgress.vue'
import { banners } from '@/config/site'
import { resolveImageUrl } from '@/api/blog'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()
const message = useMessage()

// 头像上传：前端预校验类型与大小（后端仍会做魔数复核，前端仅提升体验）
const avatarInput = ref(null)
const avatarUploading = ref(false)
const avatarBroken = ref(false)
const AVATAR_MAX_BYTES = 2 * 1024 * 1024
const AVATAR_ALLOWED = ['image/jpeg', 'image/png', 'image/webp']

// 用原生 img 渲染头像（与后台列表一致），加载失败回退到首字母
const avatarUrl = computed(() => {
  if (avatarBroken.value) return ''
  return resolveImageUrl(auth.user?.avatar || '')
})
function onAvatarError() {
  avatarBroken.value = true
}
watch(() => auth.user?.avatar, () => { avatarBroken.value = false })

// 点击头像区域任意位置即可选择图片，不必再点右下角蓝色小按钮
function openAvatarPicker() {
  if (avatarUploading.value) return
  avatarInput.value?.click()
}

async function onAvatarChange(event) {
  const file = event.target.files?.[0]
  // 重置 input，允许重复选同一文件
  event.target.value = ''
  if (!file) return
  if (!AVATAR_ALLOWED.includes(file.type)) {
    message.warning('仅支持 JPG、PNG、WebP 格式的图片')
    return
  }
  if (file.size > AVATAR_MAX_BYTES) {
    message.warning('头像不能超过 2MB')
    return
  }
  avatarUploading.value = true
  try {
    await auth.updateAvatar(file)
    message.success('头像已更新')
  } catch (error) {
    message.error(error?.message || '上传失败')
  } finally {
    avatarUploading.value = false
  }
}

const editingName = ref(false)
const draftName = ref('')
const nameSaving = ref(false)

const displayName = computed(() => auth.displayName || auth.user?.email || 'U')

/** 用户名冷却剩余秒数（本地倒计时，刷新后以服务端为准） */
const cooldown = ref(0)

function syncCooldown() {
  cooldown.value = Number(auth.user?.nicknameCooldownRemaining || 0)
}

const cooldownText = computed(() => {
  const s = cooldown.value
  if (s <= 0) return ''
  if (s >= 86400) return `${Math.ceil(s / 86400)} 天后可再次修改`
  if (s >= 3600) return `${Math.ceil(s / 3600)} 小时后可再次修改`
  return `${Math.ceil(s / 60)} 分钟后可再次修改`
})

onMounted(async () => {
  if (auth.isLogin && !auth.user) {
    try { await auth.fetchCurrent() } catch { /* ignore */ }
  }
  syncCooldown()
  if (cooldown.value > 0) {
    startCountdown()
  }
})

let countdownTimer = null
function startCountdown() {
  clearInterval(countdownTimer)
  countdownTimer = setInterval(() => {
    if (cooldown.value > 0) {
      cooldown.value -= 1
      if (cooldown.value <= 0) clearInterval(countdownTimer)
    }
  }, 1000)
}

function startEditName() {
  if (cooldown.value > 0) {
    message.warning(`用户名修改过于频繁，${cooldownText.value}`)
    return
  }
  draftName.value = auth.user?.nickname || ''
  editingName.value = true
}

function cancelEditName() {
  editingName.value = false
  draftName.value = ''
}

async function saveName() {
  const name = (draftName.value || '').trim()
  if (!name) {
    message.warning('用户名不能为空')
    return
  }
  if (name === auth.user?.nickname) {
    editingName.value = false
    return
  }
  nameSaving.value = true
  try {
    await auth.updateNickname(name)
    editingName.value = false
    syncCooldown()
    startCountdown()
    message.success('用户名已修改')
  } catch (error) {
    message.error(error?.message || '修改失败')
  } finally {
    nameSaving.value = false
  }
}

async function copyId() {
  const id = auth.user?.userId
  if (!id) return
  try {
    await navigator.clipboard.writeText(String(id))
    message.success('用户 ID 已复制')
  } catch {
    message.warning('复制失败，请手动选择复制')
  }
}

async function doLogout() {
  await auth.logout()
  message.success('已退出登录')
  router.replace('/')
}
</script>

<style scoped>
.profile-wrap { display: flex; justify-content: center; padding: 40px 0 60px; }
.profile-card { width: 100%; max-width: 640px; }
.profile-head { display: flex; align-items: center; gap: 16px; }
.avatar-uploader {
  position: relative;
  flex-shrink: 0;
  width: 64px;
  height: 64px;
  cursor: pointer;
  border-radius: 50%;
}
.avatar-uploader.is-uploading { cursor: wait; }
.profile-avatar-img {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  object-fit: cover;
  display: block;
}
.avatar-edit-btn {
  position: absolute;
  right: -2px;
  bottom: -2px;
  width: 24px;
  height: 24px;
  border: 2px solid #fff;
  border-radius: 50%;
  background: var(--primary-color, #409eff);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  padding: 0;
  font-size: 12px;
}
.avatar-edit-btn:disabled { opacity: 0.6; cursor: not-allowed; }
.avatar-spinner {
  width: 12px;
  height: 12px;
  border: 2px solid rgba(255, 255, 255, 0.4);
  border-top-color: #fff;
  border-radius: 50%;
  animation: avatar-spin 0.7s linear infinite;
}
@keyframes avatar-spin { to { transform: rotate(360deg); } }
.avatar-file-input { display: none; }
.profile-info { flex: 1; min-width: 0; }
.profile-name-row { display: flex; align-items: center; gap: 8px; }
.profile-name { font-size: 1.2rem; font-weight: 600; }
.name-cooldown { font-size: 0.75rem; color: #e8a33d; margin-top: 4px; }
.profile-email { font-size: 0.85rem; opacity: 0.6; margin-top: 4px; }
.profile-id { display: flex; align-items: center; gap: 4px; margin-top: 6px; font-size: 0.8rem; opacity: 0.7; }
.profile-id-value { font-family: monospace; user-select: all; }
.name-input { max-width: 240px; }
.logout-btn { flex-shrink: 0; }
.section-title { font-weight: 600; margin-bottom: 16px; }
.grade-section { margin-top: 20px; }
.security-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 16px;
  border: 1px solid var(--line-color, #e5e7eb);
  border-radius: 6px;
}
.security-label { font-weight: 500; }
.security-desc { font-size: 0.8rem; opacity: 0.6; margin-top: 4px; }
</style>
