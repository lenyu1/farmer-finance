<template>
  <div class="layout" :class="'theme-' + (role || 'guest').toLowerCase()">
    <!-- 纯装饰：田垄纹理 / 斜射阳光 / 田野波浪，均不拦截任何点击 -->
    <span class="bg-texture" aria-hidden="true"></span>
    <span class="field-deco" aria-hidden="true"></span>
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

/* 全屏淡纹理：斜射暖阳 + 极淡田垄水波，固定在视口、不拦截事件 */
.bg-texture {
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  opacity: 0.55;
  background-image:
    linear-gradient(118deg, transparent 28%, rgba(232, 160, 48, 0.06) 44%, transparent 61%),
    url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='160' height='90' viewBox='0 0 160 90'%3E%3Cpath d='M0 46 Q40 30 80 46 T160 46' fill='none' stroke='%232D7A4F' stroke-opacity='0.055' stroke-width='1'/%3E%3Cpath d='M0 70 Q40 56 80 70 T160 70' fill='none' stroke='%23C8440A' stroke-opacity='0.035' stroke-width='1'/%3E%3C/svg%3E");
  background-size: 100% 100%, 160px 90px;
}

/* 田园意象装饰层：固定在视口底部，低透明度、不拦截事件、不参与排版 */
.field-deco {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  height: 240px;
  z-index: 0;
  pointer-events: none;
  opacity: 0.5;
  background:
    url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='1440' height='240' viewBox='0 0 1440 240'%3E%3Cpath fill='%232D7A4F' fill-opacity='0.10' d='M0 150 Q180 110 360 150 T720 150 T1080 150 T1440 150 L1440 240 L0 240 Z'/%3E%3Cpath fill='%23C8440A' fill-opacity='0.06' d='M0 190 Q240 155 480 190 T960 190 T1440 190 L1440 240 L0 240 Z'/%3E%3C/svg%3E")
      no-repeat bottom center / 100% 100%,
    radial-gradient(ellipse 30% 70% at 90% 100%, rgba(232, 160, 48, 0.13), transparent 70%);
  animation: field-wave 24s ease-in-out infinite alternate;
}

/* 稻浪极慢起伏：只动 background-position，不产生滚动条、不影响排版 */
@keyframes field-wave {
  0% { background-position: center bottom, center bottom; }
  100% { background-position: -26px bottom, center bottom; }
}

/* 农户角色：田野意象更明显，呼应「助农」定位 */
.layout.theme-farmer .field-deco {
  opacity: 0.85;
}

.layout.theme-farmer .bg-texture {
  opacity: 0.9;
}

/* 导航栏顶部角色色带：身份切换时连导航栏一起呼应背景 */
.navbar::before {
  content: "";
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 2px;
  pointer-events: none;
}

.layout.theme-farmer .navbar::before {
  background: linear-gradient(90deg, #2D7A4F, #8CBF6A 55%, transparent);
}

.layout.theme-investor .navbar::before {
  background: linear-gradient(90deg, #C8440A, #E8A030 55%, transparent);
}

.layout.theme-funder .navbar::before {
  background: linear-gradient(90deg, #2D5D7A, #7FB0C8 55%, transparent);
}

.layout.theme-expert .navbar::before {
  background: linear-gradient(90deg, #2D7A6A, #7BC4A8 55%, transparent);
}

.layout.theme-admin .navbar::before {
  background: linear-gradient(90deg, #786991, #B6A8C8 55%, transparent);
}

/* 导航栏底色极淡融入角色色，保持内容清晰可读 */
.layout.theme-farmer .navbar {
  background: linear-gradient(180deg, rgba(45, 122, 79, 0.045), transparent 62%), var(--surface);
}

.layout.theme-investor .navbar {
  background: linear-gradient(180deg, rgba(200, 68, 10, 0.04), transparent 62%), var(--surface);
}

.layout.theme-funder .navbar {
  background: linear-gradient(180deg, rgba(45, 93, 122, 0.045), transparent 62%), var(--surface);
}

.layout.theme-expert .navbar {
  background: linear-gradient(180deg, rgba(45, 122, 106, 0.04), transparent 62%), var(--surface);
}

.layout.theme-admin .navbar {
  background: linear-gradient(180deg, rgba(120, 105, 145, 0.04), transparent 62%), var(--surface);
}

@media (prefers-reduced-motion: reduce) {
  .field-deco {
    animation: none;
  }
}

/* 内容层抬到装饰之上，保证可读性与点击 */
.layout-body {
  position: relative;
  z-index: 1;
}

/* 按角色切换的淡雅渐变背景：沿用注册页同一套角色色，
   仅作用于布局根节点，不覆盖任何页面内容。 */
.layout.theme-farmer {
  background:
    radial-gradient(ellipse 55% 38% at 6% 0%, rgba(45, 122, 79, 0.13) 0%, transparent 72%),
    linear-gradient(160deg, #F3F8ED 0%, #F5F2EB 50%, #FBF8F1 100%);
}

.layout.theme-investor {
  background:
    radial-gradient(ellipse 55% 38% at 6% 0%, rgba(200, 68, 10, 0.12) 0%, transparent 72%),
    linear-gradient(160deg, #FDF4E5 0%, #F7F1E7 50%, #FBF8F1 100%);
}

.layout.theme-funder {
  background:
    radial-gradient(ellipse 55% 38% at 6% 0%, rgba(45, 93, 122, 0.14) 0%, transparent 72%),
    linear-gradient(160deg, #EFF6F9 0%, #F3F2ED 50%, #FBF8F1 100%);
}

.layout.theme-expert {
  background:
    radial-gradient(ellipse 55% 38% at 6% 0%, rgba(45, 122, 106, 0.13) 0%, transparent 72%),
    linear-gradient(160deg, #EEF7F2 0%, #F3F3EC 50%, #FBF8F1 100%);
}

.layout.theme-admin {
  background:
    radial-gradient(ellipse 55% 38% at 6% 0%, rgba(120, 105, 145, 0.12) 0%, transparent 72%),
    linear-gradient(160deg, #F2F0F5 0%, #F5F2EE 50%, #FBF8F1 100%);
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
