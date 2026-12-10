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

    <!-- 逾期警告：存在逾期时出现，点击只看逾期单 -->
    <div v-if="overdueInfo.count" class="overdue-banner" @click="showOverdue">
      <span class="ob-mark">!</span>
      <span class="ob-text">您有 {{ overdueInfo.count }} 笔融资已逾期，最长 {{ overdueInfo.days }} 天，请尽快还款</span>
      <span class="ob-link">查看 ›</span>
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

    <div v-else-if="!shownList.length" class="widget">
      <p class="empty">{{ overdueOnly ? '当前没有逾期的融资，感谢按时还款' : '暂无融资申请，点上方「去申请」发起第一笔融资吧' }}</p>
    </div>

    <div v-else class="panel">
      <article v-for="a in shownList" :key="a.id" class="card" @click="openDetail(a)">
        <div class="card-head">
          <span class="card-no">{{ a.applyNo }}</span>
          <span class="tag" :class="statusTagClass(a)">{{ statusText(a) }}</span>
          <span class="card-time">{{ a.createdAt }}</span>
        </div>

        <div class="card-meta">
          <b class="money">¥{{ Number(a.amount).toFixed(2) }}</b>
          · {{ a.termMonths }}个月 · {{ a.repayType }}
          <template v-if="a.bankName"> · 意向银行：{{ a.bankName }}</template>
        </div>

        <div v-if="a.auditStatus === 3 || a.auditStatus === 4" class="repay-meta">
          已还 ¥{{ money(a.repayAmount) }} / 剩余
          <b :class="{ danger: a.overdue }">¥{{ money(a.remainingAmount) }}</b>
          <span v-if="a.dueDate" class="due">· 应还日期 {{ a.dueDate }}</span>
          <span v-if="a.overdue" class="overdue-tip">· 已逾期 {{ a.overdueDays }} 天</span>
        </div>

        <FinanceProgress :status="a.auditStatus" :overdue="!!a.overdue" :overdue-days="a.overdueDays || 0" />

        <div v-if="a.auditStatus === 2 && a.auditOpinion" class="reject-box">
          驳回原因：{{ a.auditOpinion }}
        </div>
        <button v-if="a.auditStatus === 2" class="resubmit" @click.stop="resubmit(a)">修改后重新提交</button>
      </article>
    </div>

    <!-- 融资申请详情浮窗 -->
    <div v-if="active" class="mask" @click.self="active = null">
      <div class="dialog">
        <div class="dialog-hd">
          <div class="dialog-title">
            <span class="card-no">{{ active.applyNo }}</span>
            <span class="tag" :class="statusTagClass(active)">{{ statusText(active) }}</span>
          </div>
          <button class="dialog-x" @click="active = null">×</button>
        </div>

        <FinanceProgress
          v-if="active.auditStatus >= 3 || active.auditStatus === 2"
          :status="active.auditStatus"
          :overdue="!!active.overdue"
          :overdue-days="active.overdueDays || 0"
        />

        <div class="detail-rows">
          <div class="detail-row">
            <span class="k">申请金额</span>
            <span class="v money">¥{{ Number(active.amount).toFixed(2) }}</span>
          </div>
          <div v-if="active.approvedAmount" class="detail-row">
            <span class="k">放款金额</span>
            <span class="v money">¥{{ Number(active.approvedAmount).toFixed(2) }}</span>
          </div>
          <div v-if="active.dueDate" class="detail-row">
            <span class="k">应还日期</span>
            <span class="v" :class="{ danger: active.overdue }">
              {{ active.dueDate }}<template v-if="active.overdue"> · 已逾期 {{ active.overdueDays }} 天</template>
            </span>
          </div>
          <div v-if="active.auditStatus === 3 || active.auditStatus === 4" class="detail-row">
            <span class="k">已还 / 剩余</span>
            <span class="v">¥{{ money(active.repayAmount) }} / <b>¥{{ money(active.remainingAmount) }}</b></span>
          </div>
          <div v-if="active.settledAt" class="detail-row">
            <span class="k">结清时间</span>
            <span class="v">{{ active.settledAt }}</span>
          </div>
          <div class="detail-row">
            <span class="k">期限</span>
            <span class="v">{{ active.termMonths }} 个月</span>
          </div>
          <div class="detail-row">
            <span class="k">还款方式</span>
            <span class="v">{{ active.repayType }}</span>
          </div>
          <div v-if="active.bankName" class="detail-row">
            <span class="k">意向银行</span>
            <span class="v">{{ active.bankName }}</span>
          </div>
          <div v-if="active.purpose" class="detail-row">
            <span class="k">融资用途</span>
            <span class="v">{{ active.purpose }}</span>
          </div>
          <div class="detail-row">
            <span class="k">申请时间</span>
            <span class="v">{{ active.createdAt }}</span>
          </div>
          <div v-if="active.auditStatus === 2 && active.auditOpinion" class="detail-reject">
            驳回原因：{{ active.auditOpinion }}
          </div>
        </div>

        <div v-if="active.materials && active.materials.length" class="material-block">
          <div class="material-title">申请材料</div>
          <div class="material-links">
            <a v-for="m in active.materials" :key="m.id" :href="m.url" target="_blank" rel="noopener" class="m-link">
              <span class="m-file">{{ m.name }}</span>
              <span class="m-view">查看</span>
            </a>
          </div>
        </div>

        <div v-if="active.repays && active.repays.length" class="material-block">
          <div class="material-title">还款记录</div>
          <div class="repay-list">
            <div v-for="r in active.repays" :key="r.id" class="repay-item">
              <span class="ri-kind" :class="kindClass(r.repayKind)">{{ r.repayKindText }}</span>
              <span class="ri-amount">¥{{ money(r.amount) }}</span>
              <span class="ri-time">{{ r.paidAt }}</span>
            </div>
          </div>
        </div>

        <div v-if="active.auditStatus === 3" class="repay-bar">
          <div class="repay-amount">
            <span class="k">剩余应还</span>
            <b class="money">¥{{ money(active.remainingAmount) }}</b>
          </div>
          <div class="repay-ops">
            <button class="btn btn-ghost repay-btn" @click="active = null">关闭</button>
            <button class="btn btn-primary repay-btn" @click="goRepay(active)">还款</button>
          </div>
        </div>
        <div v-else-if="active.auditStatus === 4" class="repay-done">
          该笔融资已结清<template v-if="active.settledAt"> · {{ active.settledAt }}</template>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { listMyFinance, getMyFinanceStats, getMyFinanceDetail } from '../../api/finance'
