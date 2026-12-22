<script setup>
import { watch } from 'vue'
import { zhCN, dateZhCN } from 'naive-ui'
import { useAppStore } from '@/stores/app'

const app = useAppStore()

// 把主题同步到 html 根节点，驱动 main.css 中的浅/深设计令牌
watch(
  () => app.dark,
  (dark) => {
    document.documentElement.classList.toggle('dark', dark)
  },
  { immediate: true },
)

const themeOverrides = {
  common: {
    primaryColor: '#30a9de',
    primaryColorHover: '#49b8e8',
    primaryColorPressed: '#2497c7',
    primaryColorSuppl: '#49b8e8',
    borderRadius: '6px',
    borderRadiusSmall: '4px',
    fontFamily:
      "-apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', sans-serif",
  },
  Card: {
    borderRadius: '10px',
  },
  Button: {
    borderRadiusMedium: '6px',
    borderRadiusSmall: '4px',
  },
  Input: {
    borderRadius: '6px',
  },
}
</script>

<template>
  <n-config-provider
    :theme="app.naiveTheme"
    :theme-overrides="themeOverrides"
    :locale="zhCN"
    :date-locale="dateZhCN"
  >
    <n-global-style />
    <n-message-provider>
      <n-dialog-provider>
        <n-notification-provider>
          <router-view />
        </n-notification-provider>
      </n-dialog-provider>
    </n-message-provider>
  </n-config-provider>
</template>
