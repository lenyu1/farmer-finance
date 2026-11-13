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
          {{ menu.title }}
        </span>
      </div>

      <div class="nav-right">
        <div class="nav-user">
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
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MENUS, canAccess, menuPath, allowText } from '../config/menu'
import { getUser, clearUser, roleName } from '../utils/auth'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()

const user = computed(() => getUser())
const roleText = computed(() => (user.value ? roleName(user.value.role) : '访客'))
const avatarText = computed(() => {
  if (!user.value) return '?'
  const name = user.value.name || user.value.phone || ''
  return name.slice(0, 1) || '?'
})

function isActive(menu) {
  const role = user.value && user.value.role
  const path = menuPath(menu, role)
  return route.path === path || (path !== '/' && route.path.startsWith(path + '/'))
}

function handleClick(menu) {
  const current = getUser()
  if (!current) {
    router.push('/login')
    return
  }
  if (!canAccess(menu, current.role)) {
    toast('该功能仅对' + allowText(menu) + '开放', 'warn')
    return
  }
  if (!menu.ready) {
    toast('「' + menu.title + '」模块还在开发中', 'info')
    return
  }
  router.push(menuPath(menu, current.role))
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
