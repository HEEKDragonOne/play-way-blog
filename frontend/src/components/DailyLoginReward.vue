<script setup>
import { useMessage } from 'naive-ui'
import { watch } from 'vue'
import { blogApi } from '@/api/blog'
import { useAuthStore } from '@/stores/auth'

const message = useMessage()
const auth = useAuthStore()
const claimedUsers = new Set()

// 有登录用户（缓存 token 恢复或刚登录）时触发一次当日奖励领取，异常不影响访问
watch(
  () => auth.user?.userId,
  async (userId) => {
    if (!userId || claimedUsers.has(userId)) return
    claimedUsers.add(userId)
    try {
      const prize = await blogApi.claimDailyLogin()
      if (prize?.message) {
        if (prize.won) message.success(prize.message, { duration: 6000 })
        else message.info(prize.message, { duration: 4000 })
      }
      if (prize?.upgradeMessage) {
        message.success(prize.upgradeMessage, { duration: 6000 })
      }
    } catch {
      // 发奖接口异常时静默降级
    }
  },
  { immediate: true },
)
</script>

<template>
  <span style="display: none" />
</template>
