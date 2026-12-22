<script setup>
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  NAlert,
  NAvatar,
  NButton,
  NCard,
  NDataTable,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NModal,
  NSelect,
  NSpace,
  NTag,
  NText,
  NTooltip,
  useDialog,
  useMessage,
} from 'naive-ui'
import {
  AddOutline,
  SearchOutline,
} from '@vicons/ionicons5'
import PageHeader from '@/components/PageHeader.vue'
import ImageUpload from '@/components/ImageUpload.vue'
import { blogApi, resolveImageUrl } from '@/api/blog'
import { useAuthStore } from '@/stores/auth'

const message = useMessage()
const dialog = useDialog()
const auth = useAuthStore()

const loading = ref(false)
const users = ref([])
const keyword = ref('')
const roleFilter = ref(null)

/** 角色可选值（与后端 UserRoleConstants 对齐） */
const ROLE_ADMIN = 'admin'
const ROLE_MANAGER = 'manager'
const ROLE_USER = 'user'

/** 角色展示文案 */
const ROLE_LABELS = {
  [ROLE_ADMIN]: '超级管理员',
  [ROLE_MANAGER]: '管理者',
  [ROLE_USER]: '普通用户',
}

/** 角色筛选下拉（含"全部"） */
const ROLE_FILTER_OPTIONS = [
  { label: '全部角色', value: null },
  { label: '超级管理员', value: ROLE_ADMIN },
  { label: '管理者', value: ROLE_MANAGER },
  { label: '普通用户', value: ROLE_USER },
]

/** 新建/编辑时可选择的角色（不含内置 admin） */
const ROLE_EDIT_OPTIONS = [
  { label: '管理者（可登录后台）', value: ROLE_MANAGER },
  { label: '普通用户（仅前台）', value: ROLE_USER },
]

const filteredUsers = computed(() => {
  const text = keyword.value.trim().toLowerCase()
  return users.value.filter((user) => {
    // 角色筛选
    if (roleFilter.value && user.role !== roleFilter.value) return false
    if (!text) return true
    return (user.username || '').toLowerCase().includes(text) ||
      (user.nickname || '').toLowerCase().includes(text) ||
      (user.email || '').toLowerCase().includes(text) ||
      (user.phone || '').toLowerCase().includes(text) ||
      String(user.ltUuid || '').includes(text)
  })
})

async function loadUsers() {
  loading.value = true
  try {
    users.value = await blogApi.listUsers()
  } catch (error) {
    message.error(error.message)
  } finally {
    loading.value = false
  }
}

onMounted(loadUsers)

// ============ 新建 / 编辑 ============
const modalVisible = ref(false)
const saving = ref(false)
const isEdit = ref(false)
const editing = reactive({
  ltUuid: null,
  username: '',
  nickname: '',
  avatar: '',
  email: '',
  phone: '',
  role: ROLE_MANAGER,
  status: 1,
})

function openCreate() {
  isEdit.value = false
  Object.assign(editing, {
    ltUuid: null,
    username: '',
    nickname: '',
    avatar: '',
    email: '',
    phone: '',
    role: ROLE_MANAGER,
    status: 1,
  })
  modalVisible.value = true
}

function openEdit(row) {
  isEdit.value = true
  Object.assign(editing, {
    ltUuid: row.ltUuid,
    username: row.username,
    nickname: row.nickname || '',
    avatar: row.avatar || '',
    email: row.email || '',
    phone: row.phone || '',
    role: row.role || ROLE_MANAGER,
    status: row.status ?? 1,
  })
  modalVisible.value = true
}

async function saveUser() {
  if (!editing.username?.trim()) {
    message.warning('请输入登录账号')
    return
  }
  saving.value = true
  try {
    const payload = {
      username: editing.username.trim(),
      nickname: editing.nickname.trim(),
      avatar: editing.avatar || null,
      email: editing.email || null,
      phone: editing.phone || null,
      role: editing.role || ROLE_MANAGER,
      status: editing.status,
    }
    if (isEdit.value) {
      await blogApi.updateUser(editing.ltUuid, payload)
      message.success('用户已更新')
    } else {
      await blogApi.createUser(payload)
      message.success('用户已创建，请到列表重置密码后登录')
    }
    modalVisible.value = false
    await loadUsers()
  } catch (error) {
    message.error(error.message)
  } finally {
    saving.value = false
  }
}

