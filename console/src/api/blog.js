/**
 * 博客后台管理 API 客户端。
 *
 * 后台请求统一走 /api/admin，与前台公开接口 /api/blog 物理分离；
 * 生产环境由 nginx 转发到后端，开发环境由 vite proxy 转发。
 */

const BASE_PATH = '/api/admin'
const STORAGE_PATH = '/api/storage'
const REQUEST_TIMEOUT_MS = 15000
const BEARER_PREFIX = 'Bearer '

/** 统一 Sa-Token 鉴权头值，避免重复拼接前缀 */
function withBearer(token) {
  if (!token) return ''
  return token.startsWith(BEARER_PREFIX) ? token : `${BEARER_PREFIX}${token}`
}

/** 图片访问前缀：与后端 playway.storage.public-url-prefix / nginx /files/ 反代一致 */
const IMAGE_URL_PREFIX = '/files/'

/**
 * 把业务字段里的图片值解析成可直接用于 img src 的地址。
 * 兼容三种历史/新增取值：
 *   1. 完整 URL（http(s):// 或 //）与本地静态路径（/img/...、/files/...）原样返回；
 *      后端默认返回相对路径 /files/xxx，浏览器按当前页面 IP+端口自动解析
 *      （后台走 nginx 后台端口的 /files/ 反代），任意机器部署都无需改图片地址；
 *   2. 纯 objectKey（如 2026/01/xxx.jpg）补 /files/ 前缀；
 *   3. 空值返回空串，由调用方决定占位图。前端无需任何 MinIO/图片地址配置。
 */
export function resolveImageUrl(value) {
  if (!value || typeof value !== 'string') return ''
  const trimmed = value.trim()
  if (!trimmed) return ''
  if (/^(https?:)?\/\//.test(trimmed) || trimmed.startsWith('/')) return trimmed
  return IMAGE_URL_PREFIX + trimmed
}

/**
 * 上传单张图片到对象存储（MinIO）。
 * 使用独立请求：storage 接口在 /api/storage，不走 /api/admin，且为 multipart。
 * @param {File} file 图片文件
 * @returns {Promise<{objectKey:string,url:string,name:string}>}
 */
export async function uploadImage(file) {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS)
  try {
    const form = new FormData()
    form.append('file', file)
    const token = readToken()
    const response = await fetch(`${STORAGE_PATH}/upload`, {
      method: 'POST',
      body: form,
      headers: token ? { Authorization: withBearer(token) } : {},
      signal: controller.signal,
    })
    const text = await response.text()
    const body = text ? JSON.parse(text) : null
    if (body && body.code === 401) {
      handleUnauthorized()
      throw new Error(body?.message || '登录已过期，请重新登录')
    }
    if (!response.ok || !body || body.code !== 200) {
      throw new Error(body?.message || `上传失败（${response.status}）`)
    }
    return body.data
  } catch (error) {
    if (error.name === 'AbortError') {
      throw new Error('上传超时，请稍后重试')
    }
    throw error
  } finally {
    clearTimeout(timer)
  }
}

function buildQuery(params) {
  const search = new URLSearchParams()
  Object.entries(params || {}).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      search.append(key, value)
    }
  })
  const query = search.toString()
  return query ? `?${query}` : ''
}

/** 从本地存储读取当前令牌（与 stores/auth.js 的键保持一致） */
function readToken() {
  return localStorage.getItem('playway_console_token') || sessionStorage.getItem('playway_console_token') || ''
}

/** 认证失败时清理令牌并跳转登录页，避免停留在失效会话 */
function handleUnauthorized() {
  localStorage.removeItem('playway_console_token')
  localStorage.removeItem('playway_console_user')
  sessionStorage.removeItem('playway_console_token')
  sessionStorage.removeItem('playway_console_user')
  if (location.pathname !== '/login') {
    location.href = '/login'
  }
}

