<template>
  <div class="list-group">
    <p class="h4">共计 {{ articles.length }} 篇文章</p>
    <hr />
    <template v-for="group in groups" :key="group.year">
      <p class="h5">{{ group.year }}</p>
      <router-link
        v-for="article in group.articles"
        :key="article.ltUuid"
        :to="articleUrl(article)"
        class="list-group-item list-group-item-action"
      >
        <time>{{ formatMonthDay(article.date) }}</time>
        <div class="list-group-item-title">{{ article.title }}</div>
      </router-link>
    </template>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { articleUrl } from '@/data'
import { formatMonthDay, formatYear } from '@/utils/date'

const props = defineProps({
  articles: { type: Array, required: true },
})

const groups = computed(() => {
  const result = []
  for (const article of props.articles) {
    const year = formatYear(article.date)
    let group = result.find((item) => item.year === year)
    if (!group) {
      group = { year, articles: [] }
      result.push(group)
    }
    group.articles.push(article)
  }
  return result
})
</script>
