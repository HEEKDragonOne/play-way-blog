<template>
  <nav
    id="navbar"
    class="navbar fixed-top navbar-expand-lg navbar-dark scrolling-navbar"
    :class="{
      'top-nav-collapse': scrolled || (menuOpen && isMobile) || forcedSolid,
      'navbar-col-show': forcedSolid || (menuOpen && !isMobile),
    }"
  >
    <div class="container">
      <router-link class="navbar-brand" to="/" @click="closeMenu">
        <strong>{{ site.title }}</strong>
      </router-link>

      <button
        id="navbar-toggler-btn"
        class="navbar-toggler"
        type="button"
        aria-label="Toggle navigation"
        @click="toggleMenu"
      >
        <div class="animated-icon" :class="{ open: menuOpen }">
          <span></span><span></span><span></span>
        </div>
      </button>

      <div
        id="navbarSupportedContent"
        class="collapse navbar-collapse"
        :class="{ show: menuOpen && !isMobile }"
      >
        <ul class="navbar-nav ml-auto text-center">
          <li v-for="item in menu" :key="item.key" class="nav-item">
            <a class="nav-link" :href="item.link" @click.prevent="go(item.link)">
              <i class="iconfont" :class="item.icon"></i>
              <span>{{ item.name }}</span>
            </a>
          </li>
          <li v-if="search.enable" class="nav-item" id="search-btn">
            <a class="nav-link" href="javascript:;" aria-label="Search" @click.prevent="openSearch">
              <i class="iconfont icon-search"></i>
            </a>
          </li>
          <li v-if="darkMode.enable" class="nav-item" id="color-toggle-btn">
            <a
              class="nav-link"
              href="javascript:;"
              :aria-label="theme.isDark ? '切换到浅色模式' : '切换到深色模式'"
              @click.prevent="theme.toggle()"
            >
              <i
                id="color-toggle-icon"
                class="iconfont"
                :class="theme.isDark ? 'icon-dark' : 'icon-light'"
              ></i>
            </a>
          </li>
          <li ref="userMenuRef" class="nav-item portal-auth-item">
            <template v-if="auth.isLogin">
              <a class="nav-link portal-user-trigger" href="javascript:;" @click.prevent="toggleUserMenu">
                <i class="iconfont icon-user-fill"></i>
                <span class="portal-user-name">{{ auth.displayName }}</span>
              </a>
              <div v-if="userMenuOpen" class="portal-user-menu">
                <div v-if="auth.user?.grade" class="portal-grade-summary">
                  <div class="portal-grade-line">
                    <span class="portal-grade-badge">{{ auth.user.grade.levelCode || `L${auth.user.grade.levelId}` }}</span>
                    <span>{{ auth.user.grade.levelName }}</span>
                  </div>
                  <div class="portal-grade-track">
                    <div class="portal-grade-fill" :style="{ width: `${auth.user.grade.progressPercent || 0}%` }"></div>
                  </div>
                  <div class="portal-grade-exp">经验 {{ Number(auth.user.grade.totalScore || 0).toLocaleString('zh-CN') }}</div>
                </div>
                <router-link to="/profile" @click="closeUserMenu">个人中心</router-link>
                <router-link to="/set-password" @click="closeUserMenu">修改密码</router-link>
                <a href="javascript:;" @click.prevent="doLogout">退出登录</a>
              </div>
            </template>
            <router-link v-else class="nav-link" to="/login">
              <i class="iconfont icon-user-fill"></i>
              <span>登录</span>
            </router-link>
          </li>
        </ul>
      </div>
    </div>
  </nav>

  <div id="mobile-grid-menu" class="d-lg-none" :class="{ show: menuOpen && isMobile }">
    <div class="mobile-grid-menu-inner">
      <div class="container">
        <div class="row">
          <div
            v-for="(item, index) in menu"
            :key="item.key"
            class="col-4 mobile-grid-cell"
            :style="{ animationDelay: `${index * 20}ms` }"
          >
            <a :href="item.link" @click.prevent="go(item.link)">
              <div class="mobile-grid-item">
                <i class="iconfont" :class="item.icon"></i>
                <span>{{ item.name }}</span>
              </div>
            </a>
          </div>
          <div
            v-if="search.enable"
            class="col-4 mobile-grid-cell"
            id="mobile-search-btn"
            :style="{ animationDelay: `${menu.length * 20}ms` }"
          >
            <a href="javascript:;" @click.prevent="openSearch">
              <div class="mobile-grid-item">
                <i class="iconfont icon-search"></i>
                <span>搜索</span>
              </div>
            </a>
          </div>
          <div
            v-if="darkMode.enable"
            class="col-4 mobile-grid-cell"
            id="mobile-color-toggle-btn"
            :data-label-light="'开灯'"
            :data-label-dark="'关灯'"
            :style="{ animationDelay: `${(menu.length + (search.enable ? 1 : 0)) * 20}ms` }"
            @click="theme.toggle()"
          >
            <a href="javascript:;">
              <div class="mobile-grid-item">
                <i
                  id="mobile-color-toggle-icon"
                  class="iconfont"
                  :class="theme.isDark ? 'icon-dark' : 'icon-light'"
                ></i>
                <span id="mobile-color-toggle-label">{{ theme.isDark ? '开灯' : '关灯' }}</span>
              </div>
            </a>
          </div>
          <div
            class="col-4 mobile-grid-cell"
            :style="{ animationDelay: `${(menu.length + (search.enable ? 1 : 0) + (darkMode.enable ? 1 : 0)) * 20}ms` }"
          >
            <router-link v-if="!auth.isLogin" to="/login" @click="closeMenu">
              <div class="mobile-grid-item">
                <i class="iconfont icon-user-fill"></i>
                <span>登录</span>
              </div>
            </router-link>
            <a v-else href="javascript:;" @click.prevent="go('/profile')">
              <div class="mobile-grid-item">
                <i class="iconfont icon-user-fill"></i>
                <span>我的</span>
              </div>
            </a>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { onClickOutside, useWindowScroll } from '@vueuse/core'
