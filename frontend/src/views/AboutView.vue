<template>
  <PageLayout
    title="关于"
    :banner="banners.about"
    :height="bannerHeights.about"
    :mask-alpha="bannerMaskAlpha"
  >
    <template #boardTop>
      <div class="about-avatar">
        <img :src="avatarUrl" class="img-fluid" alt="avatar" />
      </div>
    </template>

    <div class="text-center">
      <div class="about-info">
        <div class="about-name">{{ about.name }}</div>
        <div class="about-intro">{{ about.intro }}</div>
        <div class="about-icons">
          <a
            v-for="icon in about.icons"
            :key="icon.class"
            :href="icon.link"
            :title="icon.tip"
            :class="{ 'hint--bottom hint--rounded': icon.tip }"
            :aria-label="icon.tip"
            target="_blank"
            rel="noopener"
          >
            <i :class="icon.class" aria-hidden="true"></i>
          </a>
        </div>
      </div>
    </div>

    <article class="about-content page-content mt-5">
      <div class="markdown-body" v-html="html"></div>
    </article>
  </PageLayout>
</template>

<script setup>
import { computed } from 'vue'
import PageLayout from '@/components/PageLayout.vue'
import { about, banners, bannerHeights, bannerMaskAlpha } from '@/config/site'
import { renderMarkdown } from '@/utils/markdown'
import { usePageMeta } from '@/composables/usePageMeta'
import { useBlogStore } from '@/stores/blog'
import { resolveImageUrl } from '@/api/blog'

const blog = useBlogStore()

usePageMeta('关于', computed(() => about.intro))

// Pinia setup store 会对 ref 自动解包，blog.aboutContent 已是字符串，不能再取 .value
const html = computed(() => renderMarkdown(blog.aboutContent || ''))
const avatarUrl = computed(() => resolveImageUrl(about.avatar))
</script>
