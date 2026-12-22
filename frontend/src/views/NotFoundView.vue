<template>
  <div>
    <SiteHeader
      title="页面不存在"
      :banner="banners['404']"
      :height="bannerHeights['404']"
      :mask-alpha="bannerMaskAlpha"
      :show-scroll-down="false"
    />
    <main>
      <div class="container nopadding-x-md">
        <div id="board" class="text-center" style="padding: 3rem 0">
          <p class="mb-2">页面将在 5 秒后返回首页</p>
          <router-link to="/">立即返回首页</router-link>
        </div>
      </div>
    </main>
    <SiteFooter />
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import SiteHeader from '@/components/SiteHeader.vue'
import SiteFooter from '@/components/SiteFooter.vue'
import { banners, bannerHeights, bannerMaskAlpha } from '@/config/site'
import { usePageMeta } from '@/composables/usePageMeta'

usePageMeta('页面不存在', '页面不存在')

const router = useRouter()
let timer = null

onMounted(() => {
  timer = window.setTimeout(() => {
    router.replace('/')
  }, 5000)
})

onBeforeUnmount(() => {
  if (timer) window.clearTimeout(timer)
})
</script>
