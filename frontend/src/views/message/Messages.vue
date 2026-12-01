<template>
  <div class="msg-page">
    <div class="msg-card">
      <!-- 左：会话列表 -->
      <aside class="list-pane">
        <div class="list-hd">
          <span class="list-title">消息</span>
          <span v-if="totalUnread > 0" class="list-unread">{{ totalUnread }} 条未读</span>
        </div>

        <input v-model="keyword" class="list-search" placeholder="搜索农户或商品" />

        <div class="conv-list">
          <p v-if="loadingConv" class="empty">正在加载…</p>
          <p v-else-if="!filtered.length" class="empty">
            {{ keyword ? '没有匹配的会话' : '还没有会话，去货源大厅找农户聊聊' }}
          </p>
          <button
            v-for="c in filtered"
            :key="c.peerId"
            class="conv"
            :class="{ on: c.peerId === activeId }"
            @click="selectConv(c)"
            @contextmenu.prevent="openMenu($event, c)"
          >
            <span class="conv-avatar">{{ (c.peerName || '用').slice(0, 1) }}</span>
            <span class="conv-main">
              <span class="conv-top">
                <span class="conv-name">
                  <span v-if="isPinned(c.peerId)" class="pin-flag">置顶</span>
                  {{ c.peerName }}
                </span>
                <span class="conv-time">{{ c.lastTime }}</span>
              </span>
              <span class="conv-bottom">
                <span class="conv-last">{{ c.lastContent }}</span>
                <span v-if="c.unread > 0" class="conv-dot">{{ c.unread > 99 ? '99+' : c.unread }}</span>
              </span>
            </span>
          </button>
        </div>
      </aside>

      <!-- 右：对话区 -->
      <section class="chat-pane">
        <div v-if="!activeId" class="pane-empty">
          <div class="pane-mark">信</div>
          <p class="pane-tip">选择左侧会话开始聊天</p>
          <p class="pane-sub">在商品详情页点「联系农户」也能直接开聊</p>
        </div>

        <template v-else>
          <header class="pane-hd">
            <span
              class="pane-avatar"
              :class="{ linkable: canOpenPeer }"
              :title="canOpenPeer ? '查看对方主页' : ''"
              @click="goPeer"
            >{{ (peerName || '用').slice(0, 1) }}</span>
            <span class="pane-main">
              <span class="pane-name" :class="{ linkable: canOpenPeer }" @click="goPeer">
                {{ peerName }}
                <span class="pane-role">{{ peerRoleText }}</span>
              </span>
              <span class="pane-sub2">与 {{ peerName }} 的对话</span>
            </span>
          </header>

          <div v-if="contextProduct" class="pane-ctx">
            <span class="ctx-mark">货</span>
            正在咨询：{{ contextProduct.productName }}
            <button class="ctx-link" @click="goProduct(contextProduct.productId)">查看商品</button>
          </div>

          <div v-if="deleteMode" class="delete-mode-bar">
            <span>点击消息气泡右上角的 × 删除单条消息</span>
            <button class="delete-mode-exit" @click="exitDeleteMode">退出删除模式</button>
          </div>

          <div ref="bodyRef" class="pane-body">
            <!-- 消息少时贴着输入框，多了自然向上滚；margin-top:auto 兼顾两者 -->
            <div class="msg-flow">
              <button v-if="hasMore" class="more-btn" :disabled="loadingMore" @click="loadMore">
                {{ loadingMore ? '加载中…' : '查看更早的消息' }}
              </button>

              <p v-if="loadingThread" class="pane-hint">正在加载…</p>
              <p v-else-if="!messages.length" class="pane-hint">
                还没有聊过，问问价格、库存或者发货时间吧
              </p>

              <template v-for="(m, i) in messages" :key="m.id">
                <div v-if="i === 0 || messages[i - 1].dateText !== m.dateText" class="date-line">
                  {{ m.dateText }}
                </div>
                <div class="row" :class="{ mine: m.fromMe }">
                  <div class="bubble">
                    {{ m.content }}
                    <button
                      v-if="deleteMode"
                      class="bubble-del"
                      title="删除该条消息"
                      @click.stop="removeMessage(m)"
                    >×</button>
                  </div>
                  <span class="bubble-time">{{ m.timeText }}</span>
                </div>
              </template>
            </div>
          </div>

          <footer class="pane-ft">
            <textarea
              v-model="draft"
              rows="2"
              maxlength="500"
              placeholder="输入消息，Enter 发送，Shift + Enter 换行"
              @keydown.enter.exact.prevent="send"
            ></textarea>
            <button class="send-btn" :disabled="sending || !draft.trim()" @click="send">
              {{ sending ? '发送中' : '发送' }}
            </button>
          </footer>
        </template>
      </section>
    </div>

    <!-- 右键菜单：置顶 / 删除（删除可展开二级） -->
    <teleport to="body">
      <div
        v-if="menu"
        class="ctx-menu"
        :style="{ left: menu.x + 'px', top: menu.y + 'px' }"
        @click.stop
      >
        <button class="ctx-item" @click="togglePin(menu.conv.peerId)">
          {{ isPinned(menu.conv.peerId) ? '取消置顶' : '置顶' }}
        </button>
        <button class="ctx-item danger" @click="toggleSubMenu">删除 ▸</button>

        <!-- 二级子菜单 -->
        <div v-if="subMenu" class="ctx-sub">
          <button class="ctx-item" @click="askDeleteThread(menu.conv)">删除整个会话</button>
          <button class="ctx-item" @click="enterDeleteMode(menu.conv)">删除单条消息</button>
        </div>
      </div>
    </teleport>

    <!-- 删除确认弹窗 -->
    <teleport to="body">
      <div v-if="deleteTarget" class="del-mask" @click.self="closeDelete">
        <div class="del-box">
          <div class="del-title">删除会话</div>
          <p class="del-text">
            确定删除与「{{ deleteTarget.peerName }}」的聊天记录吗？删除后仅你这边不可见，对方不受影响。
          </p>
          <div class="del-actions">
            <button class="del-btn cancel" :disabled="deleting" @click="closeDelete">取消</button>
            <button class="del-btn confirm" :disabled="deleting" @click="confirmDelete">
              {{ deleting ? '删除中…' : '确认删除' }}
            </button>
          </div>
        </div>
      </div>
    </teleport>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getThread, listConversations, sendMessage, deleteThread, deleteMessage } from '../../api/message'
