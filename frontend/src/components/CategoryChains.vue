<template>
  <span class="category-chains">
    <span class="category-chain">
      <template v-for="(category, index) in categories" :key="category">
        <router-link
          :to="`/categories/${encodeURIComponent(category)}/`"
          class="category-chain-item"
        >{{ category }}</router-link>
        <span v-if="index < categories.length - 1">&gt;</span>
      </template>
    </span>
  </span>
</template>

<script setup>
defineProps({
  categories: { type: Array, default: () => [] },
})
</script>
