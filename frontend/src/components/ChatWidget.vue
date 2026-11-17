<template>
  <div v-if="visible" ref="dockRef" class="chat-dock" :style="dockStyle">
    <!-- 最小化后：右下角气泡，同样可以拖走 -->
    <button
      v-if="chat.minimized"
      class="dock-bubble"
      :class="{ dragging }"
      title="打开聊天（按住可拖动）"
      @pointerdown="startDrag"
      @dblclick="snapBack"
    >
      聊
      <span v-if="chat.unread > 0" class="dock-dot">{{ chat.unread > 99 ? '99+' : chat.unread }}</span>
    </button>

    <!-- 展开：悬浮聊天窗 -->
    <section v-else class="chat-win" :class="{ dragging }">
      <header
        class="win-hd"
        title="按住标题栏可拖动，双击回到右下角"
        @pointerdown="startDrag"
        @dblclick="snapBack"
      >
        <span class="win-avatar">{{ initial }}</span>
        <span class="win-main">
          <span class="win-name">
            {{ chat.peerName }}
            <span class="win-role">{{ chat.peerRoleText }}</span>
          </span>
          <span class="win-sub">直接问，通常很快就会回</span>
        </span>
        <button class="win-btn" title="最小化" @click="minimizeChat">−</button>
        <button class="win-btn" title="关闭" @click="closeChat">✕</button>
      </header>

      <div v-if="chat.productName" class="win-ctx">
        <span class="ctx-mark">货</span>
        <span class="ctx-name">{{ chat.productName }}</span>
        <span v-if="chat.productPrice !== null" class="ctx-price mono">
          ¥{{ Number(chat.productPrice).toFixed(2) }}/{{ chat.productUnit }}
        </span>
        <button v-if="chat.productId" class="ctx-link" @click="goProduct">查看</button>
      </div>

      <div ref="listRef" class="win-body">
        <p v-if="loading" class="win-hint">正在加载…</p>
        <p v-else-if="!messages.length" class="win-hint">
          还没有聊过，问问价格、库存或者发货时间吧
        </p>
        <div
          v-for="m in messages"
          :key="m.id"
          class="row"
          :class="{ mine: m.fromMe }"
        >
          <div class="bubble">{{ m.content }}</div>
          <span class="bubble-time">{{ m.timeText }}</span>
        </div>
      </div>

      <footer class="win-ft">
        <textarea
          v-model="draft"
          rows="2"
          maxlength="500"
          placeholder="想了解什么？Enter 发送"
          @keydown.enter.exact.prevent="send"
        ></textarea>
        <button class="send-btn" :disabled="sending || !draft.trim()" @click="send">
          {{ sending ? '发送中' : '发送' }}
        </button>
      </footer>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getThread, sendMessage } from '../api/message'
import {
  chat,
  closeChat,
  minimizeChat,
  refreshUnread,
  restoreChat,
  setChatPos,
  resetChatPos
} from '../utils/chat'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()

const messages = ref([])
const loading = ref(false)
const sending = ref(false)
const draft = ref('')
const listRef = ref(null)
const dockRef = ref(null)

/** 拖动相关：dragState 只在按住期间存在 */
const dragging = ref(false)
const narrow = ref(window.innerWidth <= 560)
let dragState = null

let timer = null

/** 消息中心页自带对话区，这里就不重复弹窗 */
const visible = computed(() => chat.open && route.path !== '/messages')
const initial = computed(() => (chat.peerName || '农').slice(0, 1))

/** 拖过就用记录的坐标，没拖过沿用 CSS 的右下角吸附；窄屏固定贴底铺开 */
const dockStyle = computed(() => {
  if (narrow.value || !chat.pos) return {}
  return { left: chat.pos.x + 'px', top: chat.pos.y + 'px', right: 'auto', bottom: 'auto' }
})

/** 离屏幕边缘至少留这么多，别拖到看不见的地方 */
const EDGE = 8

function clampPos(x, y, w, h) {
  const maxX = Math.max(EDGE, window.innerWidth - w - EDGE)
  const maxY = Math.max(EDGE, window.innerHeight - h - EDGE)
  return {
    x: Math.min(Math.max(EDGE, x), maxX),
    y: Math.min(Math.max(EDGE, y), maxY)
  }
}

