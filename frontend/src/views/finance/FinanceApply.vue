<template>
  <div class="page">
    <div class="hd">
      <h1 class="title">融资申请</h1>
    </div>

    <!-- 申请入口 -->
    <div class="entry">
      <div class="entry-mark">融</div>
      <div class="entry-main">
        <div class="entry-title">申请一笔新的融资</div>
        <div class="entry-desc">填写金额、期限与用途，提交后由资金方审核放款</div>
      </div>
      <button class="btn btn-primary entry-btn" @click="goApply">去申请</button>
    </div>

    <!-- 统计卡：全部 / 审核中 / 已放款 / 已驳回 -->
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

    <!-- 搜索 -->
    <div class="toolbar">
      <input
        v-model="keyword"
        class="search"
        type="search"
        placeholder="搜索申请单号"
        @keyup.enter="load"
      />
      <button class="btn btn-ghost" @click="load">搜索</button>
    </div>

    <div class="list-head">
      <span class="list-title">我的融资申请</span>
      <span class="list-hint">当前筛选：{{ currentLabel }} · 共 {{ list.length }} 笔</span>
    </div>

    <div v-if="loading" class="widget"><p class="empty">正在加载…</p></div>

    <div v-else-if="error" class="widget">
      <p class="empty">{{ error }}</p>
      <button class="btn retry" @click="load">重新加载</button>
    </div>

    <div v-else-if="!list.length" class="widget">
      <p class="empty">暂无融资申请，点上方「去申请」发起第一笔融资吧</p>
    </div>

    <div v-else class="panel">
      <article v-for="a in list" :key="a.id" class="card">
        <div class="card-head">
          <span class="card-no">{{ a.applyNo }}</span>
          <span class="tag" :class="statusTagClass(a.auditStatus)">{{ statusText(a.auditStatus) }}</span>
          <span class="card-time">{{ a.createdAt }}</span>
        </div>

        <div class="card-meta">
          <b class="money">¥{{ Number(a.amount).toFixed(2) }}</b>
          · {{ a.termMonths }}个月 · {{ a.repayType }}
          <template v-if="a.bankName"> · 意向银行：{{ a.bankName }}</template>
        </div>

        <div class="progress">
          <span class="dot" :class="{ on: progressStep(a.auditStatus) >= 0 }"></span>
          <span class="line" :class="{ on: progressStep(a.auditStatus) >= 1 }"></span>
          <span class="dot" :class="{ on: progressStep(a.auditStatus) >= 1 }"></span>
          <span class="line" :class="{ on: progressStep(a.auditStatus) >= 2 }"></span>
          <span class="dot" :class="{ on: progressStep(a.auditStatus) >= 2 }"></span>
          <span class="line" :class="{ on: progressStep(a.auditStatus) >= 3 }"></span>
          <span class="dot" :class="{ on: progressStep(a.auditStatus) >= 3 }"></span>
        </div>
        <div class="progress-label">
          <span>提交</span><span>审核</span><span>放款</span><span>到账</span>
        </div>

        <div v-if="a.auditStatus === 2 && a.auditOpinion" class="reject-box">
          驳回原因：{{ a.auditOpinion }}
        </div>
        <button v-if="a.auditStatus === 2" class="resubmit" @click="resubmit(a)">修改后重新提交</button>
      </article>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { listMyFinance, getMyFinanceStats } from '../../api/finance'

const router = useRouter()

const activeStatus = ref(null)
const keyword = ref('')
const list = ref([])
const loading = ref(false)
const error = ref('')
const stats = ref({ total: 0, pending: 0, lent: 0, rejected: 0 })

const statCards = computed(() => [
  { label: '全部', value: null, count: stats.value.total || 0, cls: 'all' },
  { label: '审核中', value: 0, count: stats.value.pending || 0, cls: 'wait' },
  { label: '已放款', value: 3, count: stats.value.lent || 0, cls: 'blue' },
  { label: '已驳回', value: 2, count: stats.value.rejected || 0, cls: 'fail' }
])

