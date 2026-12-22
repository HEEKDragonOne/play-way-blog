<template>
  <nav v-if="totalPages > 1" aria-label="navigation">
    <span class="pagination" id="pagination">
      <a
        v-if="currentPage > 1"
        class="extend prev"
        rel="prev"
        :href="pageHref(currentPage - 1)"
        @click.prevent="go(currentPage - 1)"
      >
        <i class="iconfont icon-arrowleft"></i>
      </a>

      <template v-for="(item, index) in pages" :key="`${item}-${index}`">
        <span v-if="item === '...'" class="space">...</span>
        <span v-else-if="item === currentPage" class="page-number current">{{ item }}</span>
        <a
          v-else
          class="page-number"
          :href="pageHref(item)"
          @click.prevent="go(item)"
        >{{ item }}</a>
      </template>

      <a
        v-if="currentPage < totalPages"
        class="extend next"
        rel="next"
        :href="pageHref(currentPage + 1)"
        @click.prevent="go(currentPage + 1)"
      >
        <i class="iconfont icon-arrowright"></i>
      </a>
    </span>
  </nav>
</template>

<script setup>
import { computed, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const props = defineProps({
  totalPages: { type: Number, required: true },
  currentPage: { type: Number, default: 1 },
  basePath: { type: String, default: '/' },
  scrollToBoard: { type: Boolean, default: true },
})

const router = useRouter()
const route = useRoute()

const pages = computed(() => {
  const result = []
  for (let page = 1; page <= props.totalPages; page += 1) {
    const visible =
      page === 1 ||
      page === props.totalPages ||
      Math.abs(page - props.currentPage) <= 2
    if (visible) {
      result.push(page)
    } else if (result[result.length - 1] !== '...') {
      result.push('...')
    }
  }
  return result
})

function pageHref(page) {
  const query = page > 1 ? { page: String(page) } : {}
  const search = new URLSearchParams(query).toString()
  return search ? `${props.basePath}?${search}` : props.basePath
}

function scrollBoard() {
  if (!props.scrollToBoard) return
  const board = document.getElementById('board')
  if (!board) return
  const navbar = document.getElementById('navbar')
  const offset = navbar ? navbar.offsetHeight : 0
  const top = board.getBoundingClientRect().top + window.scrollY - offset
  window.scrollTo({ top, behavior: 'smooth' })
}

async function go(page) {
  if (page === props.currentPage) return
  await router.push(pageHref(page))
  if (route.path === props.basePath) {
    nextTick(() => {
      setTimeout(scrollBoard, 50)
    })
  }
}
</script>