/** 窗口大小、展开/收起发生变化后，把窗口重新拉回可视区域 */
function clampToViewport() {
  const el = dockRef.value
  if (!el || !chat.pos || narrow.value) return
  const rect = el.getBoundingClientRect()
  const next = clampPos(rect.left, rect.top, rect.width, rect.height)
  if (next.x !== chat.pos.x || next.y !== chat.pos.y) setChatPos(next.x, next.y)
}

function startDrag(e) {
  if (narrow.value || dragState) return
  if (e.button !== undefined && e.button !== 0) return
  // 标题栏上的最小化/关闭按钮不参与拖动
  if (e.target && e.target.closest && e.target.closest('.win-btn')) return

  const el = dockRef.value
  if (!el) return
  const rect = el.getBoundingClientRect()

  dragState = {
    startX: e.clientX,
    startY: e.clientY,
    left: rect.left,
    top: rect.top,
    width: rect.width,
    height: rect.height,
    moved: false,
    onBubble: !!e.currentTarget.classList.contains('dock-bubble')
  }

  window.addEventListener('pointermove', onDragMove)
  window.addEventListener('pointerup', endDrag)
  window.addEventListener('pointercancel', endDrag)
}

function onDragMove(e) {
  if (!dragState) return
  const dx = e.clientX - dragState.startX
  const dy = e.clientY - dragState.startY
  // 手指抖几像素不算拖动，避免点气泡时被误判
  if (!dragState.moved && Math.abs(dx) + Math.abs(dy) < 4) return

  if (!dragState.moved) {
    dragState.moved = true
    dragging.value = true
    document.body.style.userSelect = 'none'
  }

  const next = clampPos(
    dragState.left + dx,
    dragState.top + dy,
    dragState.width,
    dragState.height
  )
  // 拖动过程中只改内存，松手才写本地存储
  chat.pos = next
  e.preventDefault()
}

function endDrag() {
  window.removeEventListener('pointermove', onDragMove)
  window.removeEventListener('pointerup', endDrag)
  window.removeEventListener('pointercancel', endDrag)

  const state = dragState
  dragState = null
  dragging.value = false
  document.body.style.userSelect = ''

  if (!state) return
  if (state.moved) {
    if (chat.pos) setChatPos(chat.pos.x, chat.pos.y)
    return
  }
  // 气泡上没拖动就按点击处理
  if (state.onBubble) restoreChat()
}

/** 双击标题栏/气泡，回到默认的右下角 */
function snapBack() {
  resetChatPos()
}

function onResize() {
  narrow.value = window.innerWidth <= 560
  nextTick(clampToViewport)
}

