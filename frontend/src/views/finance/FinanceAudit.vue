<template>
  <div class="page">
    <div class="hd">
      <h1 class="title">融资管理</h1>
      <span v-if="myBank" class="bank-chip">代理银行：{{ myBank }}</span>
    </div>

    <!-- 四张统计卡：待审核 / 待放款 / 已放款 / 累计放款 -->
    <div class="stat-row">
      <button
        v-for="s in statCards"
        :key="s.value"
        class="stat"
        :class="{ active: activeStatus === s.value }"
        @click="switchStatus(s.value)"
      >
        <span class="stat-label">{{ s.label }}</span>
        <span class="stat-num" :class="s.cls">{{ s.value === null ? '¥' + s.count : s.count }}</span>
      </button>
    </div>

    <div class="toolbar">
      <input
        v-model="keyword"
        class="search"
        type="search"
        placeholder="搜索申请单号或申请人"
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
      <p class="empty">这个状态下暂时没有融资申请</p>
    </div>

    <div v-else class="panel">
      <article v-for="a in list" :key="a.id" class="row">
        <div class="row-info">
          <div class="row-title">
            <span class="row-name">{{ a.applyNo }}</span>
            <span class="tag" :class="auditTagClass(a.auditStatus)">{{ a.auditStatusText }}</span>
          </div>
          <div class="row-meta">
            {{ a.publisherName }} · ¥{{ Number(a.amount).toFixed(2) }} · {{ a.termMonths }}个月
            <template v-if="a.repayType"> · {{ a.repayType }}</template>
          </div>
          <div class="row-meta dim">{{ a.createdAt }}</div>

          <div v-if="expandedId === a.id" class="row-content">
            <div class="content-text">{{ a.purpose || '（未填写用途）' }}</div>
            <div v-if="a.auditStatus === 2 && a.auditOpinion" class="remark">驳回原因：{{ a.auditOpinion }}</div>
          </div>
        </div>

        <div class="row-ops">
          <button
            v-if="a.auditStatus === 0"
            class="btn ok"
            :disabled="busyId === a.id"
            @click="approve(a)"
          >通过</button>
          <button
            v-if="a.auditStatus === 0"
            class="btn"
            :disabled="busyId === a.id"
            @click="openReject(a)"
          >驳回</button>
          <button
            v-if="a.auditStatus === 1"
            class="btn lend"
            :disabled="busyId === a.id"
            @click="openLend(a)"
          >放款</button>
          <button class="btn ghost" @click="toggleDetail(a)">{{ expandedId === a.id ? '收起' : '详情' }}</button>
        </div>
      </article>
    </div>

    <!-- 首次进入：选择代理银行 -->
    <div v-if="choosingBank" class="mask">
      <div class="dialog">
        <div class="dialog-head"><h3>选择代理银行</h3></div>
        <p class="dialog-sub">你是资金方，首次使用融资管理，请先选择你代理的银行</p>
        <input
          v-model="bankKeyword"
          class="bank-search"
          type="search"
          placeholder="搜索银行名称"
        />
        <div v-if="filteredBanks.length" class="bank-list">
          <button
            v-for="b in filteredBanks"
            :key="b.id"
            class="bank-item"
            :class="{ on: selectedBank === b.id }"
            @click="selectedBank = b.id"
          >
            <span class="bank-name">{{ b.bankName }}</span>
            <span v-if="selectedBank === b.id" class="bank-check">✓</span>
          </button>
        </div>
        <p v-else class="empty">{{ banks.length ? '没有匹配的银行' : '暂无可用银行，请联系平台管理员添加' }}</p>
        <div class="dialog-ops">
          <button class="btn" :disabled="submitting" @click="submitBank">确认选择</button>
        </div>
      </div>
    </div>

    <!-- 驳回弹窗 -->
    <div v-if="rejecting" class="mask" @click.self="rejecting = null">
      <div class="dialog">
        <div class="dialog-head"><h3>驳回申请</h3></div>
        <p class="dialog-sub">「{{ rejecting.applyNo }}」</p>
        <textarea
          v-model="rejectOpinion"
          class="textarea"
          maxlength="200"
          placeholder="请填写驳回原因，方便申请人修改后重新提交"
        ></textarea>
        <div class="dialog-ops">
          <button class="btn" @click="rejecting = null">取消</button>
          <button class="btn primary" :disabled="busyId === rejecting.id" @click="confirmReject">确认驳回</button>
        </div>
      </div>
    </div>

    <!-- 放款确认弹窗 -->
    <div v-if="lending" class="mask" @click.self="lending = null">
      <div class="dialog">
        <div class="dialog-head"><h3>确认放款</h3></div>
        <p class="dialog-sub">「{{ lending.applyNo }}」</p>
        <p class="lend-info">
          放款金额 <b class="mono">¥{{ Number(lending.approvedAmount || lending.amount).toFixed(2) }}</b>
        </p>
        <div class="dialog-ops">
          <button class="btn" @click="lending = null">取消</button>
          <button class="btn primary" :disabled="busyId === lending.id" @click="confirmLend">确认放款</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { toast } from '../../utils/toast'
import {
  listBanks,
  getMyAgency,
  bindBank,
  listFinanceAudit,
  getFinanceStats,
  auditFinance,
  lendFinance
} from '../../api/finance'

