<template>
  <div class="page">
    <div class="hd">
      <button class="back" @click="goBack">← 返回我的融资</button>
      <h1 class="title">融资还款</h1>
      <span v-if="detail" class="apply-no">{{ detail.applyNo }}</span>
    </div>

    <div v-if="loading" class="widget"><p class="empty">正在加载…</p></div>

    <div v-else-if="error" class="widget">
      <p class="empty">{{ error }}</p>
      <button class="btn btn-ghost retry" @click="load">重新加载</button>
    </div>

    <template v-else-if="detail">
      <!-- 已还清 -->
      <div v-if="detail.auditStatus === 4" class="widget done">
        <div class="done-mark">✓</div>
        <div class="done-title">该笔融资已结清</div>
        <p class="done-desc">款项已归还放款方，可返回列表查看还款记录与资金流水。</p>
        <button class="btn btn-primary done-btn" @click="goBack">返回我的融资</button>
      </div>

      <template v-else-if="detail.auditStatus === 3">
        <div class="cols">
          <section class="card">
            <div class="card-title">待还信息</div>
            <div class="row"><span class="k">申请单号</span><span class="v">{{ detail.applyNo }}</span></div>
            <div class="row"><span class="k">放款金额</span><span class="v money">¥{{ money(detail.approvedAmount || detail.amount) }}</span></div>
            <div class="row"><span class="k">已还金额</span><span class="v">¥{{ money(detail.repayAmount) }}</span></div>
            <div class="row"><span class="k">剩余应还</span><span class="v money">¥{{ money(remaining) }}</span></div>
            <div v-if="detail.dueDate" class="row">
              <span class="k">应还日期</span>
              <span class="v" :class="{ danger: isOverdue }">
                {{ detail.dueDate }}<template v-if="isOverdue"> · 已逾期 {{ overdueDays }} 天</template>
              </span>
            </div>
            <div class="row"><span class="k">期限</span><span class="v">{{ detail.termMonths }} 个月</span></div>
            <div class="row"><span class="k">还款方式</span><span class="v">{{ detail.repayType }}</span></div>
            <div v-if="detail.bankName" class="row"><span class="k">意向银行</span><span class="v">{{ detail.bankName }}</span></div>
            <div class="row"><span class="k">收款方</span><span class="v">放款资金方</span></div>

            <div class="divider"></div>
            <div class="principal">
              <span class="k">本次还款性质</span>
              <b class="kind" :class="kindClass">{{ kindText }}</b>
            </div>
          </section>

          <section class="card">
            <div class="card-title">支付方式</div>
            <div class="balance">
              <span class="k">钱包可用余额</span>
              <b>¥{{ money(wallet.balance) }}</b>
            </div>

            <label class="pwd">
              <span class="k">本次还款金额</span>
              <div class="amount-row">
                <span class="cny">¥</span>
                <input
                  v-model="amount"
                  class="input-item amount-input"
                  type="text"
                  inputmode="decimal"
                  placeholder="0.00"
                />
                <button class="all-btn" type="button" @click="fillAll">全部还清</button>
              </div>
              <span v-if="amountError" class="amount-err">{{ amountError }}</span>
              <span v-else class="amount-hint">最多可还 ¥{{ money(remaining) }}</span>
            </label>

            <label class="pwd">
              <span class="k">支付密码</span>
              <input
                v-model="payPassword"
                class="input-item"
                type="password"
                inputmode="numeric"
                maxlength="6"
                placeholder="请输入 6 位支付密码"
                @keyup.enter="submit"
              />
            </label>

            <p v-if="!wallet.payPasswordSet" class="tip">
              尚未设置支付密码，<a @click="goWallet">去钱包设置</a>
            </p>
            <p v-else-if="insufficient" class="tip">
              钱包余额不足，<a @click="goWallet">去充值</a>
            </p>
            <p v-else class="tip dim">还款将从钱包余额中扣除，还款后余额为 ¥{{ money(balance - amountNum) }}</p>
          </section>
        </div>

        <div class="pay-bar">
          <span class="k">本次实付</span>
          <b class="pay-amount">¥{{ money(amountNum) }}</b>
          <div class="ops">
            <button class="btn btn-ghost bar-btn" :disabled="submitting" @click="goBack">取消</button>
            <button
              class="btn btn-primary bar-btn"
              :disabled="submitting || insufficient || !wallet.payPasswordSet || !!amountError"
              @click="submit"
            >
              {{ submitting ? '还款中…' : '确认还款' }}
            </button>
          </div>
        </div>
      </template>

      <div v-else class="widget">
        <p class="empty">该笔融资当前不处于「已放款」状态，无需还款。</p>
        <button class="btn btn-ghost retry" @click="goBack">返回我的融资</button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getMyFinanceDetail, repayFinance } from '../../api/finance'
