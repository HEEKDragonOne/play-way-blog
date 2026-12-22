<template>
  <PageLayout
    title="分类"
    :banner="banners.category"
    :height="bannerHeights.category"
    :mask-alpha="bannerMaskAlpha"
  >
    <CategoryList :article-limit="10" />
  </PageLayout>
</template>

<script setup>
import PageLayout from '@/components/PageLayout.vue'
import CategoryList from '@/components/CategoryList.vue'
import { banners, bannerHeights, bannerMaskAlpha } from '@/config/site'
import { usePageMeta } from '@/composables/usePageMeta'

usePageMeta('分类', '文章分类')
</script>