const activeStatus = ref(null)
const keyword = ref('')
const list = ref([])
const loading = ref(false)
const error = ref('')
const busyId = ref('')
const expandedId = ref('')
const rejecting = ref(null)
const rejectOpinion = ref('')
const lending = ref(null)
const stats = ref({ pendingAudit: 0, pendingLend: 0, lent: 0, rejected: 0, totalLent: 0 })

const myBank = ref('')
const banks = ref([])
const choosingBank = ref(false)
const selectedBank = ref('')
const submitting = ref(false)
const bankKeyword = ref('')

const filteredBanks = computed(() => {
  const kw = bankKeyword.value.trim()
  if (!kw) return banks.value
  return banks.value.filter((b) => (b.bankName || '').includes(kw))
})

const statCards = computed(() => [
  { label: '待审核', value: 0, count: stats.value.pendingAudit || 0, cls: 'wait' },
  { label: '待放款', value: 1, count: stats.value.pendingLend || 0, cls: 'done' },
  { label: '已放款', value: 3, count: stats.value.lent || 0, cls: 'blue' },
  { label: '累计放款', value: null, count: Number(stats.value.totalLent || 0).toFixed(2), cls: 'accent' }
])

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [s, data] = await Promise.all([
      getFinanceStats(),
      listFinanceAudit({ auditStatus: activeStatus.value, keyword: keyword.value || undefined })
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
  // 累计放款卡（value=null）不参与筛选，点了切到「全部」
  activeStatus.value = v
  load()
}

async function approve(a) {
  busyId.value = a.id
  try {
    await auditFinance(a.id, { auditStatus: 1 })
    toast('已通过', 'success')
    load()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  } finally {
    busyId.value = ''
  }
}

function openReject(a) {
  rejecting.value = a
  rejectOpinion.value = ''
}

async function confirmReject() {
  if (!rejectOpinion.value.trim()) return toast('请填写驳回原因', 'warn')
  busyId.value = rejecting.value.id
  try {
    await auditFinance(rejecting.value.id, { auditStatus: 2, auditOpinion: rejectOpinion.value.trim() })
    toast('已驳回', 'success')
    rejecting.value = null
    load()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  } finally {
    busyId.value = ''
  }
}

function openLend(a) {
  lending.value = a
}

async function confirmLend() {
  busyId.value = lending.value.id
  try {
    await lendFinance(lending.value.id)
    toast('放款成功', 'success')
    lending.value = null
    load()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  } finally {
    busyId.value = ''
  }
}

function toggleDetail(a) {
  expandedId.value = expandedId.value === a.id ? '' : a.id
}

function auditTagClass(s) {
  if (s === 1) return 'tag-done'
  if (s === 2) return 'tag-fail'
  if (s === 3) return 'tag-blue'
  return 'tag-wait'
}

/** 首次进入：查代理银行，没选过则弹窗 */
async function checkAgency() {
  try {
    const agency = await getMyAgency()
    if (agency && agency.bound) {
      myBank.value = agency.bankName || ''
      return
    }
    // 未绑定：拉银行列表弹窗
    const data = await listBanks()
    banks.value = data || []
    choosingBank.value = true
  } catch (e) {
    toast(e.message || '加载银行失败', 'error')
  }
}

async function submitBank() {
  if (!selectedBank.value) return toast('请选择一家银行', 'warn')
  submitting.value = true
  try {
    const data = await bindBank(selectedBank.value)
    myBank.value = data.bankName || ''
    choosingBank.value = false
    toast('已绑定银行', 'success')
  } catch (e) {
    toast(e.message || '绑定失败', 'error')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  load()
  checkAgency()
})
</script>

<style scoped>
.page {
  padding-top: 22px;
}

.hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.title {
  font-size: 22px;
  font-weight: 700;
}

.bank-chip {
  padding: 5px 12px;
  font-size: 12px;
  color: var(--accent);
  background: #fff4ef;
  border: 1px solid #f3d6c7;
  border-radius: 16px;
}

.stat-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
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

.stat-num.blue {
  color: #185fa5;
}

.stat-num.accent {
  color: var(--accent);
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

.btn.lend {
  color: #fff;
  background: #185fa5;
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

.retry {
  height: 34px;
}

.tag-blue {
  background: #e6f1fb;
  color: #185fa5;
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

.bank-search {
  width: 100%;
  height: 38px;
  margin-top: 14px;
  padding: 0 12px;
  font-size: 13px;
  color: var(--ink);
  background: #f3f0e9;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  outline: none;
  transition: border-color 0.18s, background 0.18s;
}

.bank-search:focus {
  background: var(--surface);
  border-color: var(--accent);
}

.bank-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 12px;
  max-height: 260px;
  overflow-y: auto;
}

.bank-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 11px 14px;
  font-size: 13px;
  color: var(--ink);
  background: #f7f4ec;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: all 0.16s;
}

.bank-item.on {
  color: var(--accent);
  background: #fff4ef;
  border-color: var(--accent);
  font-weight: 700;
}

.bank-check {
  color: var(--accent);
  font-weight: 700;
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

.lend-info {
  margin-top: 12px;
  font-size: 13px;
  color: var(--ink2);
}

.lend-info b {
  color: var(--accent);
  font-size: 16px;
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
</style>
