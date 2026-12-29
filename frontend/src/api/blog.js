/** 博客前台公开 API 层 */

import { buildSignatureHeaders, clearSignaturePublicKey, withBearer } from '@/utils/apiSignature'

const BASE_PATH = '/api/blog'
const REQUEST_TIMEOUT_MS = 15000

/** 前台用户 token 存储键（与后台 console 的 token 隔离） */
const PORTAL_TOKEN_KEY = 'playway_portal_token'

/** 对外图片访问前缀，需与 nginx /files 反代、后端 publicUrlPrefix 一致 */
const IMAGE_URL_PREFIX = '/files/'

/** 读取/写入/清除前台 token */
export function getPortalToken() {
  return localStorage.getItem(PORTAL_TOKEN_KEY) || ''
}
export function setPortalToken(token) {
  if (token) localStorage.setItem(PORTAL_TOKEN_KEY, token)
  else localStorage.removeItem(PORTAL_TOKEN_KEY)
}
export function clearPortalToken() {
  localStorage.removeItem(PORTAL_TOKEN_KEY)
  clearSignaturePublicKey()
}

/** 前台带登录态请求的鉴权头 */
function authHeaders() {
  const token = getPortalToken()
  return token ? { Authorization: withBearer(token) } : {}
}

/**
 * 写请求在途去重：相同 method + path + body 的请求在飞行中只发一次，
 * 后续重复点击直接复用同一个 Promise，避免连点造成重复评论/重复注册等。
 * GET/HEAD 不去重（文章列表等需要重复请求）；完成后自动移除，不影响下一次正常操作。
 */
const pendingWrites = new Map()

function inFlightKey(path, options) {
  const method = (options.method || 'GET').toUpperCase()
  if (method === 'GET' || method === 'HEAD') return null
  if (options.body instanceof FormData) return null
  const body = options.body == null
    ? ''
    : (typeof options.body === 'string' ? options.body : JSON.stringify(options.body))
  return `${method}:${path}:${body}`
}

