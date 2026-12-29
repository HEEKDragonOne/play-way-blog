<template>
  <n-config-provider
    :locale="zhCN"
    :date-locale="dateZhCN"
    :theme="theme.isDark ? darkTheme : null"
    :theme-overrides="themeOverrides"
  >
    <n-message-provider>
      <div v-if="!blog.isReady" class="boot-loading">
        <div class="boot-spinner"></div>
        <p>{{ blog.error || '正在加载站点…' }}</p>
      </div>
      <template v-else>
        <router-view />
        <DailyLoginReward />
        <SearchModal />
        <UserProfileModal />
        <BackToTop />
        <!-- 鼠标点击特效由后台站点设置控制，两个开关都关闭时不挂载 -->
        <ClickEffects v-if="effectsEnabled" :config="clickEffects" />
      </template>
      <!-- 看门狗独立于博客数据加载；是否挂载完全由后台配置决定 -->
      <PetDog v-if="petReady && petConfig" :config="petConfig" />
    </n-message-provider>
  </n-config-provider>
</template>

<script setup>
import { computed, defineAsyncComponent, onMounted, ref } from 'vue'
import { NConfigProvider, NMessageProvider, darkTheme, zhCN, dateZhCN } from 'naive-ui'
import SearchModal from '@/components/SearchModal.vue'
import BackToTop from '@/components/BackToTop.vue'
import ClickEffects from '@/components/ClickEffects.vue'
import DailyLoginReward from '@/components/DailyLoginReward.vue'
import UserProfileModal from '@/components/UserProfileModal.vue'
import { clickEffects } from '@/config/site'
import { blogApi } from '@/api/blog'
import { useFullBackground } from '@/composables/useFullBackground'

// 桌宠较重，异步加载：拆成独立 chunk，不阻塞首屏
const PetDog = defineAsyncComponent(() => import('@/components/PetDog.vue'))
import { useThemeStore } from '@/stores/theme'
import { useBlogStore } from '@/stores/blog'
import { useAuthStore } from '@/stores/auth'

const theme = useThemeStore()
const blog = useBlogStore()
const auth = useAuthStore()

// 全屏背景模式：根据后台配置与当前页面 banner 切换 body 背景
useFullBackground()

// 恢复前台登录态与公开配置（token 存在时拉取当前用户；失败由 store 自行清理）
auth.loadConfig()
if (auth.isLogin) {
  auth.fetchCurrent().catch(() => {})
}

/** 看门狗展示配置：后台关闭或接口失败时不挂载，避免退回前端默认值 */
const petConfig = ref(null)
const petReady = ref(false)

onMounted(() => {
  // 博客数据由路由守卫按页面按需加载（见 router/index.js），此处不再全量拉取。
  // 看门狗配置独立于博客数据，仅负责决定是否挂载宠物。
  blogApi.petConfig()
    .then((data) => {
      if (data && data.enabled) petConfig.value = data.config || {}
    })
    .catch(() => {
      // 配置接口异常时保持隐藏，不偷偷启用
    })
    .finally(() => { petReady.value = true })
})

/** 点击特效：由后台站点设置决定，关闭时不挂载组件 */
const effectsEnabled = computed(
  () => clickEffects.fireworksEnabled || clickEffects.textEnabled,
)

const themeOverrides = computed(() => ({
  common: {
    primaryColor: '#30a9de',
    primaryColorHover: '#4cb7e6',
    primaryColorPressed: '#2496c7',
  },
}))
</script>

<style scoped>
.boot-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  gap: 16px;
  color: #6c757d;
  font-size: 14px;
}

.boot-spinner {
  width: 36px;
  height: 36px;
  border: 3px solid rgba(48, 169, 222, 0.2);
  border-top-color: #30a9de;
  border-radius: 50%;
  animation: boot-spin 0.8s linear infinite;
}

@keyframes boot-spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
