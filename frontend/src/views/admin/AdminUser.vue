<template>
  <div class="admin-page">
    <AdminTabs active="user" :pending="pending" />

    <!-- 身份构成 -->
    <div class="widget role-widget">
      <div class="role-bar">
        <div
          v-for="r in roleList"
          :key="r.role"
          class="role-seg"
          :style="{ flex: r.count || 0.15, background: r.color }"
          :title="r.name + ' ' + r.count + ' 人'"
        ></div>
      </div>
      <div class="role-legend">
        <span v-for="r in roleList" :key="r.role" class="legend-item">
          <i :style="{ background: r.color }"></i>
          {{ r.name }} <b class="mono">{{ r.count }}</b>
        </span>
      </div>
    </div>

    <div class="toolbar">
      <div class="cats">
        <span
          v-for="c in ROLE_FILTERS"
          :key="c.value"
          class="cat"
          :class="{ active: activeRole === c.value }"
          @click="switchRole(c.value)"
        >
          {{ c.label }}
        </span>
      </div>
      <input
        v-model="keyword"
        class="search"
        type="search"
        placeholder="搜索昵称或手机号"
        @input="onKeyword"
      />
    </div>

    <div v-if="loading" class="widget">
      <p class="empty">正在加载…</p>
    </div>

    <div v-else-if="error" class="widget">
      <p class="empty">{{ error }}</p>
      <button class="btn retry" @click="load">重新加载</button>
    </div>

    <div v-else-if="!list.length" class="widget">
      <p class="empty">没有符合条件的用户</p>
    </div>

    <div v-else class="panel">
      <div class="table-head">
        <span>用户</span>
        <span>手机号</span>
        <span>身份</span>
        <span>注册时间</span>
        <span>状态</span>
        <span class="right">操作</span>
      </div>

      <div v-for="u in list" :key="u.id" class="table-row">
        <div class="user-cell">
          <span class="avatar" :style="avatarStyle(u.role)">{{ (u.name || '?').slice(0, 1) }}</span>
          <div class="user-text">
            <div class="user-name">{{ u.name }}</div>
            <div class="user-id mono">{{ u.id }}</div>
          </div>
        </div>

        <span class="mono phone">{{ maskPhone(u.phone) }}</span>

        <span>
          <span class="role-tag" :style="roleTagStyle(u.role)">{{ roleName(u.role) }}</span>
        </span>

        <span class="muted">{{ u.createdAt.slice(0, 10) }}</span>

        <span class="state" :class="u.status === 1 ? 'on' : 'off'">
          {{ u.status === 1 ? '正常' : '已禁用' }}
        </span>

        <span class="right">
          <button
            v-if="u.role !== 'ADMIN'"
            class="btn"
            :class="u.status === 1 ? 'danger-ghost' : 'ok-ghost'"
            :disabled="busyId === u.id"
            @click="toggle(u)"
          >
            {{ u.status === 1 ? '禁用' : '启用' }}
          </button>
          <span v-else class="muted">—</span>
        </span>
      </div>
    </div>

    <p class="foot-note">
      共 {{ list.length }} 位用户 · 管理员账号不允许禁用，也不能修改自己的状态
    </p>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import AdminTabs from '../../components/AdminTabs.vue'
import { getStats, listUsers, setUserStatus } from '../../api/admin'
import { roleName } from '../../utils/auth'
import { toast } from '../../utils/toast'

const ROLE_FILTERS = [
  { value: '', label: '全部' },
  { value: 'FARMER', label: '农户' },
  { value: 'INVESTOR', label: '投资方' },
  { value: 'FUNDER', label: '资金方' },
  { value: 'EXPERT', label: '农业专家' },
  { value: 'ADMIN', label: '管理员' }
]

const ROLE_COLOR = {
  FARMER: '#2D7A4F',
  INVESTOR: '#C8440A',
  FUNDER: '#E8A030',
  EXPERT: '#2D5D7A',
  ADMIN: '#888780'
}

const ROLE_TAG = {
  FARMER: { background: '#E7F1E9', color: '#2D7A4F' },
  INVESTOR: { background: '#FCEBEB', color: '#A32D2D' },
  FUNDER: { background: '#FAEEDA', color: '#854F0B' },
  EXPERT: { background: '#E6F1FB', color: '#185FA5' },
  ADMIN: { background: '#F1EFE8', color: '#5F5E5A' }
}

const list = ref([])
const roleCounts = ref({})
const pending = ref(0)
const activeRole = ref('')
const keyword = ref('')
const loading = ref(true)
const error = ref('')
const busyId = ref('')

const roleList = computed(() =>
  ROLE_FILTERS.filter((r) => r.value).map((r) => ({
    role: r.value,
    name: r.label,
    count: Number(roleCounts.value[r.value] || 0),
    color: ROLE_COLOR[r.value]
  }))
)

function roleTagStyle(role) {
  return ROLE_TAG[role] || ROLE_TAG.ADMIN
}

function avatarStyle(role) {
  const color = ROLE_COLOR[role] || '#888780'
  return { color, background: color + '1A' }
}