/**
 * 写请求在途去重：相同 method + path + body 的请求在飞行中只发一次，
 * 后续重复点击直接复用同一个 Promise，避免连点造成多次数据库变更。
 * GET/HEAD 不去重（列表刷新等需要重复请求）；完成后自动移除，不影响下一次正常操作。
 */
const pendingWrites = new Map()

function inFlightKey(path, options) {
  const method = (options.method || 'GET').toUpperCase()
  if (method === 'GET' || method === 'HEAD') return null
  const body = options.body == null
    ? ''
    : (typeof options.body === 'string' ? options.body : JSON.stringify(options.body))
  return `${method}:${path}:${body}`
}

async function request(path, options = {}) {
  const key = inFlightKey(path, options)
  if (key && pendingWrites.has(key)) {
    return pendingWrites.get(key)
  }
  const task = doRequest(path, options)
  if (!key) return task
  pendingWrites.set(key, task)
  task.then(
    () => pendingWrites.delete(key),
    () => pendingWrites.delete(key)
  )
  return task
}

async function doRequest(path, options = {}) {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS)
  try {
    const token = readToken()
    const response = await fetch(`${BASE_PATH}${path}`, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: withBearer(token) } : {}),
        ...(options.headers || {}),
      },
      signal: controller.signal,
    })
    const text = await response.text()
    const body = text ? JSON.parse(text) : null
    if (body && body.code === 401) {
      handleUnauthorized()
      throw new Error(body?.message || '登录已过期，请重新登录')
    }
    if (!response.ok || !body || body.code !== 200) {
      throw new Error(body?.message || `请求失败（${response.status}）`)
    }
    return body.data
  } catch (error) {
    if (error.name === 'AbortError') {
      throw new Error('请求超时，请稍后重试')
    }
    throw error
  } finally {
    clearTimeout(timer)
  }
}

function jsonBody(data) {
  return { body: JSON.stringify(data) }
}

/** multipart 上传：不设 Content-Type，由浏览器补全 boundary；带后台 token 与 401 处理 */
async function uploadFile(path, file, fields = {}) {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS)
  try {
    const form = new FormData()
    form.append('file', file)
    Object.entries(fields || {}).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') form.append(key, value)
    })
    const token = readToken()
    const response = await fetch(`${BASE_PATH}${path}`, {
      method: 'POST',
      body: form,
      headers: token ? { Authorization: withBearer(token) } : {},
      signal: controller.signal,
    })
    const text = await response.text()
    const body = text ? JSON.parse(text) : null
    if (body && body.code === 401) {
      handleUnauthorized()
      throw new Error(body?.message || '登录已过期，请重新登录')
    }
    if (!response.ok || !body || body.code !== 200) {
      throw new Error(body?.message || `上传失败（${response.status}）`)
    }
    return body.data
  } catch (error) {
    if (error.name === 'AbortError') {
      throw new Error('上传超时，请稍后重试')
    }
    throw error
  } finally {
    clearTimeout(timer)
  }
}

