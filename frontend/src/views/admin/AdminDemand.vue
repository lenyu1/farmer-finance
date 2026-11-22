<template>
  <div class="admin-page">
    <AdminTabs active="demand" :pending-demand="stats.pendingDemand" />

    <div class="stat-row">
      <button
        v-for="s in statCards"
        :key="s.value"
        class="stat"
        :class="{ active: activeStatus === s.value }"
        @click="switchStatus(s.value)"
      >
        <span class="stat-label">{{ s.label }}</span>
        <span class="stat-num" :class="s.cls">{{ s.count }}</span>
      </button>
    </div>

    <div class="toolbar">
      <input
        v-model="keyword"
        class="search"
        type="search"
        placeholder="搜索需求标题或发布人"
        @keyup.enter="load"
      />
      <button class="btn btn-ghost" @click="load">搜索</button>
    </div>

    <div v-if="loading" class="widget"><p class="empty">正在加载…</p></div>

    <div v-else-if="error" class="widget">
      <p class="empty">{{ error }}</p>
      <button class="btn retry" @click="load">重新加载</button>
    </div>

    <div v-else-if="!list.length" class="widget">
      <p class="empty">这个状态下暂时没有需求</p>
    </div>

    <div v-else class="panel">
      <article v-for="d in list" :key="d.id" class="row">
        <div class="row-info">
          <div class="row-title">
            <span class="row-name">{{ d.title }}</span>
            <span class="tag" :class="auditTagClass(d.auditStatus)">{{ auditText(d.auditStatus) }}</span>
          </div>
          <div class="row-meta">
            {{ d.publisherName }} · {{ d.category }} · 数量 {{ d.quantity }} {{ d.unit || '' }}
            <template v-if="d.expectPrice != null"> · 期望 ≤ ¥{{ Number(d.expectPrice).toFixed(2) }}</template>
            <template v-if="d.deadline"> · {{ d.deadline }} 前</template>
          </div>
          <div class="row-meta dim">{{ d.createdAt }}</div>

          <div v-if="expandedId === d.id" class="row-content">
            <div class="content-text">{{ d.content }}</div>
            <div v-if="d.auditStatus === 2 && d.auditRemark" class="remark">驳回原因：{{ d.auditRemark }}</div>
          </div>
        </div>

        <div class="row-ops">
          <button
            v-if="d.auditStatus !== 1"
            class="btn ok"
            :disabled="busyId === d.id"
            @click="approve(d)"
          >通过</button>
          <button
            v-if="d.auditStatus !== 2"
            class="btn"
            :disabled="busyId === d.id"
            @click="openReject(d)"
          >驳回</button>
          <button class="btn ghost" @click="toggleDetail(d)">{{ expandedId === d.id ? '收起' : '详情' }}</button>
        </div>
      </article>
    </div>

    <div v-if="rejecting" class="mask" @click.self="rejecting = null">
      <div class="dialog">
        <div class="dialog-head">
          <h3>驳回需求</h3>
        </div>
        <p class="dialog-sub">「{{ rejecting.title }}」</p>
        <textarea
          v-model="rejectRemark"
          class="textarea"
          maxlength="200"
          placeholder="请填写驳回原因，方便发布人修改后重新提交"
        ></textarea>
        <div class="dialog-ops">
          <button class="btn" @click="rejecting = null">取消</button>
          <button class="btn primary" :disabled="busyId === rejecting.id" @click="confirmReject">确认驳回</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import AdminTabs from '../../components/AdminTabs.vue'
import { toast } from '../../utils/toast'
import { getStats, listDemands, auditDemand } from '../../api/admin'

const activeStatus = ref(null)
const keyword = ref('')
const list = ref([])
const loading = ref(false)
const error = ref('')
const busyId = ref('')
const expandedId = ref('')
const rejecting = ref(null)
const rejectRemark = ref('')
const stats = ref({ pendingDemand: 0, passedDemand: 0, rejectedDemand: 0 })

