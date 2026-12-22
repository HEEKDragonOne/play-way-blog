import { createApp } from 'vue'
import { createPinia } from 'pinia'
import naive from 'naive-ui'
import dayjs from 'dayjs'
import 'dayjs/locale/zh-cn'
import App from './App.vue'
import router from './router'
import 'nprogress/nprogress.css'
import './styles/main.css'

dayjs.locale('zh-cn')

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(naive)
app.mount('#app')
