<template>
  <div class="layout">
    <nav class="navbar">
      <span class="logo" @click="router.push('/')">融销通</span>

      <div class="nav-menu">
        <span
          v-for="menu in MENUS"
          :key="menu.key"
          class="nav-item"
          :class="{ active: isActive(menu) }"
          @click="handleClick(menu)"
        >
          {{ menuTitle(menu, role) }}
          <span v-if="menu.key === 'message' && chat.unread > 0" class="nav-badge">
            {{ chat.unread > 99 ? '99+' : chat.unread }}
          </span>
        </span>
      </div>

      <div class="nav-right">
        <div class="nav-user" title="进入我的主页" @click="goProfile">
          <div class="nav-avatar">{{ avatarText }}</div>
          <span class="nav-uname">{{ user ? user.name || user.phone : '未登录' }}</span>
          <span class="nav-role">{{ roleText }}</span>
        </div>
        <button class="nav-logout" @click="handleLogout">退出</button>
      </div>
    </nav>

    <main class="layout-body">
      <!-- 路由模式下由这里渲染页面，页面本身不用再套布局；旧页面仍可用默认插槽 -->
      <slot v-if="$slots.default" />
      <router-view v-else />
    </main>

    <!-- 全局悬浮聊天窗：详情页点「联系农户」后在这里展开，最小化成右下角气泡 -->
    <ChatWidget />
    <!-- 新消息弹窗：右上角提示，点一下就能直接回 -->
    <MessageNotice />
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MENUS, canAccess, menuPath, menuTitle, menuReady, allowText } from '../config/menu'
import { getUser, clearUser, roleName } from '../utils/auth'
import { chat, refreshUnread } from '../utils/chat'
import { toast } from '../utils/toast'
import ChatWidget from '../components/ChatWidget.vue'
import MessageNotice from '../components/MessageNotice.vue'

const route = useRoute()
const router = useRouter()

onMounted(() => {
  // 先拿一次角标；之后由新消息提醒的轮询（8 秒）顺带更新
  refreshUnread()
})

const user = computed(() => getUser())
const role = computed(() => (user.value ? user.value.role : ''))
const roleText = computed(() => (user.value ? roleName(user.value.role) : '访客'))
const avatarText = computed(() => {
  if (!user.value) return '?'
  const name = user.value.name || user.value.phone || ''
  return name.slice(0, 1) || '?'
})

/** 右上角头像/昵称进入「我的主页」（管理员进的是仅自己可见的私密主页） */
function goProfile() {
  if (!getUser()) {
    router.push('/login')
    return
  }
  router.push('/profile')
}

function isActive(menu) {
  const role = user.value && user.value.role
  if (!role || !canAccess(menu, role)) return false
  // 锚点菜单（如「货源」）永远不让它和首页抢高亮
  if (menu.scrollTo) return false
  const path = menuPath(menu, role)
  if (!path) return false
  if (path === '/') return route.path === '/'
  return route.path === path || route.path.startsWith(path + '/')
}

function handleClick(menu) {
  const current = getUser()
  if (!current) {
    router.push('/login')
    return
  }
  if (!canAccess(menu, current.role)) {
    toast(menu.denyText || ('该功能仅对' + allowText(menu) + '开放'), 'warn')
    return
  }
  const target = menuPath(menu, current.role)
  if (!target) {
    toast('当前身份没有可进入的「' + menu.title + '」页面', 'warn')
    return
  }
  if (!menuReady(menu, current.role)) {
    toast('「' + menuTitle(menu, current.role) + '」模块还在开发中', 'info')
    return
  }
  // 锚点菜单：回首页并滚到对应区块（货源 → 首页商品区）
  if (menu.scrollTo) {
    const scroll = () => {
      const el = document.getElementById(menu.scrollTo)
      if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
    }
    if (route.path !== '/') {
      router.push('/').then(() => {
        setTimeout(scroll, 120)
      })
    } else {
      scroll()
    }
    return
  }
  router.push(target)
}

function handleLogout() {
  clearUser()
  toast('已退出登录', 'success')
  router.push('/login')
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
  background: var(--bg);
}

.layout-body {
  max-width: 1100px;
  margin: 0 auto;
  padding: 0 32px 48px;
}

.nav-role {
  padding: 1px 7px;
  font-size: 11px;
  color: #fff;
  background: var(--accent2);
  border-radius: 3px;
}

/* 消息未读角标 */
.nav-badge {
  display: inline-block;
  min-width: 15px;
  height: 15px;
  padding: 0 4px;
  margin-left: 3px;
  font-size: 10px;
  font-weight: 400;
  line-height: 15px;
  color: #fff;
  text-align: center;
  background: var(--accent);
  border-radius: 8px;
  vertical-align: 1px;
}

@media (max-width: 860px) {
  .navbar {
    padding: 0 16px;
    gap: 10px;
    overflow-x: auto;
  }

  .nav-menu {
    overflow-x: auto;
  }

  .nav-user {
    display: none;
  }

  .layout-body {
    padding: 0 16px 32px;
  }
}
</style>
