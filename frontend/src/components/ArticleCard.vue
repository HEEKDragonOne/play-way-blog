<template>
  <div class="row mx-auto index-card">
    <div v-if="article.indexImg" class="col-12 col-md-4 m-auto index-img">
      <router-link :to="url">
        <img :src="article.indexImg" :alt="article.title" />
      </router-link>
    </div>
    <article
      class="col-12 mx-auto index-info"
      :class="article.indexImg ? 'col-md-8' : 'col-md-12'"
    >
      <h2 class="index-header">
        <i v-if="article.sticky > 0" class="index-pin iconfont icon-top" title="Pin on top"></i>
        <router-link :to="url">{{ article.title }}</router-link>
      </h2>

      <router-link
        class="index-excerpt"
        :class="{ 'index-excerpt__noimg': !article.indexImg }"
        :to="url"
      >
        <div>{{ excerpt }}</div>
      </router-link>

      <div class="index-btm post-metas">
        <div v-if="indexPage.showDate" class="post-meta mr-3">
          <i class="iconfont icon-date"></i>
          <time :datetime="article.date">{{ dateText }}</time>
        </div>
        <div class="post-meta mr-3">
          <i class="iconfont icon-eye"></i>
          {{ viewsText }} 阅读
        </div>
        <div
          v-if="indexPage.showCategory && article.categories && article.categories.length"
          class="post-meta mr-3 d-flex align-items-center"
        >
          <i class="iconfont icon-category"></i>
          <CategoryChains :categories="article.categories" />
        </div>
        <div v-if="indexPage.showTag && article.tags && article.tags.length" class="post-meta">
          <i class="iconfont icon-tags"></i>
          <router-link
            v-for="tag in article.tags"
            :key="tag"
            :to="`/tags/${encodeURIComponent(tag)}/`"
          >#{{ tag }}</router-link>
        </div>
      </div>
    </article>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import CategoryChains from './CategoryChains.vue'
import { formatDate } from '@/utils/date'
import { stripMarkdown } from '@/utils/stats'
import { indexPage } from '@/config/site'
import { articleUrl } from '@/data'

const props = defineProps({
  article: { type: Object, required: true },
})

const url = computed(() => articleUrl(props.article))
const dateText = computed(() => formatDate(props.article.date, 'YYYY-MM-DD'))
const viewsText = computed(() => Number(props.article.views || 0).toLocaleString('zh-CN'))
const excerpt = computed(() => {
  const source = props.article.excerpt || stripMarkdown(props.article.content)
  return source.substring(0, indexPage.autoExcerptLength).trim().replace(/\n/g, ' ')
})
</script>
