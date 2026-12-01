<template>
  <div class="page">
    <header class="page-hd">
      <button class="back-btn" @click="goBack">← 返回</button>
      <h1 class="page-title">我的预约</h1>
    </header>

    <!-- Tab 切换：专家多一个「我收到的」 -->
    <div class="tab-bar">
      <span
        class="tab"
        :class="{ active: activeTab === 'sent' }"
        @click="switchTab('sent')"
      >
        我发起的
      </span>
      <span
        v-if="isExpert"
        class="tab"
        :class="{ active: activeTab === 'received' }"
        @click="switchTab('received')"
      >
        我收到的
      </span>
    </div>

    <!-- 状态筛选 -->
    <div class="status-bar">
      <span
        v-for="s in statusTabs"
        :key="s.value"
        class="status-chip"
        :class="{ active: statusFilter === s.value }"
        @click="statusFilter = s.value"
      >
        {{ s.label }}
      </span>
    </div>

    <!-- 列表 -->
    <div v-if="loading" class="list">
      <p class="empty">正在加载…</p>
    </div>
    <div v-else-if="!filtered.length" class="list">
      <p class="empty">
        {{ activeTab === 'sent' ? '你还没有预约，去约一位专家吧' : '还没有收到预约' }}
      </p>
      <button v-if="activeTab === 'sent'" class="go-btn" @click="$router.push('/appoints')">
        去预约专家
      </button>
    </div>
    <div v-else class="list">
      <article
        v-for="item in filtered"
        :key="item.id"
        class="card"
        :class="{ pending: item.status === 0 }"
      >
        <div class="card-hd">
          <span class="avatar">{{ initial(peerName(item)) }}</span>
          <div class="hd-main">
            <div class="name">
              {{ peerName(item) }}
              <span class="role">{{ peerRoleText(item) }}</span>
            </div>
            <div class="time">{{ item.appointTime }} · {{ item.duration }} 分钟</div>
          </div>
          <span class="status-tag" :class="statusClass(item.status)">
            {{ item.statusText }}
          </span>
        </div>

        <div class="card-topic">主题：{{ item.topic || '未填写' }}</div>
        <div v-if="activeTab === 'received'" class="card-sub">
          预约人：{{ item.userName }} · {{ item.userRoleText }}<span v-if="item.userLocation"> · {{ item.userLocation }}</span>
        </div>

        <div class="card-actions">
          <!-- 我发起的 -->
          <template v-if="activeTab === 'sent'">
            <button
              v-if="item.status === 0 || item.status === 1"
              class="act-btn ghost"
              @click="cancel(item)"
            >
              取消预约
            </button>
            <button
              class="act-btn primary"
              :disabled="!canChat(item)"
              @click="startChat(item)"
            >
              开始聊天
            </button>
          </template>

          <!-- 我收到的 -->
          <template v-else>
            <template v-if="item.status === 0">
              <button class="act-btn danger" @click="reject(item)">拒绝</button>
              <button class="act-btn primary" @click="confirm(item)">确认预约</button>
            </template>
            <template v-else-if="item.status === 1">
              <button class="act-btn ghost" @click="finish(item)">标记完成</button>
              <button
                class="act-btn primary"
                :disabled="!canChat(item)"
                @click="startChat(item)"
              >
                开始聊天
              </button>
            </template>
          </template>

          <!-- 删除预约记录 -->
          <button class="act-btn delete" @click="askDelete(item)">删除</button>
        </div>

        <div v-if="chatHint(item)" class="chat-hint">{{ chatHint(item) }}</div>
      </article>
    </div>

    <!-- 有预约记录时，列表最下方也提供「去预约专家」入口 -->
    <div v-if="!loading && filtered.length" class="list-foot">
      <button class="go-btn" @click="$router.push('/appoints')">去预约专家</button>
    </div>

    <!-- 删除确认弹窗 -->
    <div v-if="deleteTarget" class="modal-mask" @click.self="closeDelete">
      <div class="modal-box">
        <div class="modal-title">删除预约</div>
        <p class="modal-text">
          确定删除与「{{ peerName(deleteTarget) }}」的这条预约记录吗？
        </p>
        <div class="modal-actions">
          <button class="modal-btn cancel" @click="closeDelete">取消</button>
          <button class="modal-btn confirm" :disabled="deleting" @click="confirmDelete">
            {{ deleting ? '删除中…' : '确认删除' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getUser, roleName } from '../../utils/auth'
import { listMyAppoints, listReceivedAppoints, updateAppointStatus, deleteAppoint } from '../../api/appoint'
import { openChat } from '../../utils/chat'
import { toast } from '../../utils/toast'

const router = useRouter()
const route = useRoute()
const user = ref(getUser())
const isExpert = computed(() => user.value && user.value.role === 'EXPERT')

// 支持通过 query 指定初始 tab（如预约发起通知弹窗点击跳「我收到的」）
const activeTab = ref(route.query.tab === 'received' && isExpert.value ? 'received' : 'sent')
const statusFilter = ref(-1)

const sentList = ref([])
const receivedList = ref([])
const loading = ref(true)

const deleteTarget = ref(null)
const deleting = ref(false)

const statusTabs = computed(() => {
  const base = [
    { label: '全部', value: -1 },
    { label: '待确认', value: 0 },
    { label: '已确认', value: 1 }
  ]
  const tail =
    activeTab.value === 'received'
      ? [{ label: '已完成', value: 2 }]
      : []
  return base.concat(tail, [{ label: '已取消', value: 3 }])
})

const currentList = computed(() =>
  activeTab.value === 'sent' ? sentList.value : receivedList.value
)

const filtered = computed(() => {
  if (statusFilter.value === -1) return currentList.value
  return currentList.value.filter((i) => i.status === statusFilter.value)
})

function initial(name) {
  return (name || '用').slice(0, 1)
}

function peerName(item) {
  return activeTab.value === 'sent' ? item.expertName : item.userName
}

function peerRoleText(item) {
  return activeTab.value === 'sent' ? '农业专家' : item.userRoleText
}

function statusClass(status) {
  return {
    0: 'st-pending',
    1: 'st-confirmed',
    2: 'st-done',
    3: 'st-canceled'
  }[status] || 'st-pending'
}

/** 开始聊天的前置条件：已确认 + 时间到 + 未结束 */
function canChat(item) {
  if (item.status !== 1) return false
  const t = item.appointTimeRaw
  if (!t) return false
  // 未到预约时间不能聊
  if (new Date(t.replace(' ', 'T')).getTime() > Date.now()) return false
  // 已过结束时间也不能聊（后端也会拦截）
  if (item.endTimeRaw) {
    if (new Date(item.endTimeRaw.replace(' ', 'T')).getTime() <= Date.now()) return false
  }
  return true
}

function chatHint(item) {
  if (item.status === 0) return '待确认，聊天未开放'
  if (item.status === 1) {
    if (!item.appointTimeRaw) return ''
    const t = new Date(item.appointTimeRaw.replace(' ', 'T')).getTime()
    if (t > Date.now()) return '已确认，但未到时间'
    if (item.endTimeRaw && new Date(item.endTimeRaw.replace(' ', 'T')).getTime() <= Date.now()) {
      return '预约已结束，聊天已停止'
    }
  }
  if (item.status === 2) return '预约已完成，聊天已停止'
  return ''
}

function switchTab(tab) {
  activeTab.value = tab
  statusFilter.value = -1
}

function goBack() {
  router.push('/appoints')
}

async function load() {
  loading.value = true
  try {
    const mine = await listMyAppoints()
    sentList.value = Array.isArray(mine.items) ? mine.items : []
  } catch (e) {
    sentList.value = []
    toast(e.message, 'error')
  }
  if (isExpert.value) {
    try {
      const recv = await listReceivedAppoints()
      receivedList.value = Array.isArray(recv.items) ? recv.items : []
    } catch (e) {
      receivedList.value = []
    }
  }
  loading.value = false
}

async function doStatus(item, status, okMsg) {
  try {
    await updateAppointStatus(item.id, status)
    toast(okMsg, 'success')
    await load()
  } catch (e) {
    toast(e.message, 'error')
  }
}

function cancel(item) {
  doStatus(item, 3, '已取消预约')
}

function reject(item) {
  doStatus(item, 3, '已拒绝该预约')
}

function confirm(item) {
  doStatus(item, 1, '已确认预约')
}

function finish(item) {
  doStatus(item, 2, '已标记完成')
}

function askDelete(item) {
  deleteTarget.value = item
}

function closeDelete() {
  deleteTarget.value = null
  deleting.value = false
}

async function confirmDelete() {
  if (!deleteTarget.value || deleting.value) return
  deleting.value = true
  try {
    await deleteAppoint(deleteTarget.value.id)
    toast('已删除预约', 'success')
    closeDelete()
    await load()
  } catch (e) {
    toast(e.message, 'error')
    deleting.value = false
  }
}

function startChat(item) {
  if (activeTab.value === 'sent') {
    openChat({ id: item.expertId, name: item.expertName, roleText: '农业专家' })
  } else {
    openChat({
      id: item.userId,
      name: item.userName,
      roleText: item.userRoleText || roleName(item.userRole)
    })
  }
}

onMounted(load)
</script>

<style scoped>
.page {
  padding-top: 22px;
}

.page-hd {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.back-btn {
  flex: none;
  height: 32px;
  padding: 0 14px;
  font-size: 13px;
  color: var(--ink2);
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: all 0.16s;
}

.back-btn:hover {
  color: var(--accent);
  border-color: var(--accent);
}

.page-title {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.tab-bar {
  display: flex;
  gap: 6px;
  margin-bottom: 14px;
}

.tab {
  padding: 7px 18px;
  font-size: 13px;
  color: var(--ink2);
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: 18px;
  cursor: pointer;
  transition: all 0.16s;
}

.tab.active {
  color: #fff;
  background: var(--accent);
  border-color: var(--accent);
  font-weight: 700;
}

.status-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 16px;
}

.status-chip {
  padding: 5px 13px;
  font-size: 12px;
  color: var(--ink2);
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.16s;
  white-space: nowrap;
}

.status-chip:hover {
  background: var(--surface2);
}

.status-chip.active {
  background: var(--accent);
  color: #fff;
  font-weight: 700;
}

.list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  max-width: 720px;
}

.card {
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  padding: 16px 18px;
}

.card.pending {
  border-color: #F0B17A;
}

.card-hd {
  display: flex;
  align-items: center;
  gap: 11px;
}

.avatar {
  flex: none;
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
  color: #fff;
  background: var(--accent2);
  border-radius: 50%;
}

.hd-main {
  flex: 1;
  min-width: 0;
}

.name {
  font-size: 14px;
  font-weight: 700;
}

.role {
  margin-left: 5px;
  padding: 1px 6px;
  font-size: 10px;
  font-weight: 400;
  color: var(--accent3);
  background: #EAF3EC;
  border-radius: 3px;
}

.time {
  margin-top: 2px;
  font-size: 11px;
  color: var(--ink3);
}

.status-tag {
  flex: none;
  padding: 2px 9px;
  font-size: 11px;
  border-radius: 4px;
}

.st-pending {
  color: #B8590C;
  background: #FCE9DC;
}

.st-confirmed {
  color: #2D7A4F;
  background: #E8F1E3;
}

.st-done {
  color: var(--ink3);
  background: var(--surface2);
}

.st-canceled {
  color: #B3372F;
  background: #FBE3E0;
}

.card-topic {
  margin-top: 9px;
  font-size: 13px;
  color: var(--ink);
}

.card-sub {
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink2);
}

