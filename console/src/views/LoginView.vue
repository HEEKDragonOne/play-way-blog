<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCheckbox,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  useMessage,
} from 'naive-ui'
import {
  BarChartOutline,
  CheckmarkCircleOutline,
  ColorPaletteOutline,
  DocumentTextOutline,
  LockClosedOutline,
  PersonOutline,
  RocketOutline,
  SparklesOutline,
} from '@vicons/ionicons5'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { blogApi } from '@/api/blog'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const app = useAppStore()
const message = useMessage()

const formRef = ref(null)
const loading = ref(false)
const remember = ref(true)

const form = reactive({
  username: 'admin',
  password: '',
  code: '',
})

const rules = {
  username: { required: true, message: '请输入账号', trigger: ['blur', 'input'] },
  password: { required: true, message: '请输入密码', trigger: ['blur', 'input'] },
  code: { required: true, message: '请输入验证码', trigger: ['blur', 'input'] },
}

// 验证码
const captchaEnabled = ref(true)
const captchaImg = ref('')
const captchaUuid = ref('')

async function loadCaptcha() {
  try {
    const data = await blogApi.getCaptcha()
    captchaEnabled.value = data?.captchaEnabled !== false
    captchaImg.value = data?.img || ''
    captchaUuid.value = data?.uuid || ''
    form.code = ''
  } catch (error) {
    // 验证码服务不可用时不阻断登录流程，由后端登录/演示逻辑兜底
    captchaEnabled.value = false
    captchaImg.value = ''
    captchaUuid.value = ''
  }
}

onMounted(loadCaptcha)

const features = [
  { icon: DocumentTextOutline, title: '内容管理', text: '文章、分类、标签一站式维护' },
  { icon: ColorPaletteOutline, title: '站点外观', text: 'Banner、页脚与主题配置' },
  { icon: BarChartOutline, title: '数据概览', text: '发布趋势与内容结构一目了然' },
]

