import { onBeforeUnmount, watch } from 'vue'
import { useRoute } from 'vue-router'
import { site } from '@/config/site'

function setMeta(name, content) {
  if (!content) return
  let element = document.querySelector(`meta[name="${name}"]`)
  if (!element) {
    element = document.createElement('meta')
    element.setAttribute('name', name)
    document.head.appendChild(element)
  }
  element.setAttribute('content', content)
}

export function usePageMeta(title, description) {
  const route = useRoute()

  const apply = () => {
    const pageTitle = title.value ?? title
    document.title = pageTitle
      ? `${pageTitle}${site.tabTitleSeparator}${site.title}`
      : site.title
    setMeta('description', description?.value ?? description ?? site.description)
  }

  watch(
    () => [route.fullPath, title?.value ?? title],
    apply,
    { immediate: true },
  )

  onBeforeUnmount(() => {
    setMeta('description', site.description)
  })
}