.card-actions {
  display: flex;
  justify-content: flex-end;
  gap: 9px;
  margin-top: 12px;
}

.act-btn {
  height: 30px;
  padding: 0 15px;
  font-size: 12px;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.act-btn.primary {
  color: #fff;
  background: var(--accent);
  border: none;
  font-weight: 700;
}

.act-btn.primary:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.act-btn.ghost {
  color: var(--ink2);
  background: var(--surface);
  border: 1px solid var(--border);
}

.act-btn.ghost:hover {
  color: var(--accent);
  border-color: var(--accent);
}

.act-btn.danger {
  color: #B3372F;
  background: #fff;
  border: 1px solid #E5B9B5;
}

.act-btn.danger:hover {
  border-color: #B3372F;
}

.act-btn.delete {
  color: var(--ink3);
  background: transparent;
  border: 1px solid transparent;
}

.act-btn.delete:hover {
  color: #B3372F;
  border-color: #E5B9B5;
  background: #FBE3E0;
}

.chat-hint {
  margin-top: 7px;
  font-size: 11px;
  color: var(--ink3);
  text-align: right;
}

.empty {
  padding: 30px 10px;
  font-size: 13px;
  color: var(--ink3);
  text-align: center;
}

.go-btn {
  display: block;
  padding: 8px 22px;
  margin: 12px auto 0;
  font-size: 13px;
  color: #fff;
  background: var(--accent);
  border: none;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.list-foot {
  display: flex;
  justify-content: center;
  margin-top: 18px;
  max-width: 720px;
}

.list-foot .go-btn {
  margin: 0;
}

/* 删除确认弹窗 */
.modal-mask {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(30, 25, 20, 0.35);
  display: flex;
  align-items: flex-start;
  justify-content: flex-start;
  padding: 80px 0 0 24px;
}

.modal-box {
  width: 320px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-lg);
  padding: 20px 22px;
  animation: modal-in 0.18s ease;
}

@keyframes modal-in {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.modal-title {
  font-size: 16px;
  font-weight: 700;
}

.modal-text {
  margin-top: 12px;
  font-size: 13px;
  color: var(--ink2);
  line-height: 1.6;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 18px;
}

.modal-btn {
  height: 32px;
  padding: 0 18px;
  font-size: 13px;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.modal-btn.cancel {
  color: var(--ink2);
  background: var(--surface);
  border: 1px solid var(--border);
}

.modal-btn.cancel:hover {
  color: var(--accent);
  border-color: var(--accent);
}

.modal-btn.confirm {
  color: #fff;
  background: #B3372F;
  border: none;
  font-weight: 700;
}

.modal-btn.confirm:hover {
  opacity: 0.9;
}

.modal-btn.confirm:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

@media (max-width: 860px) {
  .modal-mask {
    padding: 80px 16px 0;
  }

  .modal-box {
    width: 100%;
  }
}
</style>