import { refreshUnread } from '../../utils/chat'
import { getUser } from '../../utils/auth'
import { toast } from '../../utils/toast'

const route = useRoute()
const router = useRouter()

const conversations = ref([])
const totalUnread = ref(0)
const keyword = ref('')
const loadingConv = ref(true)

const activeId = ref('')
const peerName = ref('')
const peerRole = ref('')
const peerRoleText = ref('')
const messages = ref([])
const loadingThread = ref(false)
const loadingMore = ref(false)
const hasMore = ref(false)
const page = ref(1)
const draft = ref('')
const sending = ref(false)
const bodyRef = ref(null)

let timer = null

/* ---------- 会话置顶（localStorage，按用户隔离） ---------- */
const pinnedIds = ref(loadPinned())

function pinKey() {
  const u = getUser()
  return 'pinned_convs_' + (u && u.id ? u.id : 'anon')
}

function loadPinned() {
  try {
    return JSON.parse(localStorage.getItem(pinKey()) || '[]')
  } catch (e) {
    return []
  }
}

function savePinned() {
  localStorage.setItem(pinKey(), JSON.stringify(pinnedIds.value))
}

function isPinned(peerId) {
  return pinnedIds.value.includes(peerId)
}

function togglePin(peerId) {
  const i = pinnedIds.value.indexOf(peerId)
  if (i > -1) {
    pinnedIds.value.splice(i, 1)
    toast('已取消置顶')
  } else {
    pinnedIds.value.push(peerId)
    toast('已置顶')
  }
  savePinned()
}

/* ---------- 右键菜单 ---------- */
const menu = ref(null) // { x, y, conv } | null
const subMenu = ref(false) // 「删除」是否展开二级菜单

