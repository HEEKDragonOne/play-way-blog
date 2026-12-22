<template>
  <PageLayout
    v-if="tag"
    :title="`标签 - ${tag.name}`"
    :banner="banners.tag"
    :height="bannerHeights.tag"
    :mask-alpha="bannerMaskAlpha"
  >
    <ArchiveList :articles="tag.articles" />
  </PageLayout>
</template>

<script setup>
import { computed, watchEffect } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageLayout from '@/components/PageLayout.vue'
import ArchiveList from '@/components/ArchiveList.vue'
import { findTag } from '@/data'
import { banners, bannerHeights, bannerMaskAlpha } from '@/config/site'
import { usePageMeta } from '@/composables/usePageMeta'

const route = useRoute()
const router = useRouter()

const tag = computed(() => findTag(String(route.params.name || '')))

watchEffect(() => {
  if (!tag.value && route.name === 'tag') {
    router.replace('/404')
  }
})

usePageMeta(
  computed(() => (tag.value ? `标签 - ${tag.value.name}` : '标签')),
  '标签文章',
)
</script>
