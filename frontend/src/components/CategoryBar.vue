<template>
  <aside class="sidebar category-bar" style="margin-right: -1rem">
    <CategoryNode
      v-for="node in roots"
      :key="node.path"
      :node="node"
      :article-limit="articleLimit"
      :show-count-link="false"
      :active-lt-uuid="article.ltUuid"
      :expanded-names="article.categories"
    />
  </aside>
</template>

<script setup>
import { computed } from 'vue'
import CategoryNode from './CategoryNode.vue'
import { categoryTree } from '@/data'
import { categoryBar } from '@/config/site'

const props = defineProps({
  article: { type: Object, required: true },
})

const roots = computed(() => {
  const topName = props.article.categories?.[0]
  if (!topName) return []
  return categoryTree.filter((node) => node.name === topName)
})

const articleLimit = categoryBar.articleLimit
</script>
