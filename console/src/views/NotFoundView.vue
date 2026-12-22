<script setup>
import { useRouter } from 'vue-router'
import { NButton, NIcon } from 'naive-ui'
import { ArrowBackOutline, HomeOutline } from '@vicons/ionicons5'

const router = useRouter()
</script>

<template>
  <div class="not-found">
    <div class="code">404</div>
    <h1>页面不存在</h1>
    <p>你访问的控制台页面可能已被移除，或者地址输入有误。</p>
    <div class="actions">
      <n-button @click="router.back()">
        <template #icon>
          <n-icon :component="ArrowBackOutline" />
        </template>
        返回上一页
      </n-button>
      <n-button type="primary" @click="router.push('/dashboard')">
        <template #icon>
          <n-icon :component="HomeOutline" />
        </template>
        回到仪表盘
      </n-button>
    </div>
  </div>
</template>

<style scoped>
.not-found {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 24px;
}

.code {
  font-size: 96px;
  font-weight: 700;
  line-height: 1;
  background: var(--brand-gradient);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

h1 {
  margin: 18px 0 8px;
  font-size: 22px;
}

p {
  margin: 0 0 24px;
  font-size: 13px;
  color: var(--text-3);
}

.actions {
  display: flex;
  gap: 10px;
}
</style>