export const blogApi = {
  // 登录验证码（匿名可访问）
  getCaptcha: () => request('/auth/code'),
  verifyCaptcha: (uuid, code) =>
    request(`/auth/code/verify${buildQuery({ uuid, code })}`, { method: 'POST' }),

  // 认证
  login: (data) => request('/auth/login', { method: 'POST', ...jsonBody(data) }),
  logout: () => request('/auth/logout', { method: 'POST' }),
  currentUser: () => request('/auth/current'),

  // 用户管理
  listUsers: () => request('/users/list'),
  getProfile: () => request('/users/profile'),
  updateProfile: (data) => request('/users/profile', { method: 'PUT', ...jsonBody(data) }),
  changePassword: (data) => request('/users/profile/password', { method: 'PUT', ...jsonBody(data) }),
  createUser: (data) => request('/users', { method: 'POST', ...jsonBody(data) }),
  updateUser: (ltUuid, data) => request(`/users/${ltUuid}`, { method: 'PUT', ...jsonBody(data) }),
  deleteUser: (ltUuid) => request(`/users/${ltUuid}`, { method: 'DELETE' }),
  updateUserStatus: (ltUuid, status) => request(`/users/${ltUuid}/status/${status}`, { method: 'PUT' }),
  resetUserPassword: (ltUuid) => request(`/users/${ltUuid}/reset-password`, { method: 'POST' }),
  resetUserLoginSecurity: (ltUuid) => request(`/users/${ltUuid}/reset-login-security`, { method: 'POST' }),

  // 文章
  pageArticles: (params) => request(`/articles/page${buildQuery(params)}`),
  getArticle: (ltUuid) => request(`/articles/${encodeURIComponent(ltUuid)}`),
  createArticle: (data) => request('/articles', { method: 'POST', ...jsonBody(data) }),
  updateArticle: (ltUuid, data) =>
    request(`/articles/${encodeURIComponent(ltUuid)}`, { method: 'PUT', ...jsonBody(data) }),
  deleteArticle: (ltUuid) =>
    request(`/articles/${encodeURIComponent(ltUuid)}`, { method: 'DELETE' }),
  updateArticleStatus: (ltUuid, status) =>
    request(`/articles/${encodeURIComponent(ltUuid)}/status/${status}`, { method: 'PUT' }),

  // 分类
  categoryTree: () => request('/categories/tree'),
  createCategory: (data) => request('/categories', { method: 'POST', ...jsonBody(data) }),
  updateCategory: (id, data) =>
    request(`/categories/${id}`, { method: 'PUT', ...jsonBody(data) }),
  deleteCategory: (id) => request(`/categories/${id}`, { method: 'DELETE' }),

  // 标签
  listTags: () => request('/tags/list'),
  createTag: (data) => request('/tags', { method: 'POST', ...jsonBody(data) }),
  updateTag: (id, data) => request(`/tags/${id}`, { method: 'PUT', ...jsonBody(data) }),
  deleteTag: (id) => request(`/tags/${id}`, { method: 'DELETE' }),

  // 友链
  listLinks: () => request('/links/list'),
  createLink: (data) => request('/links', { method: 'POST', ...jsonBody(data) }),
  updateLink: (id, data) => request(`/links/${id}`, { method: 'PUT', ...jsonBody(data) }),
  deleteLink: (id) => request(`/links/${id}`, { method: 'DELETE' }),

  // 独立页面
  listPages: () => request('/pages/list'),
  getPage: (pageKey) => request(`/pages/${encodeURIComponent(pageKey)}`),
  updatePage: (id, data) => request(`/pages/${id}`, { method: 'PUT', ...jsonBody(data) }),

  // 站点配置
  listSettings: () => request('/settings/list'),
  saveSettings: (items) => request('/settings', { method: 'PUT', ...jsonBody(items) }),

  // 看门狗配置
  getPetConfig: () => request('/pet-config'),
  savePetConfig: (data) => request('/pet-config', { method: 'PUT', ...jsonBody(data) }),
  resetPetConfig: () => request('/pet-config/reset', { method: 'POST' }),

  // 评论
  pageComments: (params) => request(`/comments/page${buildQuery(params)}`),
  updateCommentStatus: (id, status) =>
    request(`/comments/${id}/status/${status}`, { method: 'PUT' }),
  deleteComment: (id) => request(`/comments/${id}`, { method: 'DELETE' }),

  // 敏感词黑/白名单
  listSensitiveWords: (params) => request(`/sensitive-words/list${buildQuery(params)}`),
  listSensitiveWordsByType: (wordType) =>
    request(`/sensitive-words/words${buildQuery({ wordType })}`),
  sensitiveWordStats: () => request('/sensitive-words/stats'),
  sensitiveWordCategories: () => request('/sensitive-words/categories'),
  createSensitiveWord: (data) =>
    request('/sensitive-words', { method: 'POST', ...jsonBody(data) }),
  updateSensitiveWord: (id, data) =>
    request(`/sensitive-words/${id}`, { method: 'PUT', ...jsonBody(data) }),
  deleteSensitiveWord: (id) => request(`/sensitive-words/${id}`, { method: 'DELETE' }),
  toggleSensitiveWord: (id, enabled) =>
    request(`/sensitive-words/${id}/enabled${buildQuery({ enabled })}`, { method: 'PUT' }),
  setAllSensitiveWordsEnabled: (wordType, enabled) =>
    request(`/sensitive-words/enabled/all${buildQuery({ wordType, enabled })}`, { method: 'PUT' }),
  batchImportSensitiveWords: (data) =>
    request('/sensitive-words/batch', { method: 'POST', ...jsonBody(data) }),
  importSensitiveWordsTxt: (file, wordType, category, remark) =>
    uploadFile('/sensitive-words/import-txt', file, { wordType, category, remark }),
  reloadSensitiveWords: () => request('/sensitive-words/reload', { method: 'POST' }),
  // 后端 @RequestBody String 接收原始文本，用 text/plain 传原文（不加 JSON 引号）
  checkSensitiveText: (text) =>
    request('/sensitive-words/check', {
      method: 'POST',
      body: text,
      headers: { 'Content-Type': 'text/plain;charset=UTF-8' },
    }),

  // 文件柜管理
  pageCabinet: (params) => request(`/cabinet/list${buildQuery(params)}`),
  getCabinetContent: (id) => request(`/cabinet/${id}/content`),
  downloadCabinetFile: async (id, title) => {
    const token = readToken()
    const response = await fetch(`${BASE_PATH}/cabinet/${id}/download`, {
      headers: token ? { Authorization: withBearer(token) } : {},
    })
    if (!response.ok) {
      if (response.status === 401) handleUnauthorized()
      let msg = `下载失败（${response.status}）`
      try {
        const body = await response.json()
        if (body?.message) msg = body.message
      } catch { /* 非 JSON 响应沿用默认提示 */ }
      throw new Error(msg)
    }
    const blob = await response.blob()
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = title || 'file'
    document.body.appendChild(link)
    link.click()
    link.remove()
    // 延迟释放，避免部分浏览器在下载尚未接管前对象 URL 已失效
    setTimeout(() => URL.revokeObjectURL(url), 60000)
  },
  setCabinetStatus: (id, status) => request(`/cabinet/${id}/status/${status}`, { method: 'PUT' }),
  deleteCabinet: (id) => request(`/cabinet/${id}`, { method: 'DELETE' }),
  clearInvalidCabinet: () => request('/cabinet/clear-invalid', { method: 'POST' }),

  // 营销 - 道具管理（业务编码由后端统一绑定当前项目，无需前端传入）
  listGoods: (params) => request(`/marketing/goods/list${buildQuery(params)}`),
  getGoods: (id) => request(`/marketing/goods/${id}`),
  createGoods: (data) => request('/marketing/goods', { method: 'POST', ...jsonBody(data) }),
  updateGoods: (data) => request('/marketing/goods', { method: 'PUT', ...jsonBody(data) }),
  setGoodsStatus: (id, status) => request(`/marketing/goods/${id}/status/${status}`, { method: 'PUT' }),
  deleteGoods: (id) => request(`/marketing/goods/${id}`, { method: 'DELETE' }),

  // 营销 - 道具获取/消耗记录与发放统计（业务编码由后端统一绑定当前项目）
  getGoodsIssueStats: () => request('/marketing/records/stats'),
  listGoodsRecords: (params) => request(`/marketing/records/list${buildQuery(params)}`),
  createGoodsRecord: (data) => request('/marketing/records', { method: 'POST', ...jsonBody(data) }),

  // 营销 - 奖池与规则配置（业务编码由后端统一绑定当前项目）
  listPools: (params) => request(`/marketing/pools/list${buildQuery(params)}`),
  getPool: (poolId) => request(`/marketing/pools/${poolId}`),
  createPool: (data) => request('/marketing/pools', { method: 'POST', ...jsonBody(data) }),
  updatePool: (data) => request('/marketing/pools', { method: 'PUT', ...jsonBody(data) }),
  setPoolStatus: (poolId, status) => request(`/marketing/pools/${poolId}/status/${status}`, { method: 'PUT' }),
  deletePool: (poolId) => request(`/marketing/pools/${poolId}`, { method: 'DELETE' }),
  listPoolRules: (poolId) => request(`/marketing/pools/${poolId}/rules`),
  addPoolRule: (poolId, data) => request(`/marketing/pools/${poolId}/rules`, { method: 'POST', ...jsonBody(data) }),
  updatePoolRule: (data) => request('/marketing/pools/rules', { method: 'PUT', ...jsonBody(data) }),
  deletePoolRule: (ruleId) => request(`/marketing/pools/rules/${ruleId}`, { method: 'DELETE' }),
  tryDrawPool: (poolId) => request(`/marketing/pools/${poolId}/try-draw`, { method: 'POST' }),

  // 营销 - 等级组件与等级项配置（业务编码由后端统一绑定当前项目，组件编码自动生成）
  listGrades: (params) => request(`/marketing/grades/list${buildQuery(params)}`),
  getGrade: (activityId) => request(`/marketing/grades/${activityId}`),
  createGrade: (data) => request('/marketing/grades', { method: 'POST', ...jsonBody(data) }),
  updateGrade: (data) => request('/marketing/grades', { method: 'PUT', ...jsonBody(data) }),
  setGradeStatus: (activityId, status) => request(`/marketing/grades/${activityId}/status/${status}`, { method: 'PUT' }),
  deleteGrade: (activityId) => request(`/marketing/grades/${activityId}`, { method: 'DELETE' }),
  listGradeLevels: (activityId) => request(`/marketing/grades/${activityId}/levels`),
  addGradeLevel: (activityId, data) => request(`/marketing/grades/${activityId}/levels`, { method: 'POST', ...jsonBody(data) }),
  updateGradeLevel: (data) => request('/marketing/grades/levels', { method: 'PUT', ...jsonBody(data) }),
  deleteGradeLevel: (levelId) => request(`/marketing/grades/levels/${levelId}`, { method: 'DELETE' }),
  searchAwardPools: (keyword, limit = 10) => request(`/marketing/grades/award-pools${buildQuery({ keyword, limit })}`),

  // 营销 - 关联组件配置（业务编码由后端统一绑定当前项目，组件编码自动生成）
  listRelations: (params) => request(`/marketing/relations/list${buildQuery(params)}`),
  getRelation: (activityId) => request(`/marketing/relations/${activityId}`),
  createRelation: (data) => request('/marketing/relations', { method: 'POST', ...jsonBody(data) }),
  updateRelation: (data) => request('/marketing/relations', { method: 'PUT', ...jsonBody(data) }),
  setRelationStatus: (activityId, status) => request(`/marketing/relations/${activityId}/status/${status}`, { method: 'PUT' }),
  deleteRelation: (activityId) => request(`/marketing/relations/${activityId}`, { method: 'DELETE' }),
  listRelationRecords: (activityId, userId) => request(`/marketing/relations/${activityId}/relations${buildQuery({ userId })}`),
  deleteRelationRecord: (activityId, userId, targetUserId) =>
    request(`/marketing/relations/${activityId}/relations${buildQuery({ userId, targetUserId })}`, { method: 'DELETE' }),

  // 营销 - 发奖记录管理（业务编码由后端统一绑定当前项目）
  listAwardRecords: (params) => request(`/marketing/award-records/list${buildQuery(params)}`),
  getAwardRecord: (recordId) => request(`/marketing/award-records/${recordId}`),
  resendAwardRecord: (recordId) => request(`/marketing/award-records/${recordId}/resend`, { method: 'POST' }),
}
