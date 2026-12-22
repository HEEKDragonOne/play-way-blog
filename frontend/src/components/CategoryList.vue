<template>
  <div class="category-list">
    <CategoryNode
      v-for="node in nodes"
      :key="node.path"
      :node="node"
      :article-limit="articleLimit"
      :show-count-link="true"
    />
  </div>
</template>

<script setup>
import CategoryNode from './CategoryNode.vue'
import { categoryTree } from '@/data'

defineProps({
  articleLimit: { type: Number, default: 10 },
  nodes: { type: Array, default: () => categoryTree },
})
</script>