import { getWallet } from '../../api/wallet'
import { toast } from '../../utils/toast'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const error = ref('')
const detail = ref(null)
const wallet = ref({ balance: 0, payPasswordSet: false })
const payPassword = ref('')
const amount = ref('')
const submitting = ref(false)

const principal = computed(() => Number(detail.value?.approvedAmount || detail.value?.amount || 0))
const remaining = computed(() => {
  const r = detail.value?.remainingAmount
  if (r !== undefined && r !== null && r !== '') return Number(r)
  return Math.max(0, principal.value - Number(detail.value?.repayAmount || 0))
})
const balance = computed(() => Number(wallet.value.balance || 0))
const amountNum = computed(() => Number(amount.value || 0))
const insufficient = computed(() => balance.value < amountNum.value)

function todayStr() {
  const d = new Date()
  return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0')
}

const isOverdue = computed(() => {
  const due = detail.value?.dueDate
  return !!due && due < todayStr()
})

const overdueDays = computed(() => {
  const due = detail.value?.dueDate
  if (!due || !isOverdue.value) return 0
  const start = new Date(due + 'T00:00:00')
  const end = new Date(todayStr() + 'T00:00:00')
  return Math.max(0, Math.round((end - start) / 86400000))
})

/** 本次还款性质：早于应还日期为提前、当天为按期、晚于为逾期 */
const kindText = computed(() => {
  if (!detail.value?.dueDate) return '按期还款'
  if (isOverdue.value) return '逾期还款'
  if (detail.value.dueDate === todayStr()) return '按期还款'
  return '提前还款'
})

const kindClass = computed(() => {
  if (kindText.value === '提前还款') return 'early'
  if (kindText.value === '逾期还款') return 'overdue'
  return ''
})

const amountError = computed(() => {
  const v = String(amount.value || '').trim()
  if (!v) return '请输入还款金额'
  if (!/^\d+(\.\d{1,2})?$/.test(v)) return '请输入正确的金额，最多两位小数'
  if (Number(v) <= 0) return '还款金额必须大于 0'
  if (Number(v) > remaining.value) return '还款金额不能超过剩余应还 ¥' + money(remaining.value)
  return ''
})

function fillAll() {
  amount.value = money(remaining.value)
}

function money(v) {
  return Number(v || 0).toFixed(2)
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [d, w] = await Promise.all([
      getMyFinanceDetail(route.params.id),
      getWallet()
    ])
    detail.value = d || null
    wallet.value = w || wallet.value
    if (!d) {
      error.value = '申请不存在或已删除'
    } else {
      // 默认填入剩余全额，农户可自行改成更小的金额做部分还款
      amount.value = money(remaining.value)
    }
  } catch (e) {
    error.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (submitting.value || insufficient.value || !wallet.value.payPasswordSet) return
  if (amountError.value) {
    toast(amountError.value, 'warn')
    return
  }
  if (!/^\d{6}$/.test(payPassword.value)) {
    toast('请输入 6 位支付密码', 'warn')
    return
  }
  submitting.value = true
  try {
    const res = await repayFinance(detail.value.id, payPassword.value, Number(amount.value))
    const settled = res && res.settled
    toast(settled ? '还款成功，该笔融资已结清' : '还款成功，剩余应还 ¥' + money(res && res.remainingAmount))
    payPassword.value = ''
    if (settled) {
      detail.value = { ...detail.value, auditStatus: 4, settledAt: res.settledAt || '' }
      setTimeout(goBack, 900)
    } else {
      detail.value = {
        ...detail.value,
        repayAmount: res.paidAmount,
        remainingAmount: res.remainingAmount
      }
      amount.value = money(res.remainingAmount)
    }
  } catch (e) {
    toast(e.message || '还款失败，请稍后重试', 'error')
  } finally {
    submitting.value = false
  }
}

