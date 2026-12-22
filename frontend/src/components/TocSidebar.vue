<template>
  <aside class="sidebar" style="margin-left: -1rem">
    <div id="toc" ref="tocEl">
      <p class="toc-header">
        <i class="iconfont icon-list"></i>
        <span>目录</span>
      </p>
      <div id="toc-body" ref="bodyEl" class="toc-body"></div>
    </div>
  </aside>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import tocbot from 'tocbot'

const props = defineProps({
  contentKey: { type: String, default: '' },
  expandAll: { type: Boolean, default: true },
})

const tocEl = ref(null)
const bodyEl = ref(null)
let isReady = false
let clickBound = false

function bindToggle() {
  if (!bodyEl.value) return
  bodyEl.value.querySelectorAll('.toc-list-item').forEach((item) => {
    if (item.querySelector(':scope > .toc-toggle')) return
    const childList = item.querySelector(':scope > ol')
    if (childList) {
      item.insertAdjacentHTML('afterbegin', '<span class="toc-toggle toc-toggle-expanded" aria-hidden="true">›</span>')
    } else {
      item.insertAdjacentHTML('afterbegin', '<span class="toc-toggle toc-toggle-placeholder" aria-hidden="true">›</span>')
    }
  })

  if (clickBound) return
  clickBound = true
  tocEl.value.addEventListener('click', (event) => {
    const toggle = event.target.closest('.toc-toggle')
    if (!toggle || toggle.classList.contains('toc-toggle-placeholder')) return
    event.preventDefault()
    event.stopPropagation()
    const item = toggle.closest('.toc-list-item')
    const childList = item && item.querySelector(':scope > ol')
    if (!childList) return
    const collapsed = childList.classList.toggle('tocbot-is-collapsed')
    toggle.classList.toggle('toc-toggle-collapsed', collapsed)
    toggle.classList.toggle('toc-toggle-expanded', !collapsed)
  })
}

async function initToc() {
  await nextTick()
  if (!bodyEl.value || !document.querySelector('.markdown-body')) return

  if (isReady) {
    tocbot.destroy()
    isReady = false
  }
  bodyEl.value.innerHTML = ''

  const boardCtn = document.getElementById('board-ctn')
  const boardTop = boardCtn ? boardCtn.getBoundingClientRect().top + window.scrollY : 0

  tocbot.init({
    tocSelector: '#toc-body',
    contentSelector: '.markdown-body',
    headingSelector: 'h1,h2,h3,h4,h5,h6',
    linkClass: 'tocbot-link',
    activeLinkClass: 'tocbot-active-link',
    listClass: 'tocbot-list',
    isCollapsedClass: 'tocbot-is-collapsed',
    collapsibleClass: 'tocbot-is-collapsible',
    collapseDepth: props.expandAll ? 6 : 0,
    includeTitleTags: true,
    scrollSmooth: true,
    scrollSmoothDuration: 420,
    headingsOffset: -boardTop,
  })
  isReady = true

  bindToggle()

  if (tocEl.value) {
    const hasItems = tocEl.value.querySelector('.toc-list-item')
    tocEl.value.style.visibility = hasItems ? 'visible' : 'hidden'
  }
}

onMounted(() => {
  setTimeout(initToc, 0)
})

watch(
  () => props.contentKey,
  () => {
    setTimeout(initToc, 0)
  },
)

onBeforeUnmount(() => {
  if (isReady) {
    tocbot.destroy()
    isReady = false
  }
})
</script>
