/** 前台站点地址解析（零配置，全部按运行期访问地址推导） */

// 本地 dev 端口映射：后台端口 -> 前台端口（与两个 vite.config.js 的 server.port 对应）
const LOCAL_FRONTEND_PORT = { '5174': '5173', '25173': '15173' }

/** 前台站点根地址（不含末尾斜杠） */
export function frontendOrigin() {
  const current = new URL(window.location.href)
  const isLocalHost = /^(localhost|127\.0\.0\.1)$/i.test(current.hostname)

  // 本地开发：按端口映射推导前台地址
  if (isLocalHost && LOCAL_FRONTEND_PORT[current.port]) {
    return `${current.protocol}//${current.hostname}:${LOCAL_FRONTEND_PORT[current.port]}`
  }

  // 生产：前台与后台同主机、仅端口不同，去掉后台端口即前台地址
  return `${current.protocol}//${current.hostname}`
}

/** 拼接前台页面完整 URL，如 frontendUrl('/about/') */
export function frontendUrl(path = '/') {
  return `${frontendOrigin()}${path.startsWith('/') ? path : `/${path}`}`
}
