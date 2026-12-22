<template>
  <PageLayout
    v-if="category"
    :title="`分类 - ${category.name}`"
    :banner="banners.category"
    :height="bannerHeights.category"
    :mask-alpha="bannerMaskAlpha"
  >
    <ArchiveList :articles="category.articles" />
  </PageLayout>
</template>

<script setup>
import { computed, watchEffect } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageLayout from '@/components/PageLayout.vue'
import ArchiveList from '@/components/ArchiveList.vue'
import { findCategory } from '@/data'
import { banners, bannerHeights, bannerMaskAlpha } from '@/config/site'
import { usePageMeta } from '@/composables/usePageMeta'

const route = useRoute()
const router = useRouter()

const category = computed(() => findCategory(String(route.params.name || '')))

watchEffect(() => {
  if (!category.value && route.name === 'category') {
    router.replace('/404')
  }
})

usePageMeta(
  computed(() => (category.value ? `分类 - ${category.value.name}` : '分类')),
  '分类文章',
)
</script>