/** 为标记 signed 的请求附加 RSA 公钥加密签名头 */
async function withSignature(path, options) {
  if (!options.signed) return options
  const method = (options.method || 'GET').toUpperCase()
  const body = options.body == null
    ? ''
    : (typeof options.body === 'string' ? options.body : JSON.stringify(options.body))
  const signatureHeaders = await buildSignatureHeaders({
    method,
    path,
    body,
    token: getPortalToken(),
  })
  return { ...options, headers: { ...(options.headers || {}), ...signatureHeaders } }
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

/** 统一响应解析：校验 HTTP 状态与业务 code，返回 data */
async function doRequest(path, options = {}) {
  const signedOptions = await withSignature(path, options)
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS)
  try {
    const response = await fetch(path, {
      ...signedOptions,
      headers: { Accept: 'application/json', ...(signedOptions.headers || {}) },
      signal: controller.signal,
    })
    const text = await response.text()
    const body = text ? JSON.parse(text) : null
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

/**
 * 把后端返回的图片值解析为可直接用于 img src 的地址。
 * - 空值返回空串
 * - 完整 URL / 以 / 开头的本地路径（含 /files/、/img/）原样返回
 * - 纯 objectKey 补 /files/ 前缀
 */
export function resolveImageUrl(value) {
  if (!value || typeof value !== 'string') return ''
  const trimmed = value.trim()
  if (!trimmed) return ''
  if (/^(https?:)?\/\//.test(trimmed) || trimmed.startsWith('/')) return trimmed
  return IMAGE_URL_PREFIX + trimmed
}

/** 把对象参数序列化为 query string，跳过空值 */
function toQuery(params = {}) {
  const search = new URLSearchParams()
  for (const [key, value] of Object.entries(params)) {
    if (value !== null && value !== undefined && value !== '') {
      search.append(key, String(value))
    }
  }
  const query = search.toString()
  return query ? `?${query}` : ''
}

export const blogApi = {
  /**
   * 分页查询已发布文章。后台已强制过滤发布状态，前端不再传 status。
   * @param {{pageNum?:number,pageSize?:number,keyword?:string,categoryId?:number,tagId?:number}} params
   */
  pageArticles(params = {}) {
    return request(`${BASE_PATH}/articles/page${toQuery(params)}`)
  },

  /** 搜索已发布文章：过滤与匹配全部由后端完成，前端不再拉全量建索引 */
  search(keyword, limit = 10) {
    return request(`${BASE_PATH}/search${toQuery({ keyword, limit })}`)
  },

  /** 查询全部已发布文章（自动翻页拉全，用于归档/分类/标签的本地派生） */
  async allPublishedArticles() {
    const pageSize = 500
    const first = await this.pageArticles({ pageNum: 1, pageSize })
    if (!first || !first.records) return []
    const totalPages = Number(first.totalPages || 1)
    const all = [...first.records]
    for (let page = 2; page <= totalPages; page += 1) {
      const result = await this.pageArticles({ pageNum: page, pageSize })
      if (result?.records?.length) all.push(...result.records)
    }
    return all
  },

  /** 文章详情（含完整正文，按 ltUuid 单独查询） */
  getArticle(ltUuid) {
    return request(`${BASE_PATH}/articles/${encodeURIComponent(ltUuid)}`)
  },

  /** 记录一次阅读（真实阅读量累加到 Redis），返回累加后的展示阅读量 */
  recordArticleView(ltUuid) {
    return request(`${BASE_PATH}/articles/${encodeURIComponent(ltUuid)}/view`, { method: 'POST' })
  },

  /** 站点统计（后端聚合计算，前端只展示） */
  getStats() {
    return request(`${BASE_PATH}/stats`)
  },

  /** 记录一次站点访问（PV + UV） */
  recordSiteVisit() {
    return request(`${BASE_PATH}/stats/visit`, { method: 'POST' })
  },

  /** 分类树 */
  categoryTree() {
    return request(`${BASE_PATH}/categories/tree`)
  },

  /** 标签列表 */
  tags() {
    return request(`${BASE_PATH}/tags/list`)
  },

  /** 友链列表（后端已强制只返回显示状态的友链） */
  links() {
    return request(`${BASE_PATH}/links/list`)
  },

  /** 页面列表 */
  pages() {
    return request(`${BASE_PATH}/pages/list`)
  },

  /** 页面详情（按 pageKey） */
  pageDetail(pageKey) {
    return request(`${BASE_PATH}/pages/${encodeURIComponent(pageKey)}`)
  },

  /** 站点配置列表 */
  settings() {
    return request(`${BASE_PATH}/settings/list`)
  },

  /** 看门狗展示开关与运行配置（后台统一维护，前台只读） */
  petConfig() {
    return request(`${BASE_PATH}/pet-config`)
  },

  /** 查询指定文章的已通过评论（按创建时间升序） */
  listComments(ltUuid) {
    return request(`${BASE_PATH}/comments/${encodeURIComponent(ltUuid)}`)
  },

  /** 提交评论（按前台配置决定是否需要登录，提交后需后台审核通过才展示） */
  submitComment(payload) {
    return request(`${BASE_PATH}/comments`, {
      method: 'POST',
      headers: { ...authHeaders(), 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    })
  },

  // ============ 前台用户：登录 / 密码 / 配置 ============

  /** 前台公开配置：匿名评论开关、注册开关 */
  portalConfig() {
    return request(`${BASE_PATH}/auth/config`)
  },

  /** 发送邮箱验证码（邮件服务未启用时后端抛业务异常） */
  sendEmailCode(email, scene) {
    return request(`${BASE_PATH}/auth/code`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, scene }),
    })
  },

  /** 邮箱登录：codeType=code（验证码，首次自动注册）或 password（邮箱+密码） */
  portalLogin(payload) {
    return request(`${BASE_PATH}/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    })
  },

  /** 当前登录用户 */
  portalCurrent() {
    return request(`${BASE_PATH}/auth/current`, { headers: authHeaders() })
  },

  /** 领取当日登录奖励（当天已中奖时返回 null） */
  claimDailyLogin() {
    return request(`${BASE_PATH}/marketing/daily-login/claim`, {
      method: 'POST',
      headers: authHeaders(),
    })
  },

  /** 用户公开资料（头像、昵称） */
  getUserProfile(userId) {
    return request(`${BASE_PATH}/users/${encodeURIComponent(userId)}/profile`)
  },

  /** 关注统计：粉丝数、关注数与当前用户是否已关注 */
  getFollowProfile(userId) {
    return request(`${BASE_PATH}/marketing/follow/profile${toQuery({ userId })}`, {
      headers: authHeaders(),
    })
  },

  /** 关注指定用户 */
  followUser(targetUserId) {
    return request(`${BASE_PATH}/marketing/follow/${encodeURIComponent(targetUserId)}`, {
      method: 'POST',
      headers: authHeaders(),
    })
  },

  /** 取消关注指定用户 */
  unfollowUser(targetUserId) {
    return request(`${BASE_PATH}/marketing/follow/${encodeURIComponent(targetUserId)}`, {
      method: 'DELETE',
      headers: authHeaders(),
    })
  },

  /** 退出登录 */
  portalLogout() {
    return request(`${BASE_PATH}/auth/logout`, {
      method: 'POST',
      headers: authHeaders(),
    })
  },

  /** 设置/修改密码（首次设置无需验证码，已设置过需邮箱验证码） */
  portalSetPassword(payload) {
    return request(`${BASE_PATH}/auth/password`, {
      method: 'POST',
      headers: { ...authHeaders(), 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    })
  },

  /** 修改用户名（昵称），受冷却期限制 */
  portalUpdateNickname(nickname) {
    return request(`${BASE_PATH}/auth/nickname`, {
      method: 'POST',
      headers: { ...authHeaders(), 'Content-Type': 'application/json' },
      body: JSON.stringify({ nickname }),
    })
  },

  /**
   * 上传并更新当前用户头像（一步到位：校验+存储+落库）。
   * 文件类型/大小由前端预校验、后端魔数复核；FormData 不手动设 Content-Type，
   * 由浏览器补全 multipart boundary。
   * @param {File} file 图片文件，JPG/PNG/WebP，≤2MB
   * @returns {Promise<string>} 头像可访问 URL
   */
  portalUploadAvatar(file) {
    const form = new FormData()
    form.append('file', file)
    return request(`${BASE_PATH}/auth/avatar`, {
      method: 'POST',
      headers: authHeaders(),
      body: form,
    })
  },
}

/** 文件柜公开接口：寄件与口令取件 */
export const cabinetApi = {
  /** 分享文本，返回口令与元信息 */
  shareText(payload) {
    return request(`${BASE_PATH}/cabinet/share`, {
      method: 'POST',
      headers: { ...authHeaders(), 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    })
  },

  /** 上传文件，返回口令与元信息 */
  uploadFile(file, expireHours, maxViews) {
    const form = new FormData()
    form.append('file', file)
    form.append('expireHours', String(expireHours))
    form.append('maxViews', String(maxViews))
    return request(`${BASE_PATH}/cabinet/upload`, {
      method: 'POST',
      headers: authHeaders(),
      body: form,
    })
  },

  /** 查询分享元信息，不消耗取件次数 */
  getInfo(code) {
    return request(`${BASE_PATH}/cabinet/${encodeURIComponent(code)}`)
  },

  /** 读取文本内容，消耗一次取件额度 */
  getText(code) {
    return request(`${BASE_PATH}/cabinet/${encodeURIComponent(code)}/text`)
  },

  /** 文件下载地址（由浏览器直接发起，消耗一次取件额度） */
  downloadUrl(code) {
    return `${BASE_PATH}/cabinet/${encodeURIComponent(code)}/download`
  },
}