function scrollBottom() {
  nextTick(() => {
    const el = listRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

async function loadThread(silent = false) {
  if (!chat.peerId) return
  if (!silent) loading.value = true
  try {
    const data = await getThread(chat.peerId, 1, 50)
    messages.value = Array.isArray(data.messages) ? data.messages : []
    if (data.readUpdated > 0) refreshUnread()
    scrollBottom()
  } catch (e) {
    if (!silent) toast(e.message, 'error')
  } finally {
    loading.value = false
  }
}

async function send() {
  const content = draft.value.trim()
  if (!content || sending.value || !chat.peerId) return
  sending.value = true
  try {
    const msg = await sendMessage(chat.peerId, content, chat.productId)
    messages.value.push(msg)
    draft.value = ''
    scrollBottom()
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    sending.value = false
  }
}

function goProduct() {
  if (chat.productId) router.push('/product/' + chat.productId)
}

watch(
  () => [chat.open, chat.peerId],
  ([open, peerId]) => {
    if (open && peerId) {
      draft.value = ''
      loadThread()
    }
  }
)

// 展开 / 收起后尺寸变了，重新夹一次，别让窗口一半在屏幕外
watch(
  () => [chat.open, chat.minimized],
  () => nextTick(clampToViewport)
)

onMounted(() => {
  window.addEventListener('resize', onResize)
  nextTick(clampToViewport)

  // 窗口开着时轮询新消息，最小化或关掉就停，避免无意义请求
  timer = setInterval(() => {
    if (chat.open && !chat.minimized && chat.peerId) loadThread(true)
  }, 5000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  window.removeEventListener('resize', onResize)
  if (dragState) endDrag()
})
</script>

<style scoped>
.chat-dock {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 300;
}

/* 最小化气泡 */
.dock-bubble {
  position: relative;
  width: 52px;
  height: 52px;
  font-size: 13px;
  color: #fff;
  background: var(--accent);
  border: none;
  border-radius: 50%;
  box-shadow: var(--shadow-lg);
  cursor: grab;
  touch-action: none;
}

.dock-bubble.dragging {
  cursor: grabbing;
  box-shadow: 0 14px 34px rgba(26, 23, 18, 0.26);
}

.dock-bubble:hover {
  opacity: 0.9;
}

.dock-dot {
  position: absolute;
  top: -3px;
  right: -3px;
  min-width: 18px;
  height: 18px;
  padding: 0 4px;
  font-size: 11px;
  line-height: 15px;
  color: #fff;
  background: var(--accent2);
  border: 1.5px solid var(--surface);
  border-radius: 9px;
}

/* 聊天窗 */
.chat-win {
  display: flex;
  flex-direction: column;
  width: 334px;
  height: 462px;
  overflow: hidden;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-lg);
}

.win-hd {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 10px 12px;
  background: #FFF8F3;
  border-bottom: 1px solid #F3DCCB;
  cursor: grab;
  user-select: none;
  touch-action: none;
}

.chat-win.dragging {
  box-shadow: 0 18px 46px rgba(26, 23, 18, 0.24);
}

.chat-win.dragging .win-hd {
  cursor: grabbing;
}

.win-avatar {
  flex: none;
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
  background: var(--accent2);
  border-radius: 50%;
}

.win-main {
  min-width: 0;
}

.win-name {
  display: block;
  font-size: 13px;
  font-weight: 700;
}

.win-role {
  margin-left: 4px;
  padding: 1px 5px;
  font-size: 10px;
  font-weight: 400;
  color: var(--accent3);
  background: #EAF3EC;
  border-radius: 3px;
}

.win-sub {
  display: block;
  margin-top: 1px;
  font-size: 11px;
  color: var(--ink3);
}

.win-btn {
  margin-left: auto;
  width: 22px;
  height: 22px;
  font-size: 13px;
  color: var(--ink3);
  background: transparent;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}

.win-btn + .win-btn {
  margin-left: 2px;
}

.win-btn:hover {
  color: var(--accent);
  background: #FFF4EF;
}

/* 商品上下文 */
.win-ctx {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 6px 12px;
  font-size: 11px;
  color: var(--ink2);
  background: #FFFDF8;
  border-bottom: 1px solid var(--border);
}

.ctx-mark {
  flex: none;
  width: 18px;
  height: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  color: var(--accent3);
  background: #EAF3EC;
  border-radius: 3px;
}

.ctx-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ctx-price {
  flex: none;
  color: var(--accent);
}

.ctx-link {
  flex: none;
  margin-left: auto;
  padding: 0;
  font-size: 11px;
  color: var(--accent);
  background: none;
  border: none;
  cursor: pointer;
}

.ctx-link:hover {
  text-decoration: underline;
}

/* 消息区 */
.win-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 9px;
  padding: 12px;
  overflow-y: auto;
  background: var(--bg);
}

/* 消息少时贴着输入框，多了自然向上滚 */
.win-body > *:first-child {
  margin-top: auto;
}

.win-hint {
  padding: 18px 8px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--ink3);
  text-align: center;
}

.row {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  max-width: 84%;
}

.row.mine {
  align-self: flex-end;
  align-items: flex-end;
}

.bubble {
  padding: 7px 10px;
  font-size: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
  background: var(--surface);
  border: 1px solid #EFEADF;
  border-radius: 9px;
}

.row.mine .bubble {
  color: #fff;
  background: var(--accent);
  border-color: var(--accent);
}

.bubble-time {
  margin-top: 3px;
  font-size: 10px;
  color: var(--ink3);
}

/* 输入区 */
.win-ft {
  display: flex;
  gap: 8px;
  align-items: flex-end;
  padding: 9px 10px;
  background: var(--surface);
  border-top: 1px solid var(--border);
}

.win-ft textarea {
  flex: 1;
  min-width: 0;
  padding: 7px 9px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--ink);
  background: #F5F2EB;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  outline: none;
  resize: none;
}

.win-ft textarea:focus {
  background: #fff;
  border-color: var(--accent);
}

.send-btn {
  flex: none;
  height: 34px;
  padding: 0 14px;
  font-size: 12px;
  color: #fff;
  background: var(--accent);
  border: none;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.send-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

@media (max-width: 560px) {
  .chat-dock {
    right: 12px;
    bottom: 12px;
    left: 12px;
  }

  .chat-win {
    width: 100%;
    height: 64vh;
  }
}
</style>