import FinanceProgress from '../../components/FinanceProgress.vue'

const router = useRouter()

const activeStatus = ref(null)
const keyword = ref('')
const list = ref([])
const loading = ref(false)
const error = ref('')
const stats = ref({ total: 0, pending: 0, lent: 0, rejected: 0 })
const active = ref(null)
/** 只看逾期：点顶部横幅时打开，切换筛选自动复位 */
const overdueOnly = ref(false)

const shownList = computed(() => {
  if (!overdueOnly.value) return list.value
  return list.value.filter((a) => a.overdue)
})

const overdueInfo = computed(() => {
  const items = list.value.filter((a) => a.overdue)
  const days = items.reduce((max, a) => Math.max(max, Number(a.overdueDays) || 0), 0)
  return { count: items.length, days }
})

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
  overdueOnly.value = false
  load()
}

/** 顶部横幅：切到「已放款」并只看逾期单 */
function showOverdue() {
  activeStatus.value = 3
  overdueOnly.value = true
  load()
}

function goApply() {
  router.push('/finance/apply/new')
}

function resubmit(a) {
  router.push({ path: '/finance/apply/new', query: { refill: a.id } })
}

/** 去还款页：先关掉浮窗，避免返回时还停在弹窗上 */
function goRepay(a) {
  active.value = null
  router.push('/finance/repay/' + a.id)
}

async function openDetail(a) {
  active.value = a
  try {
    const d = await getMyFinanceDetail(a.id)
    if (d) active.value = d
  } catch (e) {
    // 材料加载失败不影响基本信息展示
  }
}

/** 状态文案：接受列表项或状态码，逾期优先显示「已逾期」 */
function statusText(item) {
  const s = typeof item === 'number' ? item : item && item.auditStatus
  if (typeof item === 'object' && item && item.overdue) return '已逾期'
  if (s === 1) return '审核中'
  if (s === 2) return '已驳回'
  if (s === 3) return '已放款'
  if (s === 4) return '已还清'
  return '审核中'
}

