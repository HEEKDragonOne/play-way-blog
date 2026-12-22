<template>
  <a
    v-show="visible"
    id="scroll-top-button"
    aria-label="TOP"
    href="#"
    role="button"
    :style="{ bottom: visible ? '20px' : '-60px', right: `${right}px` }"
    @click.prevent="toTop"
  >
    <i class="iconfont icon-arrowup" aria-hidden="true"></i>
  </a>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useWindowScroll } from '@vueuse/core'
import { scrollTopArrow } from '@/config/site'

const route = useRoute()
const { y } = useWindowScroll()
const boardTop = ref(0)
const right = ref(20)
const boardRightGap = ref(0)

// 只按滚动距离判断是否显示：滚过 Banner（至少 300px）即出现。
// 原来还要求 board 右侧留白 >= 50px，该值依赖布局测量时机，
// 首页首次测量未达标时按钮会永远不出现。
const visible = computed(
  () => scrollTopArrow && y.value >= Math.max(300, boardTop.value - 80),
)

function measure() {
  const board = document.getElementById('board')
  if (!board) return
  const rect = board.getBoundingClientRect()
  boardTop.value = rect.top + window.scrollY
  boardRightGap.value = document.body.offsetWidth - rect.right
  right.value = Math.max(20, boardRightGap.value - 64)
}

function toTop() {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

watch(
  () => route.fullPath,
  async () => {
    await nextTick()
    setTimeout(measure, 100)
  },
)

onMounted(() => {
  // 布局异步渲染（轮播图 / 文章卡片）完成后再测一次，避免读到初始空布局
  nextTick(() => {
    measure()
    setTimeout(measure, 120)
  })
  window.addEventListener('resize', measure)
  window.addEventListener('load', measure)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', measure)
  window.removeEventListener('load', measure)
})
</script>