function goBack() {
  router.push('/finance/apply')
}

function goWallet() {
  router.push('/wallet')
}

onMounted(load)
</script>

<style scoped>
.page {
  padding-top: 22px;
}

.hd {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
}

.back {
  border: none;
  background: transparent;
  padding: 0;
  font-size: 13px;
  color: var(--ink2);
  cursor: pointer;
}

.back:hover {
  color: var(--accent);
}

.title {
  margin: 0;
  font-size: 22px;
}

.apply-no {
  font-size: 12px;
  color: var(--ink3);
}

.cols {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(0, 1fr);
  gap: 14px;
}

.card {
  padding: 16px 18px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.card-title {
  margin-bottom: 10px;
  font-size: 12px;
  color: var(--ink3);
}

.row {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  font-size: 13px;
  line-height: 2;
}

.k {
  color: var(--ink3);
}

.v {
  color: var(--ink);
  text-align: right;
}

.divider {
  margin: 12px 0 10px;
  border-top: 1px dashed var(--border);
}

.principal {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.principal b {
  font-size: 26px;
  color: var(--accent);
}

.principal b.kind {
  font-size: 16px;
  color: var(--accent3);
}

.principal b.kind.overdue {
  color: #A32D2D;
}

.danger {
  color: #A32D2D;
}

.amount-row {
  display: flex;
  align-items: center;
  gap: 6px;
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  padding: 0 10px;
  background: var(--surface);
}

.amount-row .cny {
  font-size: 14px;
  color: var(--ink3);
}

.amount-input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  height: 40px;
  font-size: 15px;
  color: var(--ink);
}

.all-btn {
  border: none;
  background: transparent;
  padding: 0;
  font-size: 12px;
  color: var(--accent);
  cursor: pointer;
  white-space: nowrap;
}

.amount-err {
  display: block;
  margin-top: 5px;
  font-size: 11.5px;
  color: #A32D2D;
}

.amount-hint {
  display: block;
  margin-top: 5px;
  font-size: 11.5px;
  color: var(--ink3);
}

.balance {
  display: flex;
  flex-direction: column;
  gap: 2px;
  margin-bottom: 14px;
  padding: 10px 12px;
  background: #F3F0E9;
  border-radius: var(--radius-sm);
}

.balance b {
  font-size: 18px;
}

.pwd {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.pwd .input-item {
  height: 40px;
}

.tip {
  margin: 10px 0 0;
  font-size: 12px;
  color: var(--accent);
}

.tip.dim {
  color: var(--ink3);
}

.tip a {
  color: var(--accent);
  cursor: pointer;
  text-decoration: underline;
}

.pay-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 14px;
  padding: 14px 18px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.pay-amount {
  font-size: 20px;
}

.ops {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.bar-btn {
  height: 38px;
  padding: 0 18px;
  font-size: 13px;
}

.retry {
  margin-top: 10px;
}

.done {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 34px 18px;
  text-align: center;
}

.done-mark {
  width: 46px;
  height: 46px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: #EAF1EA;
  color: var(--accent3);
  font-size: 22px;
}

.done-title {
  font-size: 16px;
  font-weight: 700;
}

.done-desc {
  margin: 0;
  font-size: 12px;
  color: var(--ink3);
}

.done-btn {
  margin-top: 6px;
  height: 38px;
  padding: 0 20px;
  font-size: 13px;
}

@media (max-width: 860px) {
  .cols {
    grid-template-columns: minmax(0, 1fr);
  }

  .pay-bar {
    flex-wrap: wrap;
  }

  .ops {
    width: 100%;
  }
}
</style>
