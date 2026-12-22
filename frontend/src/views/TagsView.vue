<template>
  <PageLayout
    title="标签"
    :banner="banners.tag"
    :height="bannerHeights.tag"
    :mask-alpha="bannerMaskAlpha"
  >
    <div class="text-center tagcloud">
      <router-link
        v-for="tag in tags"
        :key="tag.name"
        :to="tag.path"
        :style="{ fontSize: `${tag.fontSize}px`, color: tag.color }"
      >{{ tag.name }}</router-link>
    </div>
  </PageLayout>
</template>

<script setup>
import { computed } from 'vue'
import PageLayout from '@/components/PageLayout.vue'
import { tags as rawTags } from '@/data'
import { banners, bannerHeights, bannerMaskAlpha } from '@/config/site'
import { usePageMeta } from '@/composables/usePageMeta'

usePageMeta('标签', '文章标签')

const MIN_FONT = 15
const MAX_FONT = 30
const START_COLOR = '#BBBBEE'
const END_COLOR = '#337ab7'

function hexToRgb(hex) {
  const value = hex.replace('#', '')
  return [
    Number.parseInt(value.substring(0, 2), 16),
    Number.parseInt(value.substring(2, 4), 16),
    Number.parseInt(value.substring(4, 6), 16),
  ]
}

const startRgb = hexToRgb(START_COLOR)
const endRgb = hexToRgb(END_COLOR)

const tags = computed(() => {
  const counts = rawTags.map((tag) => tag.articles.length)
  const minCount = Math.min(...counts)
  const maxCount = Math.max(...counts)
  const range = maxCount - minCount || 1

  return rawTags.map((tag) => {
    const ratio = (tag.articles.length - minCount) / range
    const fontSize = MIN_FONT + (MAX_FONT - MIN_FONT) * ratio
    const rgb = startRgb.map((channel, index) =>
      Math.round(channel + (endRgb[index] - channel) * ratio),
    )
    return {
      ...tag,
      fontSize: Math.round(fontSize),
      color: `rgb(${rgb.join(',')})`,
    }
  })
})
</script>