async function handleLogin() {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  loading.value = true
  try {
    // 账号密码与验证码由后端登录接口统一校验（验证码一次性）
    await auth.login({
      username: form.username.trim(),
      password: form.password,
      uuid: captchaUuid.value,
      code: captchaEnabled.value ? form.code.trim() : '',
      remember: remember.value,
    })
    message.success(`欢迎回来，${auth.user?.name || '管理员'}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
    router.replace(redirect)
  } catch (error) {
    // 登录失败：刷新验证码并清空输入，避免一次性验证码被消费后无法重试
    if (captchaEnabled.value) {
      await loadCaptcha()
    }
    message.error(error.message)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page" :class="{ 'is-dark': app.dark }">
    <div class="login-visual">
      <div class="visual-orb orb-1"></div>
      <div class="visual-orb orb-2"></div>
      <div class="visual-inner">
        <div class="visual-brand">
          <div class="brand-mark"><img src="/img/logo.png" alt="Logo" /></div>
          <div>
            <strong>墨水记忆</strong>
            <span>博客内容管理后台</span>
          </div>
        </div>
        <h1>让每一次记录<br />都更从容。</h1>
        <p class="visual-desc">
          与墨水记忆前台对应的管理后台，使用 Vite + Vue 3 + Naive UI 构建。
        </p>
        <div class="feature-list">
          <div v-for="item in features" :key="item.title" class="feature-item">
            <div class="feature-icon">
              <n-icon :component="item.icon" :size="18" />
            </div>
            <div>
              <strong>{{ item.title }}</strong>
              <p>{{ item.text }}</p>
            </div>
          </div>
        </div>
      </div>
      <div class="visual-foot">Vite 7 · Vue 3 · Naive UI · ECharts · md-editor-v3</div>
    </div>

    <div class="login-panel">
      <div class="login-card">
        <div class="login-head">
          <n-icon :component="RocketOutline" :size="30" class="login-icon" />
          <h2>登录控制台</h2>
          <p>使用管理员账号继续</p>
        </div>

        <n-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="handleLogin">
          <n-form-item path="username" :show-label="false">
            <n-input v-model:value="form.username" placeholder="账号">
              <template #prefix>
                <n-icon :component="PersonOutline" />
              </template>
            </n-input>
          </n-form-item>
          <n-form-item path="password" :show-label="false">
            <n-input
              v-model:value="form.password"
              type="password"
              show-password-on="click"
              placeholder="密码"
            >
              <template #prefix>
                <n-icon :component="LockClosedOutline" />
              </template>
            </n-input>
          </n-form-item>
          <n-form-item v-if="captchaEnabled" path="code" :show-label="false">
            <div class="captcha-row">
              <n-input
                v-model:value="form.code"
                placeholder="验证码"
                maxlength="8"
                @keyup.enter="handleLogin"
              >
                <template #prefix>
                  <n-icon :component="SparklesOutline" />
                </template>
              </n-input>
              <img
                v-if="captchaImg"
                class="captcha-img"
                :src="captchaImg"
                alt="点击刷新验证码"
                title="点击刷新验证码"
                @click="loadCaptcha"
              />
              <n-button v-else class="captcha-img" quaternary @click="loadCaptcha">刷新</n-button>
            </div>
          </n-form-item>
          <div class="login-options">
            <n-checkbox v-model:checked="remember">记住账号</n-checkbox>
            <span class="demo-tip">初始账号 admin，密码由管理员配置</span>
          </div>
          <n-button type="primary" block size="large" :loading="loading" @click="handleLogin">
            登录
          </n-button>
        </n-form>

        <div class="login-foot">
          <n-icon :component="CheckmarkCircleOutline" :size="14" />
          账号由管理员统一分配，忘记密码请联系管理员重置
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  min-height: 100vh;
  background: var(--bg-app);
}

.login-page.is-dark {
  background: var(--bg-app);
}

.login-visual {
  position: relative;
  overflow: hidden;
  padding: 56px 64px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  color: #fff;
  background: linear-gradient(150deg, #1d2b3a 0%, #2f4154 55%, #2b5f7a 100%);
}

.visual-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(2px);
  opacity: 0.55;
}

.orb-1 {
  width: 380px;
  height: 380px;
  right: -120px;
  top: -110px;
  background: radial-gradient(circle at 30% 30%, rgba(48, 169, 222, 0.55), transparent 65%);
}

.orb-2 {
  width: 300px;
  height: 300px;
  left: -100px;
  bottom: -80px;
  background: radial-gradient(circle at 60% 40%, rgba(110, 208, 240, 0.35), transparent 65%);
}

.visual-inner {
  position: relative;
  z-index: 1;
}

.visual-brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: linear-gradient(135deg, #30a9de, #6ed0f0);
  font-size: 21px;
  font-weight: 700;
}

.brand-mark img {
  width: 100%;
  height: 100%;
  border-radius: inherit;
  object-fit: cover;
}

.visual-brand strong {
  display: block;
  font-size: 17px;
}

.visual-brand span {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.6);
}

.login-visual h1 {
  margin: 48px 0 16px;
  font-size: 40px;
  line-height: 1.3;
  font-weight: 600;
  letter-spacing: 1px;
}

.visual-desc {
  max-width: 420px;
  margin: 0;
  color: rgba(255, 255, 255, 0.66);
  font-size: 14px;
  line-height: 1.8;
}

.feature-list {
  margin-top: 36px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.feature-item {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.feature-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.1);
  color: #6ed0f0;
  flex-shrink: 0;
}

.feature-item strong {
  font-size: 14px;
}

.feature-item p {
  margin: 3px 0 0;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.55);
}

.visual-foot {
  position: relative;
  z-index: 1;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.35);
}

.login-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px;
}

.login-card {
  width: 100%;
  max-width: 400px;
  padding: 36px 34px 28px;
  background: var(--bg-surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-lg);
}

.login-head {
  text-align: center;
  margin-bottom: 28px;
}

.login-icon {
  color: var(--brand);
}

.login-head h2 {
  margin: 12px 0 6px;
  font-size: 24px;
  font-weight: 600;
}

.login-head p {
  margin: 0;
  font-size: 13px;
  color: var(--text-3);
}

.captcha-row {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}

.captcha-row :deep(.n-input) {
  flex: 1;
  min-width: 0;
}

.captcha-img {
  flex: none;
  width: 120px;
  height: 40px;
  border-radius: 6px;
  cursor: pointer;
  object-fit: fill;
  border: 1px solid var(--border-color, #d0d7de);
  background: #f5f7fa;
}

.login-options {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
  gap: 12px;
}

.demo-tip {
  font-size: 12px;
  color: var(--text-3);
}

.login-foot {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  margin-top: 24px;
  font-size: 12px;
  color: var(--text-3);
}

@media (max-width: 900px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .login-visual {
    display: none;
  }

  .login-panel {
    min-height: 100vh;
  }
}
</style>
