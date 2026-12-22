<template>
  <PageLayout
    title="友情链接"
    :banner="banners.links"
    :height="bannerHeights.links"
    :mask-alpha="bannerMaskAlpha"
  >
    <div class="row links">
      <div
        v-for="item in links.items"
        :key="item.link"
        class="card col-lg-4 col-md-6 col-sm-12"
      >
        <a
          :href="item.link"
          class="card-body hover-with-bg"
          target="_blank"
          rel="noopener"
        >
          <div class="card-content">
            <div v-if="item.avatar" class="link-avatar my-auto">
              <img :src="item.avatar" :alt="item.title" @error="onAvatarError" />
            </div>
            <div class="link-text">
              <div class="link-title">{{ item.title }}</div>
              <div class="link-intro">{{ item.intro }}</div>
            </div>
          </div>
        </a>
      </div>
    </div>
  </PageLayout>
</template>

<script setup>
import PageLayout from '@/components/PageLayout.vue'
import { links, banners, bannerHeights, bannerMaskAlpha } from '@/config/site'
import { usePageMeta } from '@/composables/usePageMeta'

usePageMeta('友链', links.subtitle)

function onAvatarError(event) {
  event.target.src = '/img/avatar.png'
}
</script>