function statusTagClass(item) {
  const s = typeof item === 'number' ? item : item && item.auditStatus
  if (typeof item === 'object' && item && item.overdue) return 'tag-overdue'
  if (s === 2) return 'tag-fail'
  if (s === 3) return 'tag-blue'
  if (s === 4) return 'tag-done'
  return 'tag-wait'
}

/** 金额展示：空值补 0.00 */
function money(v) {
  return Number(v || 0).toFixed(2)
}

/** 还款明细标签：0提前/1按期/2逾期 */
function kindClass(kind) {
  if (kind === 0) return 'early'
  if (kind === 2) return 'overdue'
  return ''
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
  cursor: pointer;
  transition: border-color 0.15s;
}

.card:hover {
  border-color: var(--accent);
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

.mask {
  position: fixed;
  inset: 0;
  z-index: 200;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background: rgba(40, 30, 20, 0.38);
}

.dialog {
  width: 460px;
  max-width: 100%;
  max-height: 80vh;
  overflow-y: auto;
  padding: 18px 20px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-lg);
}

.dialog-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 16px;
}

.dialog-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.dialog-x {
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  font-size: 20px;
  line-height: 1;
  color: var(--ink3);
  background: transparent;
  border: none;
  border-radius: 50%;
  cursor: pointer;
}

.dialog-x:hover {
  color: var(--ink);
  background: var(--surface2);
}

.detail-rows {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.detail-row {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  font-size: 13px;
}

.detail-row .k {
  flex-shrink: 0;
  color: var(--ink3);
}

.detail-row .v {
  color: var(--ink);
  text-align: right;
  word-break: break-all;
}

.money {
  color: var(--accent);
  font-weight: 700;
}

.detail-reject {
  margin-top: 2px;
  padding: 9px 11px;
  font-size: 12px;
  color: #a32d2d;
  background: #fcebeb;
  border-radius: 6px;
}

.material-block {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed var(--border);
}

.material-title {
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 700;
}

.material-links {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.m-link {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 9px 12px;
  font-size: 13px;
  color: var(--ink);
  text-decoration: none;
  background: #f7f4ec;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  transition: border-color 0.15s;
}

.m-link:hover {
  border-color: var(--accent);
}

.m-file {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.m-view {
  flex-shrink: 0;
  color: var(--accent);
  font-size: 12px;
}

/* 浮窗底部还款区：只在「已放款」时出现 */
.repay-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid var(--border);
}

.repay-amount {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.repay-amount .k {
  font-size: 11px;
  color: var(--ink3);
}

.repay-amount b {
  font-size: 17px;
  color: var(--accent);
}

.repay-ops {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.repay-btn {
  height: 36px;
  padding: 0 16px;
  font-size: 13px;
}

.repay-done {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid var(--border);
  font-size: 12px;
  color: var(--accent3);
}

.tag-overdue {
  background: #FCEBEB;
  color: #A32D2D;
}

.overdue-banner {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
  padding: 10px 13px;
  background: #FCEBEB;
  border: 1px solid #F2C7C7;
  border-radius: var(--radius);
  cursor: pointer;
}

.ob-mark {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background: #E24B4A;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.ob-text {
  flex: 1;
  font-size: 12.5px;
  color: #A32D2D;
}

.ob-link {
  font-size: 12.5px;
  color: #A32D2D;
  white-space: nowrap;
}

.repay-meta {
  margin-top: -4px;
  font-size: 12px;
  color: var(--ink2);
}

.repay-meta .due {
  color: var(--ink3);
}

.repay-meta .overdue-tip {
  color: #A32D2D;
}

.danger {
  color: #A32D2D;
}

.repay-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.repay-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--ink2);
}

.ri-kind {
  padding: 1px 6px;
  border-radius: 4px;
  font-size: 11px;
  background: #F0EFED;
  color: var(--ink3);
}

.ri-kind.early {
  background: #E6F4EC;
  color: var(--accent3);
}

.ri-kind.overdue {
  background: #FCEBEB;
  color: #A32D2D;
}

.ri-amount {
  color: var(--accent);
  font-weight: 700;
}

.ri-time {
  margin-left: auto;
  font-size: 11px;
  color: var(--ink3);
}
</style>
