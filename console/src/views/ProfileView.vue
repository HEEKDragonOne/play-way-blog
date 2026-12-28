<script setup>
import { onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDivider,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NTag,
  useMessage,
} from 'naive-ui'
import { CopyOutline } from '@vicons/ionicons5'
import PageHeader from '@/components/PageHeader.vue'
import ImageUpload from '@/components/ImageUpload.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import UserGradeProgress from '@/components/UserGradeProgress.vue'
import { useAuthStore } from '@/stores/auth'
import { blogApi } from '@/api/blog'

const message = useMessage()
const auth = useAuthStore()
const loading = ref(false)
const saving = ref(false)
const profile = ref(null)

const form = reactive({
  username: '',
  nickname: '',
  avatar: '',
  email: '',
  phone: '',
})

/** 登录账号一经注册不可修改，个人信息页仅允许改昵称等资料 */

const pwdForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const changingPwd = ref(false)

async function changePassword() {
  if (!pwdForm.oldPassword || !pwdForm.newPassword) {
    message.warning('请填写旧密码和新密码')
    return
  }
  if (pwdForm.newPassword !== pwdForm.confirm) {
    message.warning('两次输入的新密码不一致')
    return
  }
  changingPwd.value = true
  try {
    await blogApi.changePassword({
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword,
    })
    message.success('密码修改成功，下次登录请使用新密码')
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    pwdForm.confirm = ''
  } catch (error) {
    message.error(error.message)
  } finally {
    changingPwd.value = false
  }
}

async function loadProfile() {
  loading.value = true
  try {
    const data = await blogApi.getProfile()
    profile.value = data
    auth.updateAvatar(data.avatar)
    Object.assign(form, {
      username: data.username || '',
      nickname: data.nickname || '',
      avatar: data.avatar || '',
      email: data.email || '',
      phone: data.phone || '',
    })
  } catch (error) {
    message.error(error.message)
  } finally {
    loading.value = false
  }
}

onMounted(loadProfile)

async function save() {
  saving.value = true
  try {
    await blogApi.updateProfile({
      username: form.username.trim(),
      nickname: form.nickname.trim(),
      avatar: form.avatar || null,
      email: form.email || null,
      phone: form.phone || null,
    })
    message.success('个人信息已保存')
    await loadProfile()
  } catch (error) {
    message.error(error.message)
  } finally {
    saving.value = false
  }
}

/**
 * 头像上传成功后的即时持久化回调。
 * 后端 updateProfile 会全量 set 字段，因此带上当前表单的最新值一起提交，
 * 避免“上传头像”把尚未保存的昵称/邮箱等清空。
 */
async function persistAvatar(url) {
  form.avatar = url
  await blogApi.updateProfile({
    username: form.username.trim(),
    nickname: form.nickname.trim(),
    avatar: url,
    email: form.email || null,
    phone: form.phone || null,
  })
  // 同步头像预览、个人信息头部与顶栏
  if (profile.value) profile.value.avatar = url
  auth.updateAvatar(url)
}

async function copy(text, label) {
  if (!text) return
  try {
    await navigator.clipboard.writeText(String(text))
    message.success(`${label}已复制`)
  } catch {
    message.warning('复制失败，请手动选择复制')
  }
}
</script>

<template>
  <div class="profile-page">
    <PageHeader title="个人信息">
      <template #actions>
        <n-button type="primary" size="small" :loading="saving" @click="save">保存修改</n-button>
      </template>
    </PageHeader>

    <n-card size="small" :loading="loading">
      <div class="profile-head">
        <UserAvatar :src="profile?.avatar" :name="profile?.username" :size="64" />
        <div class="profile-head-info">
          <div class="profile-name">{{ profile?.nickname || profile?.username || '—' }}</div>
          <div class="profile-sub">
            <span>@{{ profile?.username || '—' }}</span>
            <n-tag v-if="profile?.grade" size="small" bordered="false" type="info">
              {{ profile.grade.levelCode }} · {{ profile.grade.levelName }}
            </n-tag>
            <n-tag v-if="profile?.role" size="small" bordered="false">{{ profile.role }}</n-tag>
            <n-tag size="small" bordered="false" :type="profile?.status === 1 ? 'success' : 'error'">
              {{ profile?.status === 1 ? '启用' : '禁用' }}
            </n-tag>
          </div>
          <div class="profile-id">
            <span>{{ profile?.ltUuid || '—' }}</span>
            <n-button quaternary size="tiny" @click="copy(profile?.ltUuid, '用户 ID')">
              <template #icon><n-icon :component="CopyOutline" /></template>
            </n-button>
          </div>
        </div>
      </div>

      <div v-if="profile?.grade" class="grade-section">
        <UserGradeProgress :grade="profile.grade" />
      </div>

      <div class="profile-divider">可修改资料</div>

      <n-form label-placement="left" label-width="100" size="small">
        <n-form-item label="登录账号">
          <n-input
            v-model:value="form.username"
            disabled
          />
          <template #help>
            <span style="font-size: 12px; color: var(--text-3)">登录账号不可修改</span>
          </template>
        </n-form-item>
        <n-form-item label="昵称">
          <n-input v-model:value="form.nickname" placeholder="显示昵称" />
        </n-form-item>
        <n-form-item label="头像">
          <ImageUpload v-model="form.avatar" :persist="persistAvatar" shape="round" :width="72" :max-size-mb="5" />
        </n-form-item>
        <n-form-item label="邮箱">
          <n-input v-model:value="form.email" placeholder="邮箱（可选）" />
        </n-form-item>
        <n-form-item label="手机号">
          <n-input v-model:value="form.phone" placeholder="手机号（可选）" />
        </n-form-item>
      </n-form>
    </n-card>

    <n-card size="small" style="margin-top: 16px">
      <div class="profile-divider" style="margin-top: 0; padding-top: 0; border-top: none">修改密码</div>
      <n-form label-placement="left" label-width="100" size="small">
        <n-form-item label="旧密码">
          <n-input v-model:value="pwdForm.oldPassword" type="password" show-password-on="click" placeholder="请输入当前密码" />
        </n-form-item>
        <n-form-item label="新密码">
          <n-input v-model:value="pwdForm.newPassword" type="password" show-password-on="click" placeholder="请输入新密码" />
        </n-form-item>
        <n-form-item label="确认密码">
          <n-input v-model:value="pwdForm.confirm" type="password" show-password-on="click" placeholder="请再次输入新密码" />
        </n-form-item>
        <n-form-item>
          <n-button type="primary" size="small" :loading="changingPwd" @click="changePassword">修改密码</n-button>
        </n-form-item>
      </n-form>
    </n-card>
  </div>
</template>

<style scoped>
.profile-page :deep(.profile-head) {
  display: flex;
  align-items: center;
  gap: 16px;
}
.profile-page :deep(.profile-name) {
  font-size: 16px;
  font-weight: 500;
  color: var(--text-1);
}
.profile-page :deep(.profile-sub) {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
  font-size: 12px;
  color: var(--text-3);
}
.profile-page :deep(.profile-id) {
  display: flex;
  align-items: center;
  gap: 2px;
  margin-top: 2px;
  font-size: 12px;
  color: var(--text-3);
}
.profile-page :deep(.profile-id .n-button) {
  color: var(--text-3);
}
.profile-page :deep(.grade-section) {
  margin-top: 16px;
}
.profile-page :deep(.profile-divider) {
  margin: 20px 0 12px;
  padding-top: 16px;
  border-top: 1px solid var(--border);
  font-size: 13px;
  font-weight: 500;
  color: var(--text-1);
}
</style>