function openMenu(e, conv) {
  // 菜单宽度约 150，避免超出右侧
  const x = Math.min(e.clientX, window.innerWidth - 160)
  const y = Math.min(e.clientY, window.innerHeight - 120)
  menu.value = { x, y, conv }
  subMenu.value = false
}

function closeMenu() {
  menu.value = null
  subMenu.value = false
}

function toggleSubMenu() {
  subMenu.value = !subMenu.value
}

/* ---------- 删除会话（整个会话）确认弹窗 ---------- */
const deleteTarget = ref(null) // 待删除的会话对象
const deleting = ref(false)

function askDeleteThread(conv) {
  closeMenu()
  deleteTarget.value = conv
}

function closeDelete() {
  // 删除请求进行中不允许关闭，避免请求已发出、弹窗却被取消掉的状态错乱
  if (deleting.value) return
  deleteTarget.value = null
}

async function confirmDelete() {
  if (!deleteTarget.value || deleting.value) return
  // 先把 peerId 固定下来：请求期间即使弹窗状态变化，也不会读到 null
  const peerId = deleteTarget.value.peerId
  deleting.value = true
  try {
    await deleteThread(peerId)
    toast('已删除会话')
    // 如果删的是当前打开的会话，关闭对话区
    if (activeId.value === peerId) {
      activeId.value = ''
      messages.value = []
      peerName.value = ''
      peerRole.value = ''
      peerRoleText.value = ''
      deleteMode.value = false
    }
    // 同步移除置顶标记
    const pi = pinnedIds.value.indexOf(peerId)
    if (pi > -1) {
      pinnedIds.value.splice(pi, 1)
      savePinned()
    }
    deleting.value = false
    closeDelete()
    await loadConversations(true)
    refreshUnread()
  } catch (e) {
    toast(e.message, 'error')
    deleting.value = false
  }
}

/* ---------- 逐条删除模式 ---------- */
const deleteMode = ref(false) // 是否处于「逐条删除」模式

function enterDeleteMode(conv) {
  // 先打开该会话再进入逐条删除模式
  const menuConv = conv
  closeMenu()
  if (activeId.value !== menuConv.peerId) {
    selectConv(menuConv)
  }
  deleteMode.value = true
}

function exitDeleteMode() {
  deleteMode.value = false
}

async function removeMessage(m) {
  try {
    await deleteMessage(m.id)
    // 从本地列表移除该条
    const i = messages.value.findIndex((x) => x.id === m.id)
    if (i > -1) messages.value.splice(i, 1)
    toast('已删除该消息')
    refreshUnread()
  } catch (e) {
    toast(e.message, 'error')
  }
}

const filtered = computed(() => {
  const kw = keyword.value.trim()
  let list = conversations.value
  if (kw) {
    list = list.filter(
      (c) =>
        (c.peerName || '').includes(kw) ||
        (c.lastContent || '').includes(kw) ||
        (c.productName || '').includes(kw)
    )
  }
  // 置顶的排最前，置顶内部保持原有顺序（后端已按时间倒序）
  return [...list].sort((a, b) => {
    const pa = isPinned(a.peerId) ? 1 : 0
    const pb = isPinned(b.peerId) ? 1 : 0
    return pb - pa
  })
})

/** 最近一次提到过的商品，作为会话顶部的咨询上下文 */
const contextProduct = computed(() => {
  for (let i = messages.value.length - 1; i >= 0; i--) {
    const m = messages.value[i]
    if (m.productId && m.productName) return m
  }
  return null
})

