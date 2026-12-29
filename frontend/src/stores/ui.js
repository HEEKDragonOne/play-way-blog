import { ref } from 'vue'
import { defineStore } from 'pinia'

export const useUiStore = defineStore('ui', () => {
  const searchOpened = ref(false)
  const profileTarget = ref(null)

  function openSearch() {
    searchOpened.value = true
  }

  function closeSearch() {
    searchOpened.value = false
  }

  /** 打开用户资料浮层，anchorRect 为触发元素的视口坐标，fallback 为调用方已有的昵称/头像 */
  function openUserProfile(target) {
    profileTarget.value = target
  }

  function closeUserProfile() {
    profileTarget.value = null
  }

  return {
    searchOpened,
    profileTarget,
    openSearch,
    closeSearch,
    openUserProfile,
    closeUserProfile,
  }
})
