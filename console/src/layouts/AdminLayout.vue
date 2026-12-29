<script setup>
import { computed, h, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useWindowSize } from '@vueuse/core'
import {
  NBreadcrumb,
  NBreadcrumbItem,
  NButton,
  NDrawer,
  NDrawerContent,
  NDropdown,
  NIcon,
  NLayout,
  NLayoutContent,
  NLayoutHeader,
  NLayoutSider,
  NMenu,
  NTooltip,
  useDialog,
  useMessage,
} from 'naive-ui'
import {
  ArchiveOutline,
  ChatbubbleEllipsesOutline,
  ChevronDownOutline,
  ChevronForwardOutline,
  DiceOutline,
  DocumentTextOutline,
  FolderOutline,
  GiftOutline,
  GridOutline,
  LinkOutline,
  LogoGithub,
  LogOutOutline,
  MenuOutline,
  MoonOutline,
  OpenOutline,
  PawOutline,
  PeopleCircleOutline,
  PeopleOutline,
  PersonCircleOutline,
  PricetagsOutline,
  ReceiptOutline,
  ShieldOutline,
  SettingsOutline,
  SunnyOutline,
  TrophyOutline,
} from '@vicons/ionicons5'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'
import { useContentStore } from '@/stores/content'
import UserAvatar from '@/components/UserAvatar.vue'
import { frontendUrl } from '@/config/site'

const route = useRoute()
const router = useRouter()
const app = useAppStore()
const auth = useAuthStore()
const content = useContentStore()
const dialog = useDialog()
const message = useMessage()
const { width } = useWindowSize()

const isMobile = computed(() => width.value < 900)
const drawerVisible = ref(false)

const renderIcon = (icon) => () => h(NIcon, null, { default: () => h(icon) })

const MENU_GROUPS = [
  {
    type: 'group',
    label: '内容管理',
    key: 'content',
    children: [
      { label: '文章管理', key: '/articles', icon: renderIcon(DocumentTextOutline) },
      { label: '分类管理', key: '/categories', icon: renderIcon(FolderOutline) },
      { label: '标签管理', key: '/tags', icon: renderIcon(PricetagsOutline) },
      { label: '评论管理', key: '/comments', icon: renderIcon(ChatbubbleEllipsesOutline) },
      { label: '敏感词管理', key: '/sensitive-words', icon: renderIcon(ShieldOutline) },
      { label: '文件柜管理', key: '/cabinet', icon: renderIcon(ArchiveOutline) },
      { label: '友链管理', key: '/links', icon: renderIcon(LinkOutline) },
    ],
  },
  {
    type: 'group',
    label: '营销',
    key: 'marketing',
    children: [
      { label: '道具管理', key: '/goods', icon: renderIcon(GiftOutline) },
      { label: '奖池管理', key: '/pools', icon: renderIcon(DiceOutline) },
      { label: '等级管理', key: '/grades', icon: renderIcon(TrophyOutline) },
      { label: '关联管理', key: '/relations', icon: renderIcon(PeopleCircleOutline) },
      { label: '发奖记录', key: '/award-records', icon: renderIcon(ReceiptOutline) },
    ],
  },
  {
    type: 'group',
    label: '站点',
    key: 'site',
    children: [
      { label: '关于页面', key: '/about', icon: renderIcon(PersonCircleOutline) },
      { label: '站点设置', key: '/settings', icon: renderIcon(SettingsOutline) },
      { label: '看门狗设置', key: '/pet', icon: renderIcon(PawOutline) },
      { label: '用户管理', key: '/users', icon: renderIcon(PeopleOutline) },
      { label: '个人信息', key: '/profile', icon: renderIcon(PersonCircleOutline) },
    ],
  },
]

const GROUP_STATE_KEY = 'playway_console_menu_groups'

function readExpandedGroups() {
  try {
    const saved = JSON.parse(localStorage.getItem(GROUP_STATE_KEY) || '{}')
    return Object.fromEntries(MENU_GROUPS.map((group) => [group.key, saved[group.key] !== false]))
  } catch {
    return Object.fromEntries(MENU_GROUPS.map((group) => [group.key, true]))
  }
}

const expandedGroups = reactive(readExpandedGroups())

function toggleGroup(key) {
  expandedGroups[key] = !expandedGroups[key]
  localStorage.setItem(GROUP_STATE_KEY, JSON.stringify(expandedGroups))
}

