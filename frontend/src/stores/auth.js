import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import {
  blogApi,
  getPortalToken,
  setPortalToken,
  clearPortalToken,
} from '@/api/blog'

/** 前台读者登录态 store */
export const useAuthStore = defineStore('auth', () => {
  const token = ref(getPortalToken())
  const user = ref(null)
  const config = ref({
    commentAnonymous: false,
    registerEnabled: true,
    cabinetEnabled: true,
    cabinetAnonymous: false,
  })
  const configLoaded = ref(false)
  const profileLoading = ref(false)

  const isLogin = computed(() => !!token.value)
  const needSetPassword = computed(() => !!user.value?.needSetPassword)
  const displayName = computed(() => user.value?.nickname || user.value?.email || '')

  /** 保存登录结果：写入 token 并缓存用户信息 */
  function applyLogin(vo) {
    token.value = vo.token || ''
    setPortalToken(vo.token || '')
    user.value = vo
  }

  /** 加载公开配置（幂等） */
  async function loadConfig(force = false) {
    if (configLoaded.value && !force) return config.value
    try {
      config.value = (await blogApi.portalConfig()) || config.value
      configLoaded.value = true
    } catch {
      // 配置加载失败时使用默认值（关闭匿名评论、开启注册）
    }
    return config.value
  }

  /** 刷新当前用户（token 存在但 user 未加载时调用） */
  async function fetchCurrent() {
    if (!token.value) return null
    profileLoading.value = true
    try {
      const vo = await blogApi.portalCurrent()
      user.value = vo
      return vo
    } catch {
      // token 失效：清理本地登录态
      reset()
      return null
    } finally {
      profileLoading.value = false
    }
  }

  async function login(payload) {
    const vo = await blogApi.portalLogin(payload)
    applyLogin(vo)
    return vo
  }

  async function logout() {
    try {
      if (token.value) await blogApi.portalLogout()
    } catch {
      // 退出接口失败也要清理本地状态
    } finally {
      reset()
    }
  }

  async function setPassword(payload) {
    await blogApi.portalSetPassword(payload)
    if (user.value) {
      user.value.needSetPassword = false
      user.value.passwordSet = true
    }
  }

  /** 修改用户名（昵称），成功后刷新服务端真实冷却倒计时 */
  async function updateNickname(nickname) {
    await blogApi.portalUpdateNickname(nickname)
    if (user.value) user.value.nickname = nickname
    // 冷却时长以后端配置为准，刷新 current 拿到真实剩余秒数，避免前端占位与后端不一致
    await fetchCurrent()
  }

  /** 上传并更新头像：成功后同步本地用户状态，避免刷新才显示 */
  async function updateAvatar(file) {
    const url = await blogApi.portalUploadAvatar(file)
    if (user.value) user.value.avatar = url
    return url
  }

  function reset() {
    token.value = ''
    user.value = null
    clearPortalToken()
  }

  return {
    token,
    user,
    config,
    configLoaded,
    profileLoading,
    isLogin,
    needSetPassword,
    displayName,
    loadConfig,
    fetchCurrent,
    login,
    logout,
    setPassword,
    updateNickname,
    updateAvatar,
    reset,
    applyLogin,
  }
})
