<template>
  <div v-if="article">
    <SiteHeader
      :title="article.title"
      :banner="article.bannerImg || banners.article"
      :height="bannerHeights.article"
      :mask-alpha="bannerMaskAlpha"
    >
      <template #meta>
        <div class="mt-3">
          <span class="post-meta">
            <i class="iconfont icon-date-fill" aria-hidden="true"></i>
            <time :datetime="article.date" pubdate>{{ dateText }}</time>
          </span>
        </div>
        <div class="mt-1">
          <span class="post-meta mr-2">
            <i class="iconfont icon-eye"></i>
            {{ viewsText }} 阅读
          </span>
          <span class="post-meta mr-2">
            <i class="iconfont icon-chart"></i>
            {{ wordText }}
          </span>
          <span class="post-meta mr-2">
            <i class="iconfont icon-clock-fill"></i>
            {{ readText }}
          </span>
        </div>
      </template>
    </SiteHeader>

    <main>
      <div class="container-fluid nopadding-x">
        <div class="row nomargin-x">
          <div class="side-col d-none d-lg-block col-lg-2" :style="{ paddingTop: `${sidePadding}px` }">
            <TocSidebar
              v-if="toc.placement === 'left'"
              :content-key="html"
              :expand-all="toc.expandAll"
            />
            <CategoryBar
              v-else-if="showCategoryBar"
              :article="article"
            />
          </div>

          <div class="col-lg-8 nopadding-x-md">
            <div id="board-ctn" class="container nopadding-x-md">
              <div id="board">
                <article class="post-content mx-auto">
                  <h1 id="seo-header">{{ article.title }}</h1>

                  <div
                    class="markdown-body"
                    v-html="html"
                    @click="onContentClick"
                  ></div>

                  <hr />
                  <div>
                    <div class="post-metas my-3">
                      <div
                        v-if="article.categories && article.categories.length"
                        class="post-meta mr-3 d-flex align-items-center"
                      >
                        <i class="iconfont icon-category"></i>
                        <CategoryChains :categories="article.categories" />
                      </div>
                      <div v-if="article.tags && article.tags.length" class="post-meta">
                        <i class="iconfont icon-tags"></i>
                        <router-link
                          v-for="tag in article.tags"
                          :key="tag"
                          :to="`/tags/${encodeURIComponent(tag)}/`"
                          class="print-no-link"
                        >#{{ tag }}</router-link>
                      </div>
                    </div>

                    <div v-if="copyright.enable" class="license-box my-3">
                      <div class="license-title">
                        <div>{{ article.title }}</div>
                        <div>{{ pageUrl }}</div>
                      </div>
                      <div class="license-meta">
                        <div v-if="copyright.author.enable" class="license-meta-item">
                          <div>作者</div>
                          <div>{{ site.author }}</div>
                        </div>
                        <div
                          v-if="copyright.articleDate.enable"
                          class="license-meta-item license-meta-date"
                        >
                          <div>发布于</div>
                          <div>{{ formatDate(article.date, 'LL') }}</div>
                        </div>
                        <div v-if="createLicense" class="license-meta-item">
                          <div>许可协议</div>
                          <div>
                            <a
                              class="print-no-link"
                              target="_blank"
                              rel="noopener"
                              href="https://creativecommons.org/licenses/by/4.0/"
                            >
                              <i class="iconfont icon-cc-by" title="BY - 署名"></i>
                            </a>
                          </div>
                        </div>
                      </div>
                      <div class="license-icon iconfont"></div>
                    </div>

                    <div class="post-prevnext my-3">
                      <article class="post-prev col-6">
                        <router-link v-if="prevArticle" :to="articleUrl(prevArticle)" :title="prevArticle.title">
                          <i class="iconfont icon-arrowleft"></i>
                          <span class="hidden-mobile">{{ prevArticle.title }}</span>
                          <span class="visible-mobile">上一篇</span>
                        </router-link>
                      </article>
                      <article class="post-next col-6">
                        <router-link v-if="nextArticle" :to="articleUrl(nextArticle)" :title="nextArticle.title">
                          <span class="hidden-mobile">{{ nextArticle.title }}</span>
                          <span class="visible-mobile">下一篇</span>
                          <i class="iconfont icon-arrowright"></i>
                        </router-link>
                      </article>
                    </div>

                    <CommentSection :lt-uuid="article.ltUuid" />
                  </div>
                </article>
              </div>
            </div>
          </div>

          <div class="side-col d-none d-lg-block col-lg-2" :style="{ paddingTop: `${sidePadding}px` }">
            <TocSidebar
              v-if="toc.placement !== 'left'"
              :content-key="html"
              :expand-all="toc.expandAll"
            />
            <CategoryBar
              v-else-if="showCategoryBar"
              :article="article"
            />
          </div>
        </div>
      </div>
    </main>

    <SiteFooter />

    <n-modal
      v-model:show="preview.show"
      class="image-preview-modal"
      :mask-closable="true"
      :auto-focus="false"
    >
      <img v-if="preview.src" :src="preview.src" :alt="preview.alt" />
    </n-modal>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, reactive, watchEffect } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useWindowScroll } from '@vueuse/core'
