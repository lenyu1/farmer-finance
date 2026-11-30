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
          >
            <span class="conv-avatar">{{ (c.peerName || '用').slice(0, 1) }}</span>
            <span class="conv-main">
              <span class="conv-top">
                <span class="conv-name">{{ c.peerName }}</span>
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
                  <div class="bubble">{{ m.content }}</div>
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
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getThread, listConversations, sendMessage } from '../../api/message'
import { refreshUnread } from '../../utils/chat'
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

const filtered = computed(() => {
  const kw = keyword.value.trim()
  if (!kw) return conversations.value
  return conversations.value.filter(
    (c) =>
      (c.peerName || '').includes(kw) ||
      (c.lastContent || '').includes(kw) ||
      (c.productName || '').includes(kw)
  )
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
  padding: 8px 11px;
  font-size: 13px;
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
</style>
