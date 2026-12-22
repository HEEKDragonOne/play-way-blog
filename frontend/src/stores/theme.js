import { computed, ref, watchEffect } from 'vue'
import { defineStore } from 'pinia'

const STORAGE_KEY = 'Fluid_Color_Scheme'

function readStoredMode() {
  try {
    const value = localStorage.getItem(STORAGE_KEY)
    return value === 'light' || value === 'dark' ? value : 'auto'
  } catch {
    return 'auto'
  }
}

export const useThemeStore = defineStore('theme', () => {
  const media = window.matchMedia('(prefers-color-scheme: dark)')
  const systemDark = ref(media.matches)

  const handleChange = (event) => {
    systemDark.value = event.matches
  }
  if (typeof media.addEventListener === 'function') {
    media.addEventListener('change', handleChange)
  }

  const mode = ref(readStoredMode())

  const effectiveMode = computed(() => {
    if (mode.value === 'auto') {
      return systemDark.value ? 'dark' : 'light'
    }
    return mode.value
  })

  const isDark = computed(() => effectiveMode.value === 'dark')

  watchEffect(() => {
    const value = effectiveMode.value
    const root = document.documentElement
    root.setAttribute('data-user-color-scheme', value)
    root.style.colorScheme = value
    const meta = document.querySelector('meta[name="theme-color"]')
    if (meta) {
      meta.setAttribute('content', value === 'dark' ? '#1f3144' : '#2f4154')
    }
  })

  function toggle() {
    const next = isDark.value ? 'light' : 'dark'
    mode.value = next
    try {
      localStorage.setItem(STORAGE_KEY, next)
    } catch {
      /* ignore storage errors */
    }
  }

  return {
    mode,
    effectiveMode,
    isDark,
    toggle,
  }
})
