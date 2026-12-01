<template>
  <div class="notice-dock">
    <TransitionGroup name="notice">
      <article
        v-for="n in list"
        :key="n.id"
        class="notice"
        role="button"
        tabindex="0"
        @click="openNotice(n)"
        @keydown.enter="openNotice(n)"
      >
        <span class="n-avatar">{{ n.initial }}</span>

        <div class="n-main">
          <div class="n-top">
            <span class="n-name">{{ n.peerName }}</span>
            <span class="n-role">{{ n.peerRoleText }}</span>
            <span class="n-time">{{ n.timeText }}</span>
          </div>
          <p class="n-content">{{ n.content }}</p>
          <p v-if="n.productName" class="n-product">
            <span class="n-mark">货</span>{{ n.productName }}
          </p>
        </div>

        <button class="n-close" title="关闭" @click.stop="dismiss(n.id)">✕</button>
      </article>
    </TransitionGroup>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getNotice } from '../api/message'
import { chat, openChat } from '../utils/chat'
import { getUser } from '../utils/auth'

/** 轮询间隔：够及时，又不至于把后端问烦 */
const POLL_MS = 8000
/** 同时最多堆几条，再多就挤了 */
const MAX_VISIBLE = 3
/** 一条提示停留多久自动消失（需求：10 秒） */
const STAY_MS = 10000

const route = useRoute()
const router = useRouter()

const list = ref([])
const cursorTime = ref('')
const cursorId = ref('')

const timers = new Map()
let timer = null

/** 消息中心页自己会滚出新消息；窗口正开着这个会话时消息也直接出现在窗里，都不用再弹。
 *  但预约通知（type=4/5）是独立提醒（去我的预约 / 开聊天框），不受此抑制，任何时候都要弹。 */
function suppressed(item) {
  if (item.type === 4 || item.type === 5) return false
  if (route.path === '/messages') return true
  return chat.open && !chat.minimized && chat.peerId === item.peerId
}

function dismiss(id) {
  const i = list.value.findIndex((n) => n.id === id)
  if (i > -1) list.value.splice(i, 1)
  const t = timers.get(id)
  if (t) {
    clearTimeout(t)
    timers.delete(id)
  }
}

function show(item) {
  if (suppressed(item) || list.value.some((n) => n.id === item.id)) return

  list.value.unshift({
    ...item,
    initial: (item.peerName || '农').slice(0, 1)
  })

  // 超出数量的从最旧开始丢掉
  while (list.value.length > MAX_VISIBLE) {
    const dropped = list.value[list.value.length - 1]
    dismiss(dropped.id)
  }

  timers.set(
    item.id,
    setTimeout(() => dismiss(item.id), STAY_MS)
  )
}

async function poll() {
  if (!getUser()) return
  try {
    const data = await getNotice(cursorTime.value || undefined, cursorId.value || undefined)
    if (!data) return

    // 游标往前推，下一轮从这里接着看
    if (data.cursorTime) cursorTime.value = data.cursorTime
    if (typeof data.cursorId === 'string') cursorId.value = data.cursorId
    if (typeof data.unread === 'number') chat.unread = data.unread

    const items = Array.isArray(data.items) ? data.items : []
    // 普通聊天消息：一条会话连发几条时只弹最后一条，免得刷屏；
    // 预约通知（type=4/5）：每条都要弹，多条堆叠展示，最新在最上面。
    const latest = new Map()
    const appointNotices = []
    items.forEach((m) => {
      if (m.type === 4 || m.type === 5) {
        appointNotices.push(m)
      } else {
        latest.set(m.peerId, m)
      }
    })
    latest.forEach(show)
    appointNotices.forEach(show)
  } catch (e) {
    /* 轮询失败不打扰用户，下一轮自己会重试 */
  }
}

function openNotice(n) {
  // type=4 预约发起通知：点击直接打开「我的预约」里的「我收到的」界面
  if (n.type === 4) {
    dismiss(n.id)
    router.push('/appoints/my?tab=received')
    return
  }
  // type=5 预约时间到通知：点击打开与预约人的悬浮聊天框（不进消息中心，这里也照常开聊天框）
  openChat(
    { id: n.peerId, name: n.peerName, roleText: n.peerRoleText },
    n.productId ? { id: n.productId, name: n.productName || '', price: null, unit: '' } : null
  )
  dismiss(n.id)
}

onMounted(() => {
  poll()
  timer = setInterval(poll, POLL_MS)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  timers.forEach((t) => clearTimeout(t))
  timers.clear()
})
</script>

<style scoped>
.notice-dock {
  position: fixed;
  top: 74px;
  right: 24px;
  z-index: 400;
  display: flex;
  flex-direction: column;
  gap: 9px;
  width: 302px;
  pointer-events: none;
}

.notice {
  display: flex;
  gap: 9px;
  padding: 11px 12px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-left: 3px solid var(--accent);
  border-radius: var(--radius);
  box-shadow: var(--shadow-lg);
  cursor: pointer;
  pointer-events: auto;
  transition: transform 0.15s, box-shadow 0.15s;
}

.notice:hover {
  transform: translateY(-1px);
  box-shadow: 0 10px 30px rgba(26, 23, 18, 0.18);
}

.n-avatar {
  flex: none;
  width: 30px;
  height: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
  background: var(--accent2);
  border-radius: 50%;
}

.n-main {
  flex: 1;
  min-width: 0;
}

.n-top {
  display: flex;
  align-items: center;
  gap: 5px;
}

.n-name {
  font-size: 12.5px;
  font-weight: 700;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.n-role {
  flex: none;
  padding: 1px 5px;
  font-size: 10px;
  color: var(--accent3);
  background: #EAF3EC;
  border-radius: 3px;
}

.n-time {
  flex: none;
  margin-left: auto;
  font-size: 10px;
  color: var(--ink3);
}

.n-content {
  margin-top: 3px;
  font-size: 12px;
  line-height: 1.55;
  color: var(--ink2);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  word-break: break-word;
}

.n-product {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-top: 5px;
  font-size: 11px;
  color: var(--ink3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.n-mark {
  flex: none;
  width: 16px;
  height: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 9px;
  color: var(--accent3);
  background: #EAF3EC;
  border-radius: 3px;
}

.n-close {
  flex: none;
  align-self: flex-start;
  width: 18px;
  height: 18px;
  margin-top: -2px;
  margin-right: -2px;
  font-size: 11px;
  line-height: 1;
  color: var(--ink3);
  background: transparent;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}

.n-close:hover {
  color: var(--accent);
  background: #FFF4EF;
}

/* 从右侧滑入 */
.notice-enter-active,
.notice-leave-active {
  transition: opacity 0.22s ease, transform 0.22s ease;
}

.notice-enter-from,
.notice-leave-to {
  opacity: 0;
  transform: translateX(22px);
}

.notice-leave-active {
  position: absolute;
  right: 0;
  left: 0;
}

@media (max-width: 560px) {
  .notice-dock {
    top: 66px;
    right: 12px;
    left: 12px;
    width: auto;
  }
}
</style>