function scrollBottom() {
  nextTick(() => {
    const el = bodyRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

async function loadConversations(silent = false) {
  if (!silent) loadingConv.value = true
  try {
    const data = await listConversations()
    conversations.value = Array.isArray(data.items) ? data.items : []
    totalUnread.value = data.totalUnread || 0
  } catch (e) {
    if (!silent) toast(e.message, 'error')
  } finally {
    loadingConv.value = false
  }
}

async function loadThread(p = 1, keepScroll = false) {
  if (!activeId.value) return
  if (p === 1) loadingThread.value = true
  try {
    const data = await getThread(activeId.value, p, 30)
    if (data.peer) {
      peerName.value = data.peer.name
      peerRole.value = data.peer.role || ''
      peerRoleText.value = data.peer.roleText
    }
    if (p === 1) {
      messages.value = Array.isArray(data.messages) ? data.messages : []
      scrollBottom()
    } else {
      messages.value = [...(data.messages || []), ...messages.value]
    }
    page.value = p
    hasMore.value = !!data.hasMore
    if (data.readUpdated > 0) {
      refreshUnread()
      loadConversations(true)
    }
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    loadingThread.value = false
  }
}

/** 对方是管理员时不提供主页入口（管理员主页不对外开放） */
const canOpenPeer = computed(() => !!activeId.value && peerRole.value !== 'ADMIN')

function goPeer() {
  if (!canOpenPeer.value) return
  router.push('/u/' + activeId.value)
}

function selectConv(conv) {
  if (conv.peerId === activeId.value) return
  activeId.value = conv.peerId
  peerName.value = conv.peerName
  peerRole.value = conv.peerRole || ''
  peerRoleText.value = conv.peerRoleText || '用户'
  messages.value = []
  hasMore.value = false
  draft.value = ''
  deleteMode.value = false
  loadThread(1)
}

function loadMore() {
  if (!hasMore.value || loadingMore.value) return
  loadingMore.value = true
  loadThread(page.value + 1, true).finally(() => {
    loadingMore.value = false
  })
}

async function send() {
  const content = draft.value.trim()
  if (!content || sending.value || !activeId.value) return
  sending.value = true
  try {
    const msg = await sendMessage(activeId.value, content, '')
    messages.value.push(msg)
    draft.value = ''
    scrollBottom()
    loadConversations(true)
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    sending.value = false
  }
}

function goProduct(id) {
  if (id) router.push('/product/' + id)
}

onMounted(async () => {
  // 点击空白处关闭右键菜单
  window.addEventListener('click', closeMenu)
  window.addEventListener('scroll', closeMenu, true)

  await loadConversations()
  const preset = route.query.peerId
  if (preset) {
    const hit = conversations.value.find((c) => c.peerId === preset)
    activeId.value = preset
    peerName.value = hit ? hit.peerName : '对方'
    peerRole.value = hit ? hit.peerRole || '' : ''
    peerRoleText.value = hit ? hit.peerRoleText : '用户'
    loadThread(1)
  }

  // 每 6 秒同步一次：当前会话拉新消息，会话列表刷新未读角标
  timer = setInterval(() => {
    if (activeId.value) {
      const last = messages.value.length ? messages.value[messages.value.length - 1].id : ''
      getThread(activeId.value, 1, 30)
        .then((data) => {
          const list = data.messages || []
          const newest = list.length ? list[list.length - 1].id : ''
          if (newest !== last) {
            messages.value = list
            hasMore.value = !!data.hasMore
            page.value = 1
            scrollBottom()
            if (data.readUpdated > 0) refreshUnread()
          }
        })
        .catch(() => {})
    }
    loadConversations(true)
  }, 6000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  window.removeEventListener('click', closeMenu)
  window.removeEventListener('scroll', closeMenu, true)
})
</script>

<style scoped>
.msg-page {
  padding-top: 22px;
}

.msg-card {
  display: grid;
  grid-template-columns: 246px 1fr;
  height: calc(100vh - 150px);
  min-height: 500px;
  overflow: hidden;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

/* 左栏 */
.list-pane {
  display: flex;
  flex-direction: column;
  min-width: 0;
  border-right: 1px solid var(--border);
}

.list-hd {
  display: flex;
  align-items: baseline;
  gap: 8px;
  padding: 14px 14px 10px;
}

.list-title {
  font-size: 14px;
  font-weight: 700;
}

.list-unread {
  font-size: 11px;
  color: var(--accent);
}

.list-search {
  margin: 0 12px 10px;
  padding: 7px 10px;
  font-size: 12px;
  color: var(--ink);
  background: #F5F2EB;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  outline: none;
}

.list-search:focus {
  background: #fff;
  border-color: var(--accent);
}

.conv-list {
  flex: 1;
  padding: 0 8px 10px;
  overflow-y: auto;
}

.conv {
  display: flex;
  gap: 9px;
  align-items: center;
  width: 100%;
  padding: 9px 8px;
  text-align: left;
  background: transparent;
  border: none;
  border-left: 2px solid transparent;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.conv:hover {
  background: #F7F3EA;
}

.conv.on {
  background: #FFF4EF;
  border-left-color: var(--accent);
}

.conv-avatar {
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

.conv-main {
  flex: 1;
  min-width: 0;
}

.conv-top,
.conv-bottom {
  display: flex;
  align-items: center;
  gap: 6px;
}

.conv-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  font-size: 13px;
  font-weight: 700;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.pin-flag {
  margin-right: 4px;
  padding: 0 4px;
  font-size: 9px;
  font-weight: 400;
  color: var(--accent);
  background: #FFF4EF;
  border: 1px solid #F0B17A;
  border-radius: 3px;
  vertical-align: 1px;
}

.conv-time {
  flex: none;
  font-size: 10px;
  color: var(--ink3);
}

.conv-last {
  flex: 1;
  min-width: 0;
  margin-top: 2px;
  overflow: hidden;
  font-size: 11px;
  color: var(--ink3);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.conv-dot {
  flex: none;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  font-size: 10px;
  line-height: 16px;
  color: #fff;
  text-align: center;
  background: var(--accent);
  border-radius: 8px;
}

/* 右栏 */
.chat-pane {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  overflow: hidden;
}

.pane-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

.pane-mark {
  width: 52px;
  height: 52px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 6px;
  font-size: 18px;
  font-weight: 700;
  color: var(--accent);
  background: #FFF4EF;
  border-radius: 50%;
}

.pane-tip {
  font-size: 14px;
  font-weight: 700;
}

.pane-sub {
  font-size: 12px;
  color: var(--ink3);
}

.pane-hd {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  border-bottom: 1px solid var(--border);
}

.pane-avatar {
  flex: none;
  width: 34px;
  height: 34px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
  color: #fff;
  background: var(--accent2);
  border-radius: 50%;
}

.pane-name {
  font-size: 14px;
  font-weight: 700;
}

.pane-avatar.linkable,
.pane-name.linkable {
  cursor: pointer;
}

.pane-name.linkable:hover {
  color: var(--accent);
}

.pane-role {
  margin-left: 5px;
  padding: 1px 6px;
  font-size: 10px;
  font-weight: 400;
  color: var(--accent3);
  background: #EAF3EC;
  border-radius: 3px;
}

.pane-sub2 {
  display: block;
  margin-top: 2px;
  font-size: 11px;
  color: var(--ink3);
}

.pane-ctx {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 16px;
  font-size: 11px;
  color: var(--ink2);
  background: #FFF8F3;
  border-bottom: 1px solid #F3DCCB;
}

.ctx-mark {
  flex: none;
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  color: var(--accent3);
  background: #EAF3EC;
  border-radius: 3px;
}

.ctx-link {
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

/* 逐条删除模式提示条 */
.delete-mode-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 16px;
  font-size: 12px;
  color: #B3372F;
  background: #FBE3E0;
  border-bottom: 1px solid #E5B9B5;
}

.delete-mode-exit {
  margin-left: auto;
  flex: none;
  padding: 4px 12px;
  font-size: 12px;
  color: #B3372F;
  background: #fff;
  border: 1px solid #E5B9B5;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.delete-mode-exit:hover {
  border-color: #B3372F;
}

.pane-body {
  flex: 1;
  /* 关键：不加 min-height:0，消息多了会把输入框顶出卡片（.msg-card 是 overflow:hidden） */
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 14px 18px;
  overflow-y: auto;
  background: var(--bg);
}

/* 内容少时靠下，多时正常滚动 */
.msg-flow {
  display: flex;
  flex-direction: column;
  gap: 9px;
  margin-top: auto;
}

.pane-hint {
  padding: 30px 10px;
  font-size: 12px;
  color: var(--ink3);
  text-align: center;
}

.more-btn {
  align-self: center;
  padding: 5px 12px;
  font-size: 11px;
  color: var(--ink2);
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 20px;
  cursor: pointer;
}

.more-btn:hover {
  color: var(--accent);
  border-color: var(--accent);
}

.date-line {
  align-self: center;
  padding: 2px 10px;
  font-size: 10px;
  color: var(--ink3);
  background: rgba(216, 210, 196, 0.28);
  border-radius: 10px;
}

.row {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  max-width: 66%;
}

.row.mine {
  align-self: flex-end;
  align-items: flex-end;
}

.bubble {
  position: relative;
  padding: 8px 11px;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
  background: var(--surface);
  border: 1px solid #EFEADF;
  border-radius: 9px;
}

.bubble-del {
  position: absolute;
  top: -7px;
  right: -7px;
  width: 18px;
  height: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  line-height: 1;
  color: #fff;
  background: #B3372F;
  border: none;
  border-radius: 50%;
  cursor: pointer;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.2);
}

.bubble-del:hover {
  background: #932B25;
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

.pane-ft {
  display: flex;
  gap: 9px;
  align-items: flex-end;
  padding: 10px 14px;
  border-top: 1px solid var(--border);
}

.pane-ft textarea {
  flex: 1;
  min-width: 0;
  padding: 8px 10px;
  font-size: 13px;
  line-height: 1.5;
  color: var(--ink);
  background: #F5F2EB;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  outline: none;
  resize: none;
}

.pane-ft textarea:focus {
  background: #fff;
  border-color: var(--accent);
}

.send-btn {
  flex: none;
  height: 38px;
  padding: 0 18px;
  font-size: 13px;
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

@media (max-width: 780px) {
  .msg-card {
    grid-template-columns: 1fr;
    height: auto;
  }

  .list-pane {
    border-right: none;
    border-bottom: 1px solid var(--border);
    max-height: 240px;
  }

  .chat-pane {
    height: 60vh;
  }

  .row {
    max-width: 84%;
  }
}

/* 右键菜单 */
.ctx-menu {
  position: fixed;
  z-index: 1100;
  min-width: 132px;
  padding: 5px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  box-shadow: var(--shadow-lg);
}

.ctx-item {
  display: block;
  width: 100%;
  padding: 8px 12px;
  font-size: 13px;
  text-align: left;
  color: var(--ink);
  background: transparent;
  border: none;
  border-radius: 5px;
  cursor: pointer;
}

.ctx-item:hover {
  background: #F7F3EA;
}

.ctx-item.danger {
  color: #B3372F;
}

.ctx-item.danger:hover {
  background: #FBE3E0;
}

/* 二级子菜单 */
.ctx-sub {
  margin-top: 3px;
  padding-top: 3px;
  border-top: 1px solid var(--border);
}

.ctx-sub .ctx-item {
  padding-left: 16px;
  color: var(--ink2);
}

/* 删除确认弹窗 */
.del-mask {
  position: fixed;
  inset: 0;
  z-index: 1200;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(30, 25, 20, 0.35);
}

.del-box {
  width: 340px;
  padding: 22px 24px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-lg);
}

.del-title {
  font-size: 16px;
  font-weight: 700;
}

.del-text {
  margin-top: 12px;
  font-size: 13px;
  color: var(--ink2);
  line-height: 1.6;
}

.del-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 18px;
}

.del-btn {
  height: 32px;
  padding: 0 18px;
  font-size: 13px;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.del-btn.cancel {
  color: var(--ink2);
  background: var(--surface);
  border: 1px solid var(--border);
}

.del-btn.cancel:hover {
  color: var(--accent);
  border-color: var(--accent);
}

.del-btn.cancel:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.del-btn.confirm {
  color: #fff;
  background: #B3372F;
  border: none;
  font-weight: 700;
}

.del-btn.confirm:hover {
  opacity: 0.9;
}

.del-btn.confirm:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
