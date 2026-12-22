import { ref } from 'vue'
import { defineStore } from 'pinia'

export const useUiStore = defineStore('ui', () => {
  const searchOpened = ref(false)

  function openSearch() {
    searchOpened.value = true
  }

  function closeSearch() {
    searchOpened.value = false
  }

  return {
    searchOpened,
    openSearch,
    closeSearch,
  }
})