function menuNodeProps(rawNode) {
  const group = !app.collapsed && MENU_GROUPS.find((item) => item.key === rawNode.key)
  return group ? { onClick: () => toggleGroup(group.key), style: 'cursor: pointer;' } : {}
}

const menuOptions = computed(() => [
  { label: '仪表盘', key: '/dashboard', icon: renderIcon(GridOutline) },
  ...MENU_GROUPS.map((group) => {
    const expanded = app.collapsed || expandedGroups[group.key]
    return {
      ...group,
      label: () => h('div', { class: 'group-toggle' }, [
        h('span', group.label),
        app.collapsed
          ? null
          : h(NIcon, {
              size: 14,
              class: 'group-arrow',
              component: expanded ? ChevronDownOutline : ChevronForwardOutline,
            }),
      ]),
      children: expanded ? group.children : [],
    }
  }),
])

const activeKey = computed(() => route.meta.activeKey || route.path)

const breadcrumbItems = computed(() => {
  const items = [{ label: '控制台' }]
  if (route.meta.group) items.push({ label: route.meta.group })
  items.push({ label: route.meta.title || '' })
  return items
})

// 顶栏：面包屑末级作为当前模块名
const currentTitle = computed(() => route.meta.title || '控制台')

/** 角色标识 -> 展示文案（与后端 UserRoleConstants 对齐） */
const ROLE_LABELS = {
  admin: '超级管理员',
  manager: '管理者',
  user: '普通用户',
}
const roleLabel = computed(() => ROLE_LABELS[auth.user?.role] || auth.user?.role || '管理员')

function handleMenuSelect(key) {
  if (key.startsWith('/')) {
    router.push(key)
    drawerVisible.value = false
  }
}

const userOptions = [
  { label: '账号信息', key: 'profile', icon: renderIcon(PersonCircleOutline) },
  { label: '退出登录', key: 'logout', icon: renderIcon(LogOutOutline) },
]

function handleUserSelect(key) {
  if (key === 'logout') {
    dialog.warning({
      title: '退出登录',
      content: '确定退出当前账号吗？',
      positiveText: '退出',
      negativeText: '取消',
      onPositiveClick: async () => {
        await auth.logout()
        message.success('已退出登录')
        router.replace('/login')
      },
    })
  } else if (key === 'profile') {
    router.push('/profile')
  }
}

function openFrontend() {
  // 前台地址由 config/site.js 按当前访问地址自动推导，无需配置
  window.open(frontendUrl('/'), '_blank', 'noopener')
}

onMounted(() => {
  auth.refresh().catch(() => {})
})

watch(
  () => route.fullPath,
  () => {
    drawerVisible.value = false
  },
)
</script>

