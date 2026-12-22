<template>
  <PageLayout title="设置密码" :banner="banners.article" :height="45" :show-scroll-down="false" :sidebar-enabled="false">
    <div class="auth-wrap">
      <n-card class="auth-card" size="large">
        <div class="auth-head">
          <h2>{{ hasPassword ? '修改密码' : '设置密码' }}</h2>
          <p>{{ hasPassword ? '为保障账号安全，修改密码需验证邮箱' : '设置密码后，下次即可使用邮箱+密码登录' }}</p>
        </div>

        <n-alert v-if="!auth.isLogin" type="warning" style="margin-bottom: 16px">
          请先登录后再设置密码。<router-link to="/login">去登录</router-link>
        </n-alert>

        <template v-else>
          <n-form :model="form" label-placement="top" size="large">
            <n-form-item label="新密码">
              <n-input
                v-model:value="form.newPassword"
                type="password"
                show-password-on="click"
                placeholder="请输入新密码（至少 6 位）"
              />
            </n-form-item>
            <n-form-item label="确认密码">
              <n-input
                v-model:value="form.confirm"
                type="password"
                show-password-on="click"
                placeholder="请再次输入新密码"
              />
            </n-form-item>
            <n-form-item v-if="hasPassword" label="邮箱验证码">
              <n-input-group>
                <n-input v-model:value="form.code" placeholder="请输入邮箱验证码" clearable />
                <n-button :disabled="countdown > 0" :loading="sending" @click="sendCode">
                  {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
                </n-button>
              </n-input-group>
            </n-form-item>
          </n-form>

          <n-button type="primary" block size="large" :loading="loading" class="auth-submit" @click="submit">
            保存
          </n-button>
          <div v-if="auth.needSetPassword" class="auth-foot" style="justify-content: center">
            <button class="skip-link" @click="skip">稍后再说</button>
          </div>
        </template>
      </n-card>
    </div>
  </PageLayout>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NAlert, NButton, NCard, NForm, NFormItem, NInput, NInputGroup, useMessage,
} from 'naive-ui'
import PageLayout from '@/components/PageLayout.vue'
import { banners } from '@/config/site'
import { blogApi } from '@/api/blog'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const message = useMessage()

const loading = ref(false)
const sending = ref(false)
const countdown = ref(0)
const form = reactive({ newPassword: '', confirm: '', code: '' })
let timer = null

const hasPassword = computed(() => !auth.user?.needSetPassword)

onMounted(async () => {
  if (auth.isLogin && !auth.user) {
    try { await auth.fetchCurrent() } catch { /* ignore */ }
  }
})
onBeforeUnmount(() => clearInterval(timer))

function startCountdown() {
  countdown.value = 60
  clearInterval(timer)
  timer = setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) clearInterval(timer)
  }, 1000)
}

async function sendCode() {
  const email = auth.user?.email
  if (!email) return message.warning('无法获取邮箱')
  sending.value = true
  try {
    await blogApi.sendEmailCode(email, 'password')
    message.success('验证码已发送，请查收邮件')
    startCountdown()
  } catch (error) {
    message.error(error?.message || '验证码发送失败')
  } finally {
    sending.value = false
  }
}

async function submit() {
  if (!form.newPassword || form.newPassword.length < 6) return message.warning('密码至少 6 位')
  if (form.newPassword !== form.confirm) return message.warning('两次密码不一致')
  if (hasPassword.value && !form.code.trim()) return message.warning('请输入邮箱验证码')
  loading.value = true
  try {
    await auth.setPassword({
      newPassword: form.newPassword,
      code: hasPassword.value ? form.code.trim() : undefined,
    })
    message.success('密码设置成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    router.replace(redirect || '/')
  } catch (error) {
    message.error(error.message)
  } finally {
    loading.value = false
  }
}

function skip() {
  const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
  router.replace(redirect || '/')
}
</script>

<style scoped>
.auth-wrap { display: flex; justify-content: center; padding: 40px 0 60px; }
.auth-card { width: 100%; max-width: 460px; }
.auth-head { text-align: center; margin-bottom: 24px; }
.auth-head h2 { margin: 0 0 8px; font-size: 1.5rem; }
.auth-head p { margin: 0; font-size: 0.85rem; opacity: 0.65; }
.auth-submit { margin-top: 20px; }
.auth-foot { margin-top: 18px; text-align: center; font-size: 0.85rem; }
.auth-foot a { color: var(--post-link-color, #30a9de); }
.skip-link { border: none; background: none; color: var(--sec-text-color, #888); cursor: pointer; text-decoration: underline; }
</style>
