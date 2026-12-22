import { watchEffect } from 'vue'
import { useRoute } from 'vue-router'
import { backgroundMode, banners, articleBanner } from '@/config/site'

/**
 * 全屏背景模式。
 *
 * 背景展示由后台「站点设置 - 外观与布局」控制（backgroundMode）：
 * - banner：保持原样，背景图只出现在各页顶部 Banner 区域；
 * - fullscreen：把当前页面对应的 Banner 图铺满整个视口（body 固定背景），
 *   导航栏、卡片、背景色和文字颜色保持站点原样，仅去掉 Banner 自带的黑色遮罩（样式见 app.css）。
 *
 * 文章详情页使用文章自己的 bannerImg（ArticleView 写入 articleBanner），
 * 其余页面用 config/site.js 中按页面键配置的 banners。
 */
export function useFullBackground() {
  const route = useRoute()

  watchEffect(() => {
    const root = document.documentElement
    const enabled = backgroundMode.value === 'fullscreen'

    if (!enabled) {
      root.classList.remove('full-bg-mode')
      root.style.removeProperty('--full-bg-image')
      return
    }

    const page = route.meta?.page
    // 文章详情优先用文章自带 banner，其余按路由页面键取
    let image = ''
    if (page === 'article') {
      image = articleBanner.value || banners.article
    } else {
      const key = page === 'home' || page === 'archive' || page === 'about' || page === 'links'
        ? page
        : page === 'categories' || page === 'category'
          ? 'category'
          : page === 'tags' || page === 'tag'
            ? 'tag'
            : page === '404'
              ? '404'
              : 'page'
      image = banners[key] || banners.home
    }

    root.style.setProperty('--full-bg-image', `url("${image}")`)
    root.classList.add('full-bg-mode')
  })
}
