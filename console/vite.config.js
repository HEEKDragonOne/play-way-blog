import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

// 环境变量按运行模式自动加载，见同目录 .env.development / .env.production：
//   npm run dev   (mode=development) -> .env.development，本地代理到后端与 MinIO
//   npm run build (mode=production)  -> .env.production，生产走 nginx 同源反代，代理不进产物
// VITE_API_ORIGIN   ：本地后端接口地址（默认 http://localhost:9090）
// VITE_FILES_ORIGIN ：本地 MinIO 地址（默认 http://192.168.199.38:9000）
// 说明：代理目标仅用于本地 dev / preview，生产构建不经过这里。
// 图片：后端返回相对路径 /files/xxx（public-host 留空），生产由 nginx 反代到对象存储；
// 本地 dev/preview 用 /files 代理直连 MinIO，等价于生产 nginx 的：
//   location /files/ { proxy_pass http://<minio>/blog/; }  （去掉 /files 前缀，注入 bucket 名 blog）
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const apiOrigin = env.VITE_API_ORIGIN || 'http://localhost:9090'
  const filesOrigin = env.VITE_FILES_ORIGIN || 'http://192.168.199.38:9000'
  const proxy = {
    '/api': { target: apiOrigin, changeOrigin: true },
    '/files': {
      target: filesOrigin,
      changeOrigin: true,
      // 对齐生产 nginx：/files/xxx -> <minio>/blog/xxx（注入 bucket 名 blog）
      rewrite: (path) => path.replace(/^\/files/, '/blog'),
    },
  }

  // 后台独立端口部署（nginx 单独一个 server 托管 console），构建 base 为根路径 /
  // 对外访问形如 http://192.168.199.180:8080/，不再有 /admin/ 子路径。
  return {
    plugins: [vue()],
    base: '/',
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: {
      host: '0.0.0.0',
      port: 5174,
      open: false,
      proxy,
    },
    preview: {
      host: '0.0.0.0',
      port: 25173,
      open: false,
      proxy,
    },
  }
})
