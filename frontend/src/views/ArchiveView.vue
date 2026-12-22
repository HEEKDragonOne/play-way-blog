<template>
  <PageLayout
    title="归档"
    :banner="banners.archive"
    :height="bannerHeights.archive"
    :mask-alpha="bannerMaskAlpha"
  >
    <div class="list-group">
      <p class="h4">共计 {{ articlesByDate.length }} 篇文章</p>
      <hr />
      <template v-for="group in archiveGroups" :key="group.year">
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
  </PageLayout>
</template>

<script setup>
import PageLayout from '@/components/PageLayout.vue'
import { archiveGroups, articleUrl, articlesByDate } from '@/data'
import { banners, bannerHeights, bannerMaskAlpha } from '@/config/site'
import { formatMonthDay } from '@/utils/date'
import { usePageMeta } from '@/composables/usePageMeta'

usePageMeta('归档', '文章归档')
</script>
