<template>
  <PageLayout title="登录" :banner="banners.article" :height="45" :show-scroll-down="false" :sidebar-enabled="false">
    <div class="auth-wrap">
      <n-card class="auth-card" size="large">
        <div class="auth-head">
          <h2>欢迎回来</h2>
          <p>邮箱验证码登录，新用户首次登录自动注册</p>
        </div>

        <n-tabs v-model:value="mode" type="line" animated justify-content="space-evenly">
          <n-tab-pane name="code" tab="验证码登录">
            <n-form :model="form" label-placement="top" size="large">
              <n-form-item label="邮箱">
                <n-input v-model:value="form.email" placeholder="请输入邮箱" clearable />
              </n-form-item>
              <n-form-item label="验证码">
                <n-input-group>
                  <n-input v-model:value="form.code" placeholder="请输入验证码" clearable />
                  <n-button :disabled="countdown > 0" :loading="sending" @click="sendCode">
                    {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
                  </n-button>
                </n-input-group>
              </n-form-item>
            </n-form>
          </n-tab-pane>

          <n-tab-pane name="password" tab="密码登录">
            <n-form :model="form" label-placement="top" size="large">
              <n-form-item label="邮箱">
                <n-input v-model:value="form.email" placeholder="请输入邮箱" clearable />
              </n-form-item>
              <n-form-item label="密码">
                <n-input
                  v-model:value="form.password"
                  type="password"
                  show-password-on="click"
                  placeholder="请输入密码"
                  @keyup.enter="submit"
                />
              </n-form-item>
            </n-form>
          </n-tab-pane>
        </n-tabs>

        <n-button type="primary" block size="large" :loading="loading" class="auth-submit" @click="submit">
          登录 / 注册
        </n-button>

        <div class="auth-foot">
          <router-link to="/">返回首页</router-link>
        </div>
      </n-card>
    </div>
  </PageLayout>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NButton, NCard, NForm, NFormItem, NInput, NInputGroup, NTabPane, NTabs, useMessage } from 'naive-ui'
import PageLayout from '@/components/PageLayout.vue'
import { banners } from '@/config/site'
import { blogApi } from '@/api/blog'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const message = useMessage()

const mode = ref('code')
const loading = ref(false)
const sending = ref(false)
const countdown = ref(0)
const form = reactive({ email: '', code: '', password: '' })
let timer = null

onMounted(async () => {
  await auth.loadConfig(true)
  // 已登录用户不必重复登录
  if (auth.isLogin) {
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
  const email = form.email.trim()
  if (!email) {
    message.warning('请先填写邮箱')
    return
  }
  sending.value = true
  try {
    await blogApi.sendEmailCode(email, 'login')
    message.success('验证码已发送，请查收邮件')
    startCountdown()
  } catch (error) {
    message.error(error?.message || '验证码发送失败')
  } finally {
    sending.value = false
  }
}

async function submit() {
  const email = form.email.trim()
  if (!email) {
    message.warning('请输入邮箱')
    return
  }
  if (mode.value === 'code' && !form.code.trim()) {
    message.warning('请输入验证码')
    return
  }
  if (mode.value === 'password' && !form.password) {
    message.warning('请输入密码')
    return
  }
  loading.value = true
  try {
    const vo = await auth.login({
      codeType: mode.value,
      email,
      code: mode.value === 'code' ? form.code.trim() : undefined,
      password: mode.value === 'password' ? form.password : undefined,
    })
    message.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    if (vo.needSetPassword) {
      router.replace({ path: '/set-password', query: { redirect } })
    } else {
      router.replace(redirect || '/')
    }
  } catch (error) {
    message.error(error.message)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-wrap {
  display: flex;
  justify-content: center;
  padding: 40px 0 60px;
}
.auth-card {
  width: 100%;
  max-width: 460px;
}
.auth-head {
  text-align: center;
  margin-bottom: 24px;
}
.auth-head h2 {
  margin: 0 0 8px;
  font-size: 1.5rem;
}
.auth-head p {
  margin: 0;
  font-size: 0.85rem;
  opacity: 0.65;
}
.auth-submit {
  margin-top: 20px;
}
.auth-foot {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 18px;
  font-size: 0.85rem;
  opacity: 0.8;
}
.auth-foot a {
  color: var(--post-link-color, #30a9de);
  text-decoration: none;
}
</style>
