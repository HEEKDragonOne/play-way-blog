<template>
  <Teleport to="body">
    <div
      v-if="ui.searchOpened"
      id="modalSearch"
      class="modal fade show d-block"
      tabindex="-1"
      role="dialog"
      aria-labelledby="ModalLabel"
      aria-modal="true"
      @click.self="close"
    >
      <div class="modal-dialog modal-dialog-scrollable modal-lg" role="document">
        <div class="modal-content">
          <div class="modal-header text-center">
            <h4 class="modal-title w-100 font-weight-bold">搜索</h4>
            <button type="button" class="close" aria-label="Close" @click="close">
              <span aria-hidden="true">&times;</span>
            </button>
          </div>
          <div class="modal-body mx-3">
            <div class="md-form mb-5">
              <input
                id="local-search-input"
                ref="inputEl"
                v-model="keyword"
                type="text"
                :class="['form-control', 'validate', inputState]"
                autocomplete="off"
                placeholder="输入关键词，回车打开第一条结果"
                @keydown.esc.prevent="close"
                @keydown.enter.prevent="openFirst"
              />
              <label for="local-search-input">关键词</label>
            </div>
            <div id="local-search-result" class="list-group">
              <div v-if="loading" class="search-tip">搜索中…</div>
              <div v-else-if="searchError" class="search-tip search-error">{{ searchError }}</div>
              <template v-else>
                <template v-for="item in results" :key="item.url">
                  <a
                    :href="item.url"
                    class="list-group-item list-group-item-action font-weight-bolder search-list-title"
                    @click.prevent="open(item)"
                  >
                    {{ item.title }}
                  </a>
                  <p v-if="item.snippet" class="search-list-content">
                    <span v-html="item.snippet"></span>
                  </p>
                </template>
                <div v-if="keyword.trim() && results.length === 0" class="search-tip">没有找到匹配的文章</div>
              </template>
            </div>
          </div>
        </div>
      </div>
    </div>
    <div v-if="ui.searchOpened" class="modal-backdrop fade show"></div>
  </Teleport>
</template>

<script setup>
import { computed, nextTick, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useUiStore } from '@/stores/ui'
import { blogApi } from '@/api/blog'
import { stripMarkdown } from '@/utils/stats'

const router = useRouter()
const ui = useUiStore()

const keyword = ref('')
const inputEl = ref(null)
const rawResults = ref([])
const loading = ref(false)
const searchError = ref('')

const DEBOUNCE_MS = 300
const RESULT_LIMIT = 10
let debounceTimer = null
let requestSeq = 0

function escapeHtml(text) {
  return String(text)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

function escapeRegExp(text) {
  return text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}

const keywords = computed(() =>
  keyword.value
    .trim()
    .toLowerCase()
    .split(/[\s-]+/)
    .filter(Boolean),
)

/** ArticleVO -> 前端展示项；正文片段由前端生成，匹配与过滤全部由后端完成 */
const results = computed(() => {
  const words = keywords.value
  if (words.length === 0 || rawResults.value.length === 0) return []

  return rawResults.value.map((vo) => {
    const title = vo.title || 'Untitled'
    const content = stripMarkdown(vo.content || '')
    const contentLower = content.toLowerCase()

    let firstOccur = -1
    for (const word of words) {
      const index = contentLower.indexOf(word)
      if (index >= 0 && (firstOccur < 0 || index < firstOccur)) {
        firstOccur = index
      }
    }

    let snippetSource = ''
    if (firstOccur >= 0) {
      let start = Math.max(0, firstOccur - 20)
      let end = Math.min(content.length, firstOccur + 80)
      if (start === 0) end = Math.min(content.length, 100)
      snippetSource = `${content.substring(start, end)}...`
    } else {
      // 只在标题命中时，用摘要做片段
      snippetSource = `${(vo.excerpt || '').substring(0, 100)}`
    }

    let snippet = escapeHtml(snippetSource)
    for (const word of words) {
      snippet = snippet.replace(new RegExp(escapeRegExp(word), 'gi'), (match) => `<span class="search-word">${match}</span>`)
    }

    const publishTime = String(vo.publishTime || vo.createTime || '').replace('T', ' ')
    const [year, month, day] = publishTime.split(' ')[0].split('-')
    const url = year && month && day
      ? `/${year}/${month}/${day}/${vo.ltUuid}/`
      : `/articles/${vo.ltUuid}/`

    return { title, url, snippet }
  })
})

const inputState = computed(() => {
  if (!keyword.value.trim() || loading.value) return ''
  return results.value.length > 0 ? 'valid' : 'invalid'
})

/** 防抖调用后端搜索，用序号丢弃过期响应，避免快速输入时旧结果覆盖新结果 */
watch(keyword, (value) => {
  if (debounceTimer) clearTimeout(debounceTimer)
  const seq = ++requestSeq

  if (!value.trim()) {
    rawResults.value = []
    loading.value = false
    searchError.value = ''
    return
  }

  loading.value = true
  searchError.value = ''
  debounceTimer = setTimeout(async () => {
    try {
      const data = await blogApi.search(value.trim(), RESULT_LIMIT)
      if (seq !== requestSeq) return
      rawResults.value = Array.isArray(data) ? data : []
    } catch (error) {
      if (seq !== requestSeq) return
      rawResults.value = []
      searchError.value = error?.message || '搜索失败，请稍后重试'
    } finally {
      if (seq === requestSeq) loading.value = false
    }
  }, DEBOUNCE_MS)
})

function open(item) {
  close()
  router.push(item.url)
}

function openFirst() {
  if (results.value.length > 0) {
    open(results.value[0])
  }
}

function close() {
  ui.closeSearch()
}

function reset() {
  if (debounceTimer) clearTimeout(debounceTimer)
  requestSeq += 1
  keyword.value = ''
  rawResults.value = []
  loading.value = false
  searchError.value = ''
}

watch(
  () => ui.searchOpened,
  async (opened) => {
    document.body.classList.toggle('modal-open', opened)
    if (opened) {
      await nextTick()
      if (inputEl.value) {
        inputEl.value.focus()
      }
    } else {
      reset()
    }
  },
)

onUnmounted(() => {
  if (debounceTimer) clearTimeout(debounceTimer)
})
</script>

<style scoped>
.search-tip {
  padding: 16px;
  text-align: center;
  color: var(--text-muted, #888);
  font-size: 14px;
}

.search-error {
  color: var(--danger-color, #e74c3c);
}
</style>
