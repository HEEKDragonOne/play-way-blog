<template>
  <div class="header-inner" :style="{ height: `${height}vh` }">
    <SiteNavbar />
    <div
      id="banner"
      class="banner"
      :parallax="parallaxEnabled ? 'true' : undefined"
      :style="{
        backgroundImage: `url('${banner}')`,
        backgroundRepeat: 'no-repeat',
        backgroundSize: 'cover',
        backgroundPosition: parallaxEnabled
          ? `center calc(50% + ${parallaxOffset}px)`
          : 'center center',
      }"
    >
      <div class="full-bg-img">
        <div class="mask flex-center" :style="{ backgroundColor: `rgba(0, 0, 0, ${maskAlpha})` }">
          <div class="banner-text text-center fade-in-up">
            <div class="h2">
              <TypedText
                v-if="typing.enable"
                :text="title"
                :enabled="typing.enable"
                :type-speed="typing.typeSpeed"
                :cursor-char="typing.cursorChar"
                :loop="typing.loop"
              />
              <span v-else id="subtitle">{{ title }}</span>
            </div>

            <slot name="meta"></slot>
          </div>

          <div v-if="showScrollDown" class="scroll-down-bar" @click="scrollDown">
            <i class="iconfont icon-arrowdown"></i>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useWindowScroll } from '@vueuse/core'
import SiteNavbar from './SiteNavbar.vue'
import TypedText from './TypedText.vue'
import { parallax, scrollDownArrow, typing } from '@/config/site'

const props = defineProps({
  title: { type: String, default: '' },
  banner: { type: String, default: '/img/default.png' },
  height: { type: Number, default: 70 },
  maskAlpha: { type: Number, default: 0.3 },
  parallaxEnabled: { type: Boolean, default: parallax },
  showScrollDown: { type: Boolean, default: true },
})

const { y } = useWindowScroll()
const boardMarginTop = ref(-32)

const maxParallax = computed(() => 96 + boardMarginTop.value)

const parallaxOffset = computed(() => {
  if (!props.parallaxEnabled) return 0
  return Math.min(y.value / 5, maxParallax.value)
})

onMounted(() => {
  const board = document.getElementById('board')
  if (board) {
    boardMarginTop.value = Number.parseFloat(getComputedStyle(board).marginTop) || 0
  }
})

const showScrollDown = computed(() => {
  return (
    scrollDownArrow.enable &&
    props.showScrollDown &&
    props.height >= scrollDownArrow.bannerHeightLimit
  )
})

function scrollDown() {
  const board = document.getElementById('board')
  if (!board) return
  const navbar = document.getElementById('navbar')
  const offset = navbar ? navbar.offsetHeight : 0
  const top = board.getBoundingClientRect().top + window.scrollY - offset
  window.scrollTo({ top, behavior: 'smooth' })
}
</script>