<template>
  <n-layout has-sider class="admin-layout">
    <n-layout-sider
      v-if="!isMobile"
      collapse-mode="width"
      :collapsed="app.collapsed"
      :collapsed-width="72"
      :width="248"
      :native-scrollbar="false"
      class="admin-sider"
      @collapse="app.setCollapsed(true)"
      @expand="app.setCollapsed(false)"
    >
      <div class="brand" :class="{ collapsed: app.collapsed }">
        <div class="brand-mark"><img src="/img/logo.png" alt="Logo" /></div>
        <div v-if="!app.collapsed" class="brand-text">
          <strong>墨水记忆</strong>
          <span>CONTENT STUDIO</span>
        </div>
      </div>
      <div class="sider-divider"></div>
      <n-menu
        :value="activeKey"
        :options="menuOptions"
        :collapsed="app.collapsed"
        :collapsed-width="72"
        :collapsed-icon-size="21"
        :inverted="true"
        :node-props="menuNodeProps"
        @update:value="handleMenuSelect"
      />
      <div v-if="!app.collapsed" class="sider-status">
        <div class="status-head">
          <span class="status-dot"></span>
          <strong>站点运行中</strong>
        </div>
        <div class="status-row">
          <span>文章总数</span>
          <strong>{{ content.articles.length }}</strong>
        </div>
        <div class="status-row">
          <span>已发布</span>
          <strong>{{ content.publishedArticles.length }}</strong>
        </div>
        <div class="status-foot">墨水记忆 · v2.0</div>
      </div>
    </n-layout-sider>

    <n-layout :native-scrollbar="false" class="admin-body">
      <n-layout-header class="admin-header">
        <div class="header-left">
          <n-button quaternary circle class="icon-btn" @click="isMobile ? (drawerVisible = true) : app.setCollapsed(!app.collapsed)">
            <template #icon>
              <n-icon :component="MenuOutline" />
            </template>
          </n-button>
          <div class="header-title">
            <span class="header-title-main">{{ currentTitle }}</span>
            <n-breadcrumb class="breadcrumb">
              <n-breadcrumb-item v-for="item in breadcrumbItems" :key="item.label">
                {{ item.label }}
              </n-breadcrumb-item>
            </n-breadcrumb>
          </div>
        </div>
        <div class="header-right">
          <n-tooltip trigger="hover">
            <template #trigger>
              <a
                class="github-link"
                href="https://github.com/HEEKDragonOne/play-way-blog"
                target="_blank"
                rel="noopener noreferrer"
                title="开源仓库"
              >
                <n-icon :component="LogoGithub" />
              </a>
            </template>
            开源仓库
          </n-tooltip>
          <n-button quaternary size="small" class="frontend-btn" @click="openFrontend">
            <template #icon>
              <n-icon :component="OpenOutline" />
            </template>
            <span class="frontend-text">查看前台</span>
          </n-button>
          <span class="header-divider"></span>
          <n-tooltip trigger="hover">
            <template #trigger>
              <n-button quaternary circle class="icon-btn" @click="app.toggleDark()">
                <template #icon>
                  <n-icon :component="app.dark ? SunnyOutline : MoonOutline" />
                </template>
              </n-button>
            </template>
            {{ app.dark ? '切换浅色模式' : '切换深色模式' }}
          </n-tooltip>
          <n-dropdown :options="userOptions" trigger="click" @select="handleUserSelect">
            <div class="user-trigger">
              <UserAvatar :src="auth.user?.avatar" :name="auth.user?.name" :size="32" />
              <div class="user-meta">
                <strong>{{ auth.user?.name || '管理员' }}</strong>
                <span>{{ roleLabel }}<template v-if="auth.user?.grade?.levelName"> · {{ auth.user.grade.levelName }}</template></span>
              </div>
            </div>
          </n-dropdown>
        </div>
      </n-layout-header>

      <n-layout-content class="admin-content" :native-scrollbar="false" content-style="padding: 28px 32px;">
        <router-view v-slot="{ Component }">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
        <div class="content-footer">
          墨水记忆 · 让每一次记录都更从容
        </div>
      </n-layout-content>
    </n-layout>
  </n-layout>

  <n-drawer v-model:show="drawerVisible" placement="left" :width="248">
    <n-drawer-content :native-scrollbar="false" body-content-style="padding: 0; background: var(--sider-bg);">
      <div class="brand">
        <div class="brand-mark"><img src="/img/logo.png" alt="Logo" /></div>
        <div class="brand-text">
          <strong>墨水记忆</strong>
          <span>CONTENT STUDIO</span>
        </div>
      </div>
      <div class="sider-divider"></div>
      <n-menu
        :value="activeKey"
        :options="menuOptions"
        :inverted="true"
        :node-props="menuNodeProps"
        @update:value="handleMenuSelect"
      />
    </n-drawer-content>
  </n-drawer>
</template>

<style scoped>
.admin-layout {
  height: 100vh;
  background: var(--bg-app);
}

/* ============ 侧边栏 ============ */
.admin-sider {
  background: linear-gradient(175deg, var(--sider-bg-2) 0%, var(--sider-bg) 46%, var(--sider-bg) 100%);
  border-right: 1px solid rgba(255, 255, 255, 0.05) !important;
}

.admin-sider :deep(.n-layout-sider-scroll-container) {
  display: flex;
  flex-direction: column;
  min-height: 100%;
}

.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  height: 74px;
  padding: 0 20px;
  flex-shrink: 0;
  overflow: hidden;
}

.brand.collapsed {
  justify-content: center;
  padding: 0;
}

.brand-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 11px;
  background: var(--brand-gradient);
  color: #fff;
  font-size: 20px;
  font-weight: 700;
  flex-shrink: 0;
  box-shadow: 0 4px 14px rgba(48, 169, 222, 0.4);
  position: relative;
}

.brand-mark::after {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: inherit;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.28), transparent 55%);
}