// ============ 删除 / 启禁用 ============
function confirmDelete(row) {
  dialog.warning({
    title: '删除用户',
    content: `确定删除用户「${row.username}」吗？此操作不可恢复。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.deleteUser(row.ltUuid)
        message.success('用户已删除')
        await loadUsers()
      } catch (error) {
        message.error(error.message)
      }
    },
  })
}

async function toggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  try {
    await blogApi.updateUserStatus(row.ltUuid, next)
    message.success(next === 1 ? '已启用' : '已禁用')
    await loadUsers()
  } catch (error) {
    message.error(error.message)
  }
}

// ============ 重置密码 ============
const passwordModalVisible = ref(false)
const resetResult = ref({ username: '', password: '' })

function confirmReset(row) {
  dialog.warning({
    title: '重置密码',
    content: `确定重置「${row.username}」的密码吗？重置后旧密码立即失效。`,
    positiveText: '确定重置',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        const result = await blogApi.resetUserPassword(row.ltUuid)
        resetResult.value = { username: result.username, password: result.password }
        passwordModalVisible.value = true
        message.success('密码已重置')
      } catch (error) {
        message.error(error.message)
      }
    },
  })
}

function copyPassword() {
  navigator.clipboard?.writeText(resetResult.value.password)
    .then(() => message.success('已复制，请妥善保管'))
    .catch(() => message.warning('复制失败，请手动复制'))
}

// ============ 重置登录安全状态 ============
function confirmResetSecurity(row) {
  dialog.warning({
    title: '重置登录状态',
    content: `确定清除「${row.username}」的登录失败次数与锁定状态吗？清除后该账号可立即登录。`,
    positiveText: '确定重置',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await blogApi.resetUserLoginSecurity(row.ltUuid)
        message.success('登录状态已重置')
        await loadUsers()
      } catch (error) {
        message.error(error.message)
      }
    },
  })
}

/**
 * 操作按钮点击后主动移除焦点。
 * Naive UI 按钮点击后会保留 :focus 状态，弹框关闭后焦点仍停在按钮上，
 * 聚焦态阴影会让人误以为按钮"被选中"，因此点击时 blur 掉。
 */
function onActionClick(action) {
  return (e) => {
    e?.currentTarget?.blur?.()
    action()
  }
}

/**
 * 列表头像：首字母垫底 + 原生 img 覆盖，与编辑弹框 ImageUpload 使用同一套 resolveImageUrl。
 * 之前这里只给 NAvatar 传 src，在部分场景下图片加载失败会静默回退成首字母，看起来像“没有头像”。
 * 现在用固定尺寸容器把两者叠在一起：图片加载成功即覆盖首字母，失败则露出首字母，不会空白。
 */
function renderUserAvatar(row) {
  const initial = (row.username || 'U').slice(0, 1).toUpperCase()
  const src = row.avatar ? resolveImageUrl(row.avatar) : ''
  const children = [
    h(NAvatar, { round: true, size: 36 }, { default: () => initial }),
  ]
  if (src) {
    children.push(h('img', {
      src,
      alt: '',
      style: 'position:absolute;inset:0;width:36px;height:36px;border-radius:50%;object-fit:cover',
      onerror: (e) => { if (e?.target) e.target.style.display = 'none' },
    }))
  }
  return h('div', {
    style: 'position:relative;width:36px;height:36px;flex:none;border-radius:50%;overflow:hidden',
  }, children)
}

const columns = [
  {
    title: '用户',
    key: 'username',
    minWidth: 200,
    render: (row) =>
      h('div', { style: 'display:flex;align-items:center;gap:10px' }, [
        renderUserAvatar(row),
        h('div', null, [
          h('div', { class: 'table-title' }, row.username),
          h('div', { class: 'table-subtitle' }, row.nickname || '—'),
        ]),
      ]),
  },

  {
    title: '角色',
    key: 'role',
    minWidth: 100,
    render: (row) => {
      const type = row.role === ROLE_ADMIN ? 'error' : row.role === ROLE_MANAGER ? 'warning' : 'default'
      return h(NTag, { size: 'small', bordered: false, type }, {
        default: () => ROLE_LABELS[row.role] || row.role || ROLE_LABELS[ROLE_USER],
      })
    },
  },
  { title: '联系方式', key: 'contact', minWidth: 200, render: (row) => h('div', { class: 'table-subtitle' }, [row.email || '—', row.phone ? ` · ${row.phone}` : '']) },
  {
    title: '状态',
    key: 'status',
    minWidth: 80,
    render: (row) =>
      h(NTag, { size: 'small', bordered: false, type: row.status === 1 ? 'success' : 'error' }, {
        default: () => (row.status === 1 ? '启用' : '禁用'),
      }),
  },
  {
    title: '最后登录',
    key: 'lastLoginTime',
    minWidth: 180,
    render: (row) => h('div', { class: 'table-subtitle' }, [
      h('div', null, row.lastLoginTime || '从未登录'),
      h('div', { style: 'opacity:.75' }, row.lastLoginIp ? `IP：${row.lastLoginIp}` : '无登录 IP'),
    ]),
  },
  {
    title: '登录安全',
    key: 'loginSecurity',
    minWidth: 130,
    render: (row) => {
      const fail = row.loginFailCount ?? 0
      const locked = !!row.locked
      const remain = row.lockRemainingSeconds ?? 0
      const minutes = remain > 0 ? Math.ceil(remain / 60) : 0
      // 三态：锁定(红) > 有失败(橙) > 正常(绿)，单行圆点 + 文字，避免两个标签堆叠成横条
      const color = locked ? '#e88080' : fail > 0 ? '#f0a020' : '#63e2b7'
      const text = locked ? `锁定 ${minutes} 分钟` : fail > 0 ? `失败 ${fail} 次` : '正常'
      const detail = locked
        ? `账号已锁定，约 ${minutes} 分钟后自动解锁；累计失败 ${fail} 次`
        : fail > 0
          ? `累计失败 ${fail} 次，达到阈值将临时锁定账号`
          : '无失败记录，账号状态正常'
      return h(NTooltip, null, {
        trigger: () => h('div', { style: 'display:inline-flex;align-items:center;gap:7px;white-space:nowrap' }, [
          h('span', {
            style: `width:7px;height:7px;border-radius:50%;background:${color};box-shadow:0 0 0 3px ${color}22;flex:none`,
          }),
          h('span', { style: `color:${color};font-size:13px` }, text),
        ]),
        default: () => detail,
      })
    },
  },
  {
    title: '操作',
    key: 'actions',
    minWidth: 360,
    fixed: 'right',
    render: (row) => {
      const locked = row.manageable === false
      const tip = locked ? 'admin 为系统内置管理员，仅本人可在个人信息页修改资料，不可在此编辑/删除/禁用/重置密码' : ''
      const wrap = (node) => locked
        ? h(NTooltip, { trigger: 'hover' }, { trigger: () => node, default: () => tip })
        : node
      return h(NSpace, { size: 6 }, {
        default: () => [
          wrap(h(NButton, { size: 'tiny', quaternary: true, type: 'primary', disabled: locked, onClick: onActionClick(() => openEdit(row)) }, { default: () => '编辑' })),
          wrap(h(NButton, { size: 'tiny', quaternary: true, type: 'warning', disabled: locked, onClick: onActionClick(() => confirmReset(row)) }, { default: () => '重置密码' })),
          wrap(h(NButton, { size: 'tiny', quaternary: true, type: 'info', disabled: locked, onClick: onActionClick(() => confirmResetSecurity(row)) }, { default: () => '重置登录' })),
          wrap(h(NButton, { size: 'tiny', quaternary: true, type: row.status === 1 ? 'error' : 'success', disabled: locked, onClick: onActionClick(() => toggleStatus(row)) }, { default: () => (row.status === 1 ? '禁用' : '启用') })),
          wrap(h(NButton, { size: 'tiny', quaternary: true, type: 'error', disabled: locked, onClick: onActionClick(() => confirmDelete(row)) }, { default: () => '删除' })),
        ],
      })
    },
  },
]
</script>

<template>
  <div class="users-page">
    <PageHeader title="用户管理">
      <template #actions>
        <n-button type="primary" size="small" @click="openCreate">
          <template #icon><n-icon :component="AddOutline" /></template>
          新建用户
        </n-button>
      </template>
    </PageHeader>

    <n-card size="small">
      <div class="filter-bar">
        <n-input
          v-model:value="keyword"
          clearable
          placeholder="搜索账号、昵称、邮箱、手机号或用户 ID"
          style="width: 320px"
        >
          <template #prefix>
            <n-icon :component="SearchOutline" />
          </template>
        </n-input>
        <n-select
          v-model:value="roleFilter"
          :options="ROLE_FILTER_OPTIONS"
          placeholder="全部角色"
          clearable
          style="width: 150px"
        />
        <span class="result-count">共 {{ filteredUsers.length }} 个用户</span>
      </div>
      <n-data-table
        :columns="columns"
        :data="filteredUsers"
        :loading="loading"
        :bordered="false"
        :row-key="(row) => row.ltUuid"
      />
    </n-card>

    <!-- 新建 / 编辑 -->
    <n-modal
      v-model:show="modalVisible"
      preset="card"
      :title="isEdit ? '编辑用户' : '新建用户'"
      style="width: 520px; max-width: 92vw"
      :mask-closable="false"
    >
      <n-form label-placement="left" label-width="90">
        <n-form-item label="登录账号">
          <n-input v-model:value="editing.username" placeholder="登录账号（唯一，修改后需用新账号登录）" />
        </n-form-item>
        <n-form-item label="昵称">
          <n-input v-model:value="editing.nickname" placeholder="显示昵称" />
        </n-form-item>
        <n-form-item label="头像">
          <ImageUpload v-model="editing.avatar" shape="round" :width="72" :max-size-mb="5" />
        </n-form-item>
        <n-form-item label="邮箱">
          <n-input v-model:value="editing.email" placeholder="邮箱（可选）" />
        </n-form-item>
        <n-form-item label="手机号">
          <n-input v-model:value="editing.phone" placeholder="手机号（可选）" />
        </n-form-item>
        <n-form-item label="角色">
          <n-select v-model:value="editing.role" :options="ROLE_EDIT_OPTIONS" placeholder="选择角色" />
        </n-form-item>
        <n-form-item v-if="isEdit" label="状态">
          <n-button size="small" :type="editing.status === 1 ? 'success' : 'error'" @click="editing.status = editing.status === 1 ? 0 : 1">
            {{ editing.status === 1 ? '启用' : '禁用' }}
          </n-button>
        </n-form-item>
      </n-form>
      <template #footer>
        <n-space justify="end">
          <n-button size="small" @click="modalVisible = false">取消</n-button>
          <n-button size="small" type="primary" :loading="saving" @click="saveUser">保存</n-button>
        </n-space>
      </template>
    </n-modal>

    <!-- 重置密码结果 -->
    <n-modal v-model:show="passwordModalVisible" preset="card" title="新密码" style="width: 440px; max-width: 92vw">
      <n-alert type="warning" :show-icon="true" style="margin-bottom: 14px">
        该密码仅显示这一次，关闭后无法再次查看。请立即复制并妥善保管。
      </n-alert>
      <n-form label-placement="left" label-width="70">
        <n-form-item label="账号">
          <n-text>{{ resetResult.username }}</n-text>
        </n-form-item>
        <n-form-item label="新密码">
          <n-input :value="resetResult.password" readonly />
        </n-form-item>
      </n-form>
      <template #footer>
        <n-space justify="end">
          <n-button size="small" @click="passwordModalVisible = false">关闭</n-button>
          <n-button size="small" type="primary" @click="copyPassword">复制密码</n-button>
        </n-space>
      </template>
    </n-modal>
  </div>
</template>

<style scoped>
.users-page :deep(.filter-bar) {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}
.users-page :deep(.result-count) {
  margin-left: auto;
  font-size: 12px;
  color: var(--text-3);
}
.users-page :deep(.table-title) {
  font-weight: 500;
  color: var(--text-1);
}
.users-page :deep(.table-subtitle) {
  font-size: 12px;
  color: var(--text-3);
}
</style>
