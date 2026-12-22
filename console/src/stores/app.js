import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { darkTheme } from 'naive-ui'

const THEME_KEY = 'playway_console_theme'

function readDark() {
  const saved = localStorage.getItem(THEME_KEY)
  if (saved === 'dark') return true
  if (saved === 'light') return false
  return window.matchMedia('(prefers-color-scheme: dark)').matches
}

export const useAppStore = defineStore('app', () => {
  const dark = ref(readDark())
  const collapsed = ref(false)

  const naiveTheme = computed(() => (dark.value ? darkTheme : null))

  function toggleDark() {
    dark.value = !dark.value
    localStorage.setItem(THEME_KEY, dark.value ? 'dark' : 'light')
  }

  function setCollapsed(value) {
    collapsed.value = value
  }

  return { dark, collapsed, naiveTheme, toggleDark, setCollapsed }
})