import { NModal, useMessage } from 'naive-ui'
import SiteHeader from '@/components/SiteHeader.vue'
import SiteFooter from '@/components/SiteFooter.vue'
import TocSidebar from '@/components/TocSidebar.vue'
import CategoryBar from '@/components/CategoryBar.vue'
import CategoryChains from '@/components/CategoryChains.vue'
import CommentSection from '@/components/CommentSection.vue'
import { articleMap, articlesByDate, articleUrl } from '@/data'
import { useBlogStore } from '@/stores/blog'
import { renderMarkdown } from '@/utils/markdown'
import { formatDate } from '@/utils/date'
import { countWords, formatWordCount, min2read } from '@/utils/stats'
import {
  site,
  banners,
  bannerHeights,
  bannerMaskAlpha,
  copyright,
  toc,
  categoryBar,
  parallax,
  articleBanner,
} from '@/config/site'
import { usePageMeta } from '@/composables/usePageMeta'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const blogStore = useBlogStore()

// 列表接口不含正文；详情页按 ltUuid 单独查询后缓存完整文章（含正文、实时阅读量）。
// 优先取详情缓存，加载期间回退到列表项，避免页面闪空白。
const article = computed(() => {
  const uuid = String(route.params.ltUuid || '')
  return blogStore.articleDetails.get(uuid) || articleMap.get(uuid)
})

watchEffect(() => {
  const uuid = String(route.params.ltUuid || '')
  if (!uuid || route.name !== 'article') return
  // 进入详情时按需拉取完整正文并记一次阅读；已加载过则直接复用缓存。
  if (!blogStore.articleDetails.has(uuid)) {
    blogStore.loadArticleDetail(uuid)
  }
})

watchEffect(() => {
  if (!article.value && route.name === 'article') {
    router.replace('/404')
  }
})

// 全屏背景模式下使用文章自己的 Banner
watchEffect(() => {
  articleBanner.value = article.value?.bannerImg || ''
})

onBeforeUnmount(() => {
  articleBanner.value = ''
})

const html = computed(() => (article.value ? renderMarkdown(article.value.content) : ''))
const dateText = computed(() => (article.value ? formatDate(article.value.date, 'LL a') : ''))
const wordText = computed(() => (article.value ? `${formatWordCount(countWords(article.value.content))} 字` : ''))
const readText = computed(() => (article.value ? `${min2read(article.value.content)} 分钟` : ''))
const viewsText = computed(() =>
  article.value ? Number(article.value.views || 0).toLocaleString('zh-CN') : '0',
)

const { y } = useWindowScroll()
const sidePadding = computed(() => {
  if (!parallax) return 0
  return Math.min(y.value / 5, 64)
})

const showCategoryBar = computed(() => {
  return Boolean(article.value && categoryBar.enable && article.value.categoryBar)
})

const pageUrl = computed(() => (typeof window === 'undefined' ? '' : window.location.href))

const createLicense = computed(() => copyright.enable && copyright.license === 'BY')

const prevArticle = computed(() => {
  if (!article.value) return null
  const index = articlesByDate.findIndex((item) => item.ltUuid === article.value.ltUuid)
  return index >= 0 ? articlesByDate[index + 1] || null : null
})

const nextArticle = computed(() => {
  if (!article.value) return null
  const index = articlesByDate.findIndex((item) => item.ltUuid === article.value.ltUuid)
  return index > 0 ? articlesByDate[index - 1] : null
})

usePageMeta(
  computed(() => (article.value ? article.value.title : '')),
  computed(() => (article.value ? article.value.excerpt : site.description)),
)

const preview = reactive({ show: false, src: '', alt: '' })

async function copyText(text, button) {
  try {
    await navigator.clipboard.writeText(text)
    message.success('复制成功')
  } catch {
    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.style.position = 'fixed'
    textarea.style.opacity = '0'
    document.body.appendChild(textarea)
    textarea.select()
    document.execCommand('copy')
    document.body.removeChild(textarea)
    message.success('复制成功')
  }
  if (button) {
    const original = button.textContent
    button.textContent = '已复制'
    window.setTimeout(() => {
      button.textContent = original
    }, 1500)
  }
}

function onContentClick(event) {
  const copyButton = event.target.closest('.copy-btn')
  if (copyButton) {
    const code = copyButton.closest('figure.highlight')?.querySelector('code')
    if (code) {
      copyText(code.innerText, copyButton)
    }
    return
  }

  const toggle = event.target.closest('.code-toggle')
  if (toggle) {
    const figure = toggle.closest('figure.highlight')
    const collapsed = figure?.classList.toggle('is-collapsed')
    toggle.setAttribute('aria-label', collapsed ? '展开代码' : '折叠代码')
    return
  }

  const anchor = event.target.closest('a.fancybox')
  if (anchor) {
    event.preventDefault()
    preview.src = anchor.getAttribute('href') || ''
    preview.alt = anchor.getAttribute('data-caption') || ''
    preview.show = true
  }
}
</script>