const currentLabel = computed(() => {
  const m = { null: '全部', 0: '审核中', 3: '已放款', 2: '已驳回' }
  return m[String(activeStatus.value)] || '全部'
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [s, data] = await Promise.all([
      getMyFinanceStats(),
      listMyFinance({ auditStatus: activeStatus.value, keyword: keyword.value || undefined })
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

function goApply() {
  router.push('/finance/apply/new')
}

function resubmit(a) {
  router.push({ path: '/finance/apply/new', query: { refill: a.id } })
}

function statusText(s) {
  if (s === 1) return '审核中'
  if (s === 2) return '已驳回'
  if (s === 3) return '已放款'
  if (s === 4) return '已还清'
  return '审核中'
}

function statusTagClass(s) {
  if (s === 2) return 'tag-fail'
  if (s === 3) return 'tag-blue'
  return 'tag-wait'
}

/** 进度：提交→审核→放款→到账，映射到 0..3 步 */
function progressStep(s) {
  if (s === 3 || s === 4) return 3
  if (s === 2) return -1 // 驳回，进度条全灰
  if (s === 1) return 1
  return 0
}

onMounted(load)
</script>

<style scoped>
.page {
  padding-top: 22px;
}

.hd {
  margin-bottom: 16px;
}

.title {
  font-size: 22px;
  font-weight: 700;
}

.entry {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  margin-bottom: 16px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.entry-mark {
  flex: none;
  width: 42px;
  height: 42px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: 700;
  color: var(--accent);
  background: #fff4ef;
  border-radius: 10px;
}

.entry-main {
  flex: 1;
  min-width: 0;
}

.entry-title {
  font-size: 14px;
  font-weight: 700;
}

.entry-desc {
  margin-top: 3px;
  font-size: 12px;
  color: var(--ink3);
}

.entry-btn {
  flex: none;
  height: 38px;
  padding: 0 20px;
  font-size: 13px;
}

.stat-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  margin-bottom: 16px;
}

.stat {
  padding: 12px;
  text-align: left;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  cursor: pointer;
}

.stat.active {
  border-color: var(--accent);
  background: #fff4ef;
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

.stat-num.all {
  color: var(--ink);
}

.stat-num.wait {
  color: #c76b00;
}

.stat-num.blue {
  color: #185fa5;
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

.list-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.list-title {
  font-size: 13px;
  font-weight: 700;
}

.list-hint {
  font-size: 12px;
  color: var(--ink3);
}

.panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.card {
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  padding: 15px 16px;
}

.card-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.card-no {
  font-size: 14px;
  font-weight: 700;
}

.card-time {
  margin-left: auto;
  font-size: 11px;
  color: var(--ink3);
}

.card-meta {
  margin-top: 6px;
  font-size: 13px;
  color: var(--ink2);
}

.money {
  color: var(--accent);
}

.tag-blue {
  background: #e6f1fb;
  color: #185fa5;
}

.progress {
  display: flex;
  align-items: center;
  margin-top: 12px;
}

.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #d8d2c4;
}

.dot.on {
  background: var(--accent);
}

.line {
  flex: 1;
  height: 2px;
  background: #d8d2c4;
}

.line.on {
  background: var(--accent2);
}

.progress-label {
  display: flex;
  justify-content: space-between;
  margin-top: 5px;
  font-size: 11px;
  color: var(--ink3);
}

.reject-box {
  margin-top: 10px;
  padding: 8px 10px;
  font-size: 12px;
  color: #a32d2d;
  background: #fcebeb;
  border-radius: 6px;
}

.resubmit {
  margin-top: 10px;
  padding: 7px 16px;
  font-size: 12px;
  color: var(--accent);
  background: #fff4ef;
  border: 1px solid #f3d6c7;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.retry {
  height: 34px;
}
</style>
