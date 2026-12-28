import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { blogApi } from '@/api/blog'

const TOKEN_KEY = 'playway_console_token'
const USER_KEY = 'playway_console_user'

function readValue(key) {
  return localStorage.getItem(key) || sessionStorage.getItem(key) || ''
}

function readUser() {
  try {
    return JSON.parse(readValue(USER_KEY) || 'null')
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref(readValue(TOKEN_KEY))
  const user = ref(readUser())

  const isLoggedIn = computed(() => Boolean(token.value))

  /**
   * 调用后端登录：账号密码 + 验证码由后端一次性校验，
   * 成功后保存 Sa-Token 令牌与用户信息。
   */
  async function login({ username, password, uuid, code, remember = true }) {
    const data = await blogApi.login({ username, password, uuid, code })
    token.value = data.token
    user.value = {
      name: data.nickname || data.username || '管理员',
      account: data.username,
      role: data.role || 'user',
      userId: data.userId,
      avatar: data.avatar || '',
      grade: data.grade || null,
    }
    persistUser(remember)
  }

  /** 从后端同步当前会话的头像与等级，避免旧登录态缺少新字段 */
  async function refresh() {
    if (!token.value) return
    const data = await blogApi.currentUser()
    user.value = {
      name: data.nickname || data.username || '管理员',
      account: data.username,
      role: data.role || 'user',
      userId: data.userId,
      avatar: data.avatar || user.value?.avatar || '',
      grade: data.grade || null,
    }
    persistUser(Boolean(localStorage.getItem(TOKEN_KEY)))
  }

  function updateAvatar(avatar) {
    if (!user.value) return
    user.value = { ...user.value, avatar: avatar || '' }
    const storage = localStorage.getItem(TOKEN_KEY) ? localStorage : sessionStorage
    storage.setItem(USER_KEY, JSON.stringify(user.value))
  }

  function persistUser(remember) {
    const storage = remember ? localStorage : sessionStorage
    const other = remember ? sessionStorage : localStorage
    storage.setItem(TOKEN_KEY, token.value)
    storage.setItem(USER_KEY, JSON.stringify(user.value))
    other.removeItem(TOKEN_KEY)
    other.removeItem(USER_KEY)
  }

  async function logout() {
    try {
      await blogApi.logout()
    } catch {
      // 令牌可能已失效，忽略后端登出失败，仍清理本地状态
    }
    clearLocal()
  }

  function clearLocal() {
    token.value = ''
    user.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
    sessionStorage.removeItem(TOKEN_KEY)
    sessionStorage.removeItem(USER_KEY)
  }

  return { token, user, isLoggedIn, login, refresh, updateAvatar, logout, clearLocal }
})
