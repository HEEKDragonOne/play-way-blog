<script setup>
import { computed, ref, watch } from 'vue'
import { NAvatar } from 'naive-ui'
import { resolveImageUrl } from '@/api/blog'

const props = defineProps({
  src: { type: String, default: '' },
  name: { type: String, default: '' },
  size: { type: Number, default: 36 },
})

const failed = ref(false)
const url = computed(() => resolveImageUrl(props.src))
const initial = computed(() => (props.name || 'U').slice(0, 1).toUpperCase())

watch(url, () => {
  failed.value = false
})
</script>

<template>
  <span class="user-avatar" :style="{ width: `${size}px`, height: `${size}px` }">
    <n-avatar round :size="size">{{ initial }}</n-avatar>
    <img
      v-if="url && !failed"
      :src="url"
      alt=""
      :style="{ width: `${size}px`, height: `${size}px` }"
      @error="failed = true"
    />
  </span>
</template>

<style scoped>
.user-avatar {
  position: relative;
  display: inline-flex;
  flex: none;
  border-radius: 50%;
  overflow: hidden;
}
.user-avatar img {
  position: absolute;
  inset: 0;
  object-fit: cover;
  border-radius: 50%;
  display: block;
}
</style>