.brand-mark img {
  width: 100%;
  height: 100%;
  border-radius: inherit;
  object-fit: cover;
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
  white-space: nowrap;
}

.brand-text strong {
  color: #fff;
  font-size: 17px;
  font-weight: 650;
  letter-spacing: 0.2px;
}

.brand-text span {
  color: rgba(255, 255, 255, 0.42);
  font-size: 9.5px;
  letter-spacing: 1.6px;
  font-weight: 600;
}

.sider-divider {
  height: 1px;
  margin: 0 20px 8px;
  background: rgba(255, 255, 255, 0.07);
  flex-shrink: 0;
}

.admin-sider :deep(.n-menu) {
  padding: 4px 10px;
}

/* 菜单项更饱满、圆角 */
.admin-sider :deep(.n-menu-item) {
  margin: 2px 0;
  border-radius: 8px;
}

.admin-sider :deep(.n-menu-item-content::before) {
  border-radius: 8px;
}

/* 分组标题（可点击收缩） */
.admin-sider :deep(.n-menu-group-title) {
  color: var(--sider-group-label) !important;
  font-size: 11px;
  letter-spacing: 1px;
  font-weight: 600;
  padding-top: 14px;
  padding-right: 8px;
}

:deep(.group-toggle) {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  width: 100%;
}

:deep(.group-arrow) {
  opacity: 0.65;
  flex-shrink: 0;
  transition: opacity 0.2s ease;
}

:deep(.n-menu-item-group-title:hover .group-arrow) {
  opacity: 1;
}

/* 底部站点状态卡 */
.sider-status {
  margin: auto 14px 16px;
  padding: 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.07);
  color: var(--sider-text);
}

.status-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  font-size: 12.5px;
}

.status-head strong {
  font-weight: 600;
  color: #fff;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #5cc9a7;
  box-shadow: 0 0 0 4px rgba(92, 201, 167, 0.16);
  animation: pulse 2.4s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { box-shadow: 0 0 0 4px rgba(92, 201, 167, 0.16); }
  50% { box-shadow: 0 0 0 7px rgba(92, 201, 167, 0.04); }
}

.status-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11.5px;
  padding: 3px 0;
  color: var(--sider-text-dim);
}

.status-row strong {
  color: var(--sider-text);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.status-foot {
  margin-top: 11px;
  padding-top: 10px;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
  font-size: 10px;
  color: var(--sider-text-dim);
}

/* ============ 主体 ============ */
.admin-body {
  height: 100vh;
  background: var(--bg-app);
}

.admin-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 68px;
  padding: 0 28px;
  background: var(--bg-surface);
  border-bottom: 1px solid var(--border);
  transition: background-color 0.25s ease, border-color 0.25s ease;
}

.header-left,
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.icon-btn {
  color: var(--text-2) !important;
}

.header-title {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.header-title-main {
  font-size: 15px;
  font-weight: 650;
  color: var(--text-1);
  line-height: 1.2;
}

.breadcrumb {
  margin-left: 0;
  font-size: 11px;
}

.frontend-btn {
  color: var(--text-2) !important;
}

.github-link {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 6px;
  color: var(--text-2);
  font-size: 18px;
  text-decoration: none;
  transition: color 0.2s ease, background-color 0.2s ease;
}
.github-link:hover {
  color: var(--text-1);
  background: var(--bg-soft, rgba(128, 128, 128, 0.12));
}

.header-divider {
  width: 1px;
  height: 22px;
  background: var(--border);
  margin: 0 2px;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 5px 8px 5px 5px;
  border-radius: 10px;
  transition: background-color 0.2s;
}

.user-trigger:hover {
  background: var(--bg-hover);
}

.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.user-meta strong {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-1);
}

.user-meta span {
  font-size: 10.5px;
  color: var(--text-3);
}

.admin-content {
  height: calc(100vh - 68px);
  background: var(--bg-app);
}

.content-footer {
  margin-top: 30px;
  padding: 14px 0 6px;
  text-align: center;
  font-size: 12px;
  color: var(--text-3);
  border-top: 1px solid var(--border);
}

@media (max-width: 768px) {
  .breadcrumb,
  .frontend-text,
  .user-meta,
  .header-title {
    display: none;
  }

  .admin-header {
    padding: 0 12px;
  }
}
</style>