import { useMessage } from 'naive-ui'
import { menu, site, search, darkMode } from '@/config/site'
import { useThemeStore } from '@/stores/theme'
import { useUiStore } from '@/stores/ui'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const route = useRoute()
const theme = useThemeStore()
const ui = useUiStore()
const auth = useAuthStore()
const message = useMessage()
const { y } = useWindowScroll()

const menuOpen = ref(false)
const forcedSolid = ref(false)
const isMobile = ref(false)
const userMenuOpen = ref(false)
const userMenuRef = ref(null)

onClickOutside(userMenuRef, () => {
  userMenuOpen.value = false
})

const scrolled = computed(() => y.value > 50)

function updateViewport() {
  isMobile.value = window.innerWidth < 992
  if (!isMobile.value) {
    menuOpen.value = false
    document.body.classList.remove('mobile-menu-open')
  }
}

function toggleMenu() {
  if (isMobile.value) {
    menuOpen.value = !menuOpen.value
    document.body.classList.toggle('mobile-menu-open', menuOpen.value)
  } else {
    forcedSolid.value = !forcedSolid.value
  }
}

function closeMenu() {
  menuOpen.value = false
  document.body.classList.remove('mobile-menu-open')
}

function toggleUserMenu() {
  userMenuOpen.value = !userMenuOpen.value
}

function closeUserMenu() {
  userMenuOpen.value = false
  closeMenu()
}

async function doLogout() {
  closeUserMenu()
  await auth.logout()
  message.success('已退出登录')
  if (route.path === '/profile' || route.path === '/set-password') {
    router.replace('/')
  }
}

function go(link) {
  closeMenu()
  userMenuOpen.value = false
  if (link.startsWith('http')) {
    window.open(link, '_blank', 'noopener')
    return
  }
  if (route.path !== link) {
    router.push(link)
  } else {
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
}

function openSearch() {
  closeMenu()
  ui.openSearch()
}

watch(
  () => route.fullPath,
  () => {
    closeMenu()
    userMenuOpen.value = false
  },
)

onMounted(() => {
  updateViewport()
  window.addEventListener('resize', updateViewport)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', updateViewport)
  document.body.classList.remove('mobile-menu-open')
})
</script>

<style scoped>
.portal-auth-item {
  position: relative;
}
.portal-user-name {
  max-width: 90px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.portal-user-menu {
  position: absolute;
  top: 100%;
  right: 0;
  min-width: 132px;
  margin-top: 6px;
  padding: 6px 0;
  background: var(--board-bg-color, #fff);
  border: 1px solid var(--line-color, #e5e7eb);
  border-radius: 6px;
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.15);
  z-index: 1050;
}
.portal-user-menu a {
  display: block;
  padding: 8px 16px;
  color: var(--text-color, #333);
  text-decoration: none;
  font-size: 0.9rem;
}
.portal-user-menu a:hover {
  background: var(--link-hover-bg-color, rgba(0, 0, 0, 0.04));
}
.portal-grade-summary { padding: 8px 16px 10px; border-bottom: 1px solid var(--line-color, #e5e7eb); }
.portal-grade-line { display: flex; align-items: center; gap: 6px; font-size: 0.8rem; white-space: nowrap; }
.portal-grade-badge {
  padding: 1px 6px;
  border-radius: 999px;
  font-size: 0.68rem;
  color: #fff;
  background: var(--primary-color, #409eff);
}
.portal-grade-track {
  height: 4px;
  margin-top: 7px;
  border-radius: 999px;
  background: var(--line-color, #e5e7eb);
  overflow: hidden;
}
.portal-grade-fill { height: 100%; background: var(--primary-color, #409eff); }
.portal-grade-exp { margin-top: 5px; font-size: 0.72rem; opacity: 0.6; }
</style>