function maskPhone(phone) {
  if (!phone || phone.length < 7) return phone || ''
  return phone.slice(0, 3) + '****' + phone.slice(-4)
}

let searchTimer = null
function onKeyword() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(load, 300)
}

function switchRole(value) {
  activeRole.value = value
  load()
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await listUsers({ role: activeRole.value, keyword: keyword.value.trim() })
    list.value = data.list || []
    roleCounts.value = data.roleCounts || {}
  } catch (e) {
    error.value = e.message || '加载失败'
    list.value = []
  } finally {
    loading.value = false
  }
}

async function loadPending() {
  try {
    const data = await getStats()
    pending.value = data.pendingProduct || 0
  } catch (e) {
    /* 角标失败不影响页面 */
  }
}

async function toggle(u) {
  const next = u.status === 1 ? 0 : 1
  const hint = next === 0 ? '禁用后该账号无法登录，确定吗？' : '恢复该账号的登录权限？'
  if (!window.confirm('「' + u.name + '」' + hint)) return

  busyId.value = u.id
  try {
    const data = await setUserStatus(u.id, next)
    toast('「' + u.name + '」' + data.statusText, 'success')
    await load()
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    busyId.value = ''
  }
}

onMounted(() => {
  load()
  loadPending()
})
</script>

<style scoped>
.role-widget {
  margin-bottom: 14px;
  padding: 16px 18px;
}

.role-bar {
  display: flex;
  gap: 3px;
  height: 10px;
  border-radius: 5px;
  overflow: hidden;
  margin-bottom: 12px;
}

.role-seg {
  min-width: 4px;
}

.role-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--ink2);
}

.legend-item i {
  width: 8px;
  height: 8px;
  border-radius: 2px;
}

.legend-item b {
  font-weight: 700;
  color: var(--ink);
}

/* ---------- 筛选 ---------- */
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.cats {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.cat {
  padding: 5px 14px;
  border: 1.5px solid var(--border);
  border-radius: 20px;
  background: var(--surface);
  font-size: 12px;
  color: var(--ink2);
  cursor: pointer;
  transition: all 0.15s;
}

.cat:hover {
  border-color: var(--ink3);
}

.cat.active {
  background: var(--accent);
  border-color: var(--accent);
  color: #fff;
}

.search {
  flex: 1;
  min-width: 160px;
  padding: 8px 14px;
  border: 1.5px solid var(--border);
  border-radius: 20px;
  background: var(--surface);
  font-size: 13px;
  outline: none;
}

.search:focus {
  border-color: var(--accent);
}

/* ---------- 表格 ---------- */
.panel {
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  overflow: hidden;
}

.table-head,
.table-row {
  display: grid;
  grid-template-columns: 1.7fr 1.1fr 0.9fr 0.9fr 0.7fr 0.7fr;
  gap: 10px;
  align-items: center;
  padding: 11px 18px;
}

.table-head {
  font-size: 11px;
  color: var(--ink3);
  background: #FBF8F1;
  border-bottom: 1px solid #EFEAE0;
}

.table-row {
  font-size: 13px;
  border-bottom: 1px solid #F4F0E6;
}

.table-row:last-child {
  border-bottom: none;
}

.table-row:hover {
  background: #FBF8F1;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.avatar {
  width: 30px;
  height: 30px;
  flex-shrink: 0;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
}

.user-text {
  min-width: 0;
}

.user-name {
  font-weight: 700;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-id {
  font-size: 10px;
  color: var(--ink3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.phone {
  font-size: 12px;
  color: var(--ink2);
}

.role-tag {
  padding: 1px 8px;
  border-radius: 10px;
  font-size: 11px;
  white-space: nowrap;
}

.muted {
  font-size: 12px;
  color: var(--ink3);
}

.state {
  font-size: 12px;
}

.state.on {
  color: var(--accent3);
}

.state.off {
  color: #A32D2D;
}

.right {
  text-align: right;
}

.btn {
  padding: 5px 12px;
  border: 1.5px solid var(--border);
  border-radius: 8px;
  background: var(--surface);
  font-size: 12px;
  color: var(--ink2);
  cursor: pointer;
  transition: all 0.15s;
}

.btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn.danger-ghost:hover:not(:disabled) {
  border-color: #A32D2D;
  color: #A32D2D;
}

.btn.ok-ghost {
  border-color: var(--accent3);
  color: var(--accent3);
}

.btn.ok-ghost:hover:not(:disabled) {
  background: var(--accent3);
  color: #fff;
}

.btn.retry {
  margin-top: 10px;
}

.empty {
  padding: 26px 0;
  text-align: center;
  font-size: 13px;
  color: var(--ink3);
}

.foot-note {
  margin-top: 12px;
  font-size: 12px;
  color: var(--ink3);
  text-align: center;
}

@media (max-width: 860px) {
  .table-head {
    display: none;
  }

  .table-row {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    align-items: center;
  }

  .user-cell {
    width: 100%;
  }

  .toolbar {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
