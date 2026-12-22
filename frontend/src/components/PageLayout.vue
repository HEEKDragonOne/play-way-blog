<template>
  <div>
    <SiteHeader
      :title="title"
      :banner="banner"
      :height="height"
      :mask-alpha="maskAlpha"
      :show-scroll-down="showScrollDown"
    />
    <main>
      <div
        class="container nopadding-x-md"
        :class="{ 'layout-with-sidebar': hasSidebar }"
      >
        <div id="board" :style="boardStyle">
          <slot name="boardTop"></slot>
          <div class="container">
            <div class="row">
              <div class="col-12 col-md-10 m-auto">
                <slot></slot>
              </div>
            </div>
          </div>
        </div>

        <!-- 侧栏脱离白板，独立悬浮到右侧页面空白处；文章列表宽度完全不变 -->
        <div
          v-if="hasSidebar"
          class="home-sidebar-col"
          :class="{ 'sidebar-no-shift': noSidebarShift }"
        >
          <slot name="sidebar"></slot>
        </div>
      </div>
    </main>
    <SiteFooter />
  </div>
</template>

<script setup>
import { computed, useSlots } from 'vue'
import SiteHeader from './SiteHeader.vue'
import SiteFooter from './SiteFooter.vue'
import { parallax } from '@/config/site'

const props = defineProps({
  sidebarEnabled: { type: Boolean, default: true },
  title: { type: String, default: '' },
  banner: { type: String, default: '/img/default.png' },
  height: { type: Number, default: 60 },
  maskAlpha: { type: Number, default: 0.3 },
  showScrollDown: { type: Boolean, default: true },
})

const slots = useSlots()
/** 传入 sidebar 插槽且至少一个模块开启时启用独立右侧栏 */
const hasSidebar = computed(() => props.sidebarEnabled && !!slots.sidebar)

const boardStyle = computed(() => {
  return props.height >= 100 && parallax ? { marginTop: 0 } : undefined
})

/** 全屏/视差导致文章板不再上移时，侧栏也取消顶部偏移 */
const noSidebarShift = computed(() => props.height >= 100 && parallax)
</script>

<style scoped>
/* 文章板宽度保持原样（col-md-10），侧栏悬浮到白板右侧的页面空白处 */
.layout-with-sidebar {
  position: relative;
}

.layout-with-sidebar .home-sidebar-col {
  position: absolute;
  top: -2rem;
  left: calc(100% + 24px);
  width: 320px;
}

.layout-with-sidebar .home-sidebar-col.sidebar-no-shift {
  top: 0;
}

/* 视口不足以在白板右侧容纳独立侧栏时，改为堆叠到白板下方，避免挤压文章 */
@media (max-width: 1560px) {
  .layout-with-sidebar .home-sidebar-col {
    position: static;
    width: 100%;
    margin-top: 1.5rem;
  }

  .layout-with-sidebar :deep(.home-sidebar) {
    padding-top: 0;
  }
}
</style>