const statCards = computed(() => [
  { label: '待审核', value: 0, count: stats.value.pendingDemand || 0, cls: 'wait' },
  { label: '已通过', value: 1, count: stats.value.passedDemand || 0, cls: 'done' },
  { label: '已驳回', value: 2, count: stats.value.rejectedDemand || 0, cls: 'fail' }
])

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [s, data] = await Promise.all([
      getStats(),
      listDemands({ auditStatus: activeStatus.value, keyword: keyword.value || undefined })
    ])
    stats.value = s || stats.value
    list.value = data || []
  } catch (e) {
    error.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function switchStatus(v) {
  activeStatus.value = v
  load()
}

async function approve(d) {
  busyId.value = d.id
  try {
    await auditDemand(d.id, { auditStatus: 1 })
    toast('已通过', 'success')
    load()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  } finally {
    busyId.value = ''
  }
}

function openReject(d) {
  rejecting.value = d
  rejectRemark.value = ''
}

async function confirmReject() {
  if (!rejectRemark.value.trim()) return toast('请填写驳回原因', 'warn')
  busyId.value = rejecting.value.id
  try {
    await auditDemand(rejecting.value.id, { auditStatus: 2, remark: rejectRemark.value.trim() })
    toast('已驳回', 'success')
    rejecting.value = null
    load()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  } finally {
    busyId.value = ''
  }
}

function toggleDetail(d) {
  expandedId.value = expandedId.value === d.id ? '' : d.id
}

function auditText(s) {
  return s === 1 ? '已通过' : s === 2 ? '已驳回' : '待审核'
}

function auditTagClass(s) {
  return s === 1 ? 'tag-done' : s === 2 ? 'tag-fail' : 'tag-wait'
}

onMounted(load)
</script>

<style scoped>
.admin-page {
  padding-bottom: 40px;
}

.stat-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-bottom: 16px;
}

.stat {
  padding: 14px;
  text-align: left;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  cursor: pointer;
}

.stat.active {
  border-color: var(--accent);
}

.stat-label {
  font-size: 12px;
  color: var(--ink3);
}

.stat-num {
  display: block;
  margin-top: 4px;
  font-size: 22px;
  font-weight: 700;
}

.stat-num.wait {
  color: #c76b00;
}

.stat-num.done {
  color: var(--accent3);
}

.stat-num.fail {
  color: #a32d2d;
}

.toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 14px;
}

.search {
  flex: 1;
  height: 38px;
  padding: 0 12px;
  font-size: 13px;
  color: var(--ink);
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  outline: none;
}

.panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.row {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 14px 16px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.row-info {
  flex: 1;
  min-width: 0;
}

.row-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.row-name {
  font-size: 14px;
  font-weight: 700;
}

.row-meta {
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink2);
}

.row-meta.dim {
  color: var(--ink3);
}

.row-content {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--border);
}

.content-text {
  font-size: 13px;
  line-height: 1.7;
  color: var(--ink2);
  white-space: pre-wrap;
}

.remark {
  margin-top: 8px;
  font-size: 12px;
  color: #a32d2d;
}

.row-ops {
  display: flex;
  gap: 8px;
  flex: none;
}

.row-ops .btn {
  height: 32px;
  padding: 0 14px;
  font-size: 12px;
}

.btn.ok {
  color: #fff;
  background: var(--accent3);
}

.btn.primary {
  color: #fff;
  background: var(--accent);
}

.btn.ghost {
  color: var(--ink2);
  background: transparent;
  border: 1.5px solid var(--border);
}

.mask {
  position: fixed;
  inset: 0;
  z-index: 200;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(26, 23, 18, 0.4);
}

.dialog {
  width: 420px;
  max-width: 90vw;
  padding: 20px;
  background: var(--surface);
  border-radius: var(--radius);
}

.dialog-head h3 {
  font-size: 16px;
  font-weight: 700;
}

.dialog-sub {
  margin-top: 6px;
  font-size: 13px;
  color: var(--ink2);
}

.textarea {
  width: 100%;
  min-height: 90px;
  margin-top: 12px;
  padding: 10px 12px;
  font-size: 13px;
  color: var(--ink);
  background: #f3f0e9;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  outline: none;
  resize: vertical;
}

.dialog-ops {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 14px;
}

.dialog-ops .btn {
  height: 34px;
  padding: 0 16px;
  font-size: 13px;
}

.retry {
  height: 34px;
}
</style>
