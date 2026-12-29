/** 前台 RSA 公钥加密签名工具，与后端 @ApiSignature 对齐 */

const PUBLIC_KEY_PATH = '/api/blog/auth/public-key'
const BEARER_PREFIX = 'Bearer '

/** 统一 Sa-Token 鉴权头值，避免重复拼接前缀 */
export function withBearer(token) {
  if (!token) return ''
  return token.startsWith(BEARER_PREFIX) ? token : `${BEARER_PREFIX}${token}`
}

let cachedPublicKey = ''
let cachedToken = ''

/** 拉取并缓存当前登录用户的 RSA 公钥 */
async function loadPublicKey(token) {
  if (!token) throw new Error('请先登录')
  if (cachedToken === token && cachedPublicKey) return cachedPublicKey
  const response = await fetch(PUBLIC_KEY_PATH, {
    headers: { Accept: 'application/json', Authorization: withBearer(token) },
  })
  const result = response.ok ? await response.json() : null
  if (!response.ok || result?.code !== 200 || !result?.data) {
    throw new Error(result?.message || '获取签名公钥失败')
  }
  cachedToken = token
  cachedPublicKey = result.data
  return cachedPublicKey
}

/** 生成 16 字节随机 nonce（32 位十六进制） */
function randomNonce() {
  const bytes = new Uint8Array(16)
  crypto.getRandomValues(bytes)
  return Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('')
}

/** ArrayBuffer 转 Base64 */
function toBase64(buffer) {
  const bytes = new Uint8Array(buffer)
  let binary = ''
  for (const b of bytes) binary += String.fromCharCode(b)
  return btoa(binary)
}

/** Base64 转 Uint8Array */
function base64ToBytes(base64) {
  const binary = atob(base64)
  return Uint8Array.from(binary, (c) => c.charCodeAt(0))
}

/**
 * 生成签名请求头。签名接口约定：参数放 JSON body，path 不含 query。
 * 明文为 method、path、timestamp、nonce、body 按换行拼接，用用户 RSA 公钥加密。
 */
export async function buildSignatureHeaders({ method, path, body = '', token }) {
  if (!globalThis.crypto?.subtle) {
    throw new Error('当前环境不支持加密签名，请使用 HTTPS 或 localhost 访问')
  }
  const publicKey = await loadPublicKey(token)
  const timestamp = String(Date.now())
  const nonce = randomNonce()
  const canonical = [method.toUpperCase(), path, timestamp, nonce, body].join('\n')
  const key = await crypto.subtle.importKey(
    'spki',
    base64ToBytes(publicKey),
    { name: 'RSA-OAEP', hash: 'SHA-256' },
    false,
    ['encrypt']
  )
  const cipher = await crypto.subtle.encrypt(
    { name: 'RSA-OAEP' },
    key,
    new TextEncoder().encode(canonical)
  )
  return {
    'X-Sign-Timestamp': timestamp,
    'X-Sign-Nonce': nonce,
    'X-Sign': toBase64(cipher),
  }
}

/** 退出登录时清理公钥缓存 */
export function clearSignaturePublicKey() {
  cachedPublicKey = ''
  cachedToken = ''
}
