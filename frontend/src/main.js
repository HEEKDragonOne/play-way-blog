import { createApp } from 'vue'
import { createPinia } from 'pinia'
import NProgress from 'nprogress'

import 'bootstrap/dist/css/bootstrap.min.css'
import 'github-markdown-css/github-markdown.css'
import './styles/iconfont.css'
import './styles/iconfont-social.css'
import './styles/highlight.css'
import './styles/highlight-dark.css'
import './styles/fluid.css'
import './styles/app.css'
import 'nprogress/nprogress.css'

import App from './App.vue'
import router from './router'

NProgress.configure({ showSpinner: false, trickleSpeed: 100 })

// 关闭浏览器原生的滚动位置恢复：刷新页面后一律从顶部开始，
// 不依赖 Vue Router 内部设置，避免不同浏览器行为不一致。
if ('scrollRestoration' in history) {
  history.scrollRestoration = 'manual'
}
window.scrollTo({ top: 0, left: 0, behavior: 'instant' })

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.mount('#app')
