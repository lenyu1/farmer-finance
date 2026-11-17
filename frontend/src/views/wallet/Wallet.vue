<template>
  <div class="wallet-page">
    <header class="page-hd">
      <div>
        <h1 class="page-title">我的钱包</h1>
        <p class="page-sub">
          <span class="role-chip">{{ roleText }}</span>
          <template v-if="loading">正在读取余额…</template>
          <template v-else>余额可直接支付货源订单，买家确认收货后货款进卖家钱包</template>
        </p>
      </div>
      <button class="pwd-link" @click="openPassword">
        {{ wallet.payPasswordSet ? '支付密码 已设置' : '设置支付密码' }} ›
      </button>
    </header>

    <p v-if="error" class="err">{{ error }}</p>

    <!-- 余额主卡 -->
    <section class="balance-card">
      <div class="bc-left">
        <div class="bc-label">可用余额（元）</div>
        <div class="bc-amount mono">{{ thousands(wallet.balance) }}</div>
        <div class="bc-sub">
          冻结 <span class="mono">{{ money(wallet.frozenAmount) }}</span>
          <span class="dot">·</span>
          本月结余
          <span class="mono" :class="wallet.monthNet >= 0 ? 'in' : 'out'">{{ signed(wallet.monthNet) }}</span>
        </div>
      </div>
      <div class="bc-actions">
        <button class="btn btn-primary" @click="openRecharge">充值</button>
        <button class="btn btn-ghost" @click="openWithdraw">提现</button>
      </div>
    </section>

    <!-- 是否查看充值：关掉后明细不出现充值记录，本月入账也不计充值金额 -->
    <div class="rc-bar" :class="{ off: !withRecharge }">
      <button
        class="switch"
        :class="{ on: withRecharge }"
        role="switch"
        :aria-checked="withRecharge"
        :aria-label="withRecharge ? '查看充值：开' : '查看充值：关'"
        @click="toggleRecharge"
      >
        <span class="knob"></span>
      </button>
      <div class="rc-text">
        <div class="rc-title">查看充值</div>
        <div class="rc-hint">
          {{ withRecharge
            ? '明细与本月的入账里都包含充值金额'
            : '明细已隐藏充值记录，本月入账也不计充值' }}
        </div>
      </div>
      <span v-if="!withRecharge" class="rc-tag">
        已排除本月充值 <b class="mono">{{ money(wallet.monthRecharge) }}</b> 元
      </span>
    </div>

    <!-- 四个数字 -->
    <div class="stat-row">
      <div class="stat">
        <div class="stat-k">
          本月入账
          <span v-if="!withRecharge" class="stat-tag">不含充值</span>
        </div>
        <div class="stat-v mono in">+{{ money(wallet.monthIn) }}</div>
      </div>
      <div class="stat">
        <div class="stat-k">本月出账</div>
        <div class="stat-v mono out">-{{ money(wallet.monthOut) }}</div>
      </div>
      <div class="stat">
        <div class="stat-k">待结算</div>
        <div class="stat-v mono">{{ money(wallet.pendingSettle) }}</div>
      </div>
      <div class="stat">
        <div class="stat-k">
          累计入账
          <span v-if="!withRecharge" class="stat-tag">不含充值</span>
        </div>
        <div class="stat-v mono">{{ money(wallet.totalIn) }}</div>
      </div>
    </div>

    <!-- 流水 -->
    <section class="widget flow">
      <div class="flow-hd">
        <div class="tabs">
          <button
            v-for="t in TRADE_TABS"
            :key="t.value"
            class="tab"
            :class="{ on: tradeType === t.value }"
            @click="pickTrade(t.value)"
          >
            {{ t.label }}
          </button>
        </div>
        <div class="view-tabs">
          <button :class="{ on: view === 'list' }" @click="view = 'list'">明细</button>
          <button :class="{ on: view === 'month' }" @click="switchToMonth">按月</button>
        </div>
      </div>

      <!-- 明细视图 -->
      <template v-if="view === 'list'">
        <div class="ranges">
          <button
            v-for="r in RANGES"
            :key="r.key"
            class="range"
            :class="{ on: range === r.key }"
            @click="pickRange(r.key)"
          >
            {{ r.label }}
          </button>
          <button v-if="range === 'month'" class="range month-chip" @click="pickRange('all')">
            {{ monthRange.label }} ✕
          </button>
        </div>

        <div v-if="loadingBills" class="hint">正在加载流水…</div>
        <div v-else-if="!bills.items.length" class="empty">
          <div class="empty-mark">账</div>
          <p v-if="withRecharge">还没有收支记录，充值或下单后这里会出现每一笔明细</p>
          <p v-else>当前筛选下没有收支记录（充值已隐藏）</p>
          <button v-if="withRecharge" class="btn btn-ghost empty-btn" @click="openRecharge">先充一笔</button>
          <button v-else class="btn btn-ghost empty-btn" @click="toggleRecharge">查看充值记录</button>
        </div>
        <ul v-else class="bill-list">
          <li v-for="b in bills.items" :key="b.id" class="bill-row">
            <span class="bill-mark" :class="b.in ? 'mark-in' : 'mark-out'">{{ b.in ? '收' : '支' }}</span>
            <div class="bill-main">
              <div class="bill-title">{{ b.remark || b.typeLabel }}</div>
              <div class="bill-sub">
                {{ b.createdAt }}
                <span class="dot">·</span>
                {{ b.typeLabel }}
              </div>
            </div>
            <div class="bill-right">
              <div class="bill-amount mono" :class="b.in ? 'in' : 'out'">
                {{ b.in ? '+' : '-' }}{{ money(b.amount) }}
              </div>
              <div class="bill-after mono">余额 {{ money(b.balanceAfter) }}</div>
            </div>
          </li>
        </ul>

        <div v-if="bills.hasMore" class="more">
          <button class="btn btn-ghost more-btn" :disabled="loadingMore" @click="loadMore">
            {{ loadingMore ? '加载中…' : '加载更多' }}
          </button>
        </div>
        <p v-else-if="bills.items.length" class="end">共 {{ bills.total }} 笔，已经到底了</p>
      </template>

      <!-- 按月视图 -->
      <template v-else>
        <div v-if="loadingMonthly" class="hint">正在汇总…</div>
        <template v-else>
          <div class="chart">
            <div v-for="m in monthly.items" :key="m.month" class="chart-col">
              <div class="bars">
                <span class="bar bar-in" :style="{ height: barHeight(m.income) }"></span>
                <span class="bar bar-out" :style="{ height: barHeight(m.outcome) }"></span>
              </div>
              <div class="chart-label">{{ m.label }}</div>
            </div>
          </div>
          <div class="legend">
            <span><i class="lg lg-in"></i>入账</span>
            <span><i class="lg lg-out"></i>出账</span>
            <span class="legend-tip">点月份看当月明细</span>
          </div>

          <p v-if="!activeMonths.length" class="hint">近半年还没有收支记录</p>
          <ul v-else class="months">
            <li v-for="m in activeMonths" :key="m.month" class="month-row" @click="pickMonth(m)">
              <div>
                <div class="month-name">{{ m.month }}</div>
                <div class="month-sub">
                  收 <span class="mono in">{{ money(m.income) }}</span>
                  <span class="dot">·</span>
                  支 <span class="mono out">{{ money(m.outcome) }}</span>
                </div>
              </div>
              <div class="month-right">
                <span class="mono month-net" :class="m.net >= 0 ? 'in' : 'out'">{{ signed(m.net) }}</span>
                <span class="month-go">明细 ›</span>
              </div>
            </li>
          </ul>

          <div class="month-sum">
            <span>
              半年累计入账 <b class="mono in">{{ money(monthly.incomeSum) }}</b>
              <span v-if="!withRecharge" class="stat-tag">不含充值</span>
            </span>
            <span>累计出账 <b class="mono out">{{ money(monthly.outcomeSum) }}</b></span>
          </div>
        </template>
      </template>
    </section>

    <!-- 充值 / 提现 / 支付密码 -->
    <div v-if="dialog" class="mask" @click.self="closeDialog">
      <div class="dialog">
        <div class="dialog-head">
          <div>
            <h3>{{ DIALOG[dialog].title }}</h3>
            <p class="dialog-sub">{{ DIALOG[dialog].sub }}</p>
          </div>
          <button class="dialog-x" @click="closeDialog">✕</button>
        </div>

        <template v-if="dialog === 'recharge'">
          <div class="quick">
            <button
              v-for="q in QUICK"
              :key="q"
              class="quick-btn"
              :class="{ on: form.amount === String(q) }"
              @click="form.amount = String(q)"
            >
              {{ q }}
            </button>
          </div>
          <label class="field">
            <span>充值金额</span>
            <input
              v-model="form.amount"
              class="input-item"
              inputmode="decimal"
              placeholder="0.00"
              @input="onAmountInput"
            />
          </label>
        </template>

        <template v-else-if="dialog === 'withdraw'">
          <p class="avail">可提现 <b class="mono">{{ money(wallet.balance) }}</b> 元</p>
          <label class="field">
            <span>提现金额</span>
            <input
              v-model="form.amount"
              class="input-item"
              inputmode="decimal"
              placeholder="0.00"
              @input="onAmountInput"
            />
          </label>
          <label v-if="wallet.payPasswordSet" class="field">
            <span>支付密码</span>
            <input
              v-model="form.payPassword"
              class="input-item"
              type="password"
              autocomplete="new-password"
              maxlength="6"
              placeholder="6 位数字"
              @input="onPwdInput('payPassword', $event)"
            />
          </label>
        </template>

        <template v-else>
          <label v-if="wallet.payPasswordSet" class="field">
            <span>原支付密码</span>
            <input
              v-model="form.oldPassword"
              class="input-item"
              type="password"
              autocomplete="new-password"
              maxlength="6"
              placeholder="6 位数字"
              @input="onPwdInput('oldPassword', $event)"
            />
          </label>
          <label class="field">
            <span>{{ wallet.payPasswordSet ? '新支付密码' : '支付密码' }}</span>
            <input
              v-model="form.newPassword"
              class="input-item"
              type="password"
              autocomplete="new-password"
              maxlength="6"
              placeholder="6 位数字"
              @input="onPwdInput('newPassword', $event)"
            />
          </label>
          <label class="field">
            <span>确认密码</span>
            <input
              v-model="form.confirmPassword"
              class="input-item"
              type="password"
              autocomplete="new-password"
              maxlength="6"
              placeholder="再输一次"
              @input="onPwdInput('confirmPassword', $event)"
            />
          </label>
          <p class="pwd-tip">支付密码只在提现时校验，6 位数字，不要和登录密码一样</p>
        </template>

        <div class="dialog-foot">
          <button class="btn btn-ghost" @click="closeDialog">取消</button>
          <button class="btn btn-primary" :disabled="submitting" @click="submit">
            {{ submitting ? '处理中…' : DIALOG[dialog].ok }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  getMonthly,
  getWallet,
  listBills,
  rechargeWallet,
  updatePayPassword,
  withdrawWallet
} from '../../api/wallet'
import { getUser, roleName } from '../../utils/auth'
import { toast } from '../../utils/toast'
import { isHideRecharge, setHideRecharge } from '../../utils/walletPref'

const TRADE_TABS = [
  { label: '全部', value: '' },
  { label: '入账', value: '入账' },
  { label: '出账', value: '出账' }
]

const RANGES = [
  { key: 'all', label: '全部时间' },
  { key: '7', label: '近 7 天' },
  { key: '30', label: '近 30 天' }
]

const QUICK = [100, 500, 1000, 5000]

const DIALOG = {
  recharge: {
    title: '充值到钱包',
    sub: '演示环境为模拟充值，提交后金额直接进余额，不会真实扣银行卡',
    ok: '确认充值'
  },
  withdraw: {
    title: '提现到银行卡',
    sub: '提现到已绑定的储蓄卡，预计 T+1 到账',
    ok: '确认提现'
  },
  password: {
    title: '支付密码',
    sub: '设置后提现需要输入，6 位数字',
    ok: '保存密码'
  }
}

const user = ref(getUser())
const roleText = computed(() => roleName(user.value && user.value.role))

const wallet = reactive({
  balance: 0,
  frozenAmount: 0,
  monthIn: 0,
  monthOut: 0,
  monthNet: 0,
  totalIn: 0,
  totalOut: 0,
  monthRecharge: 0,
  totalRecharge: 0,
  pendingSettle: 0,
  payPasswordSet: false
})

/** 是否查看充值：关掉后明细过滤掉充值，本月入账 / 累计入账也不计充值（偏好记在本地） */
const withRecharge = ref(!isHideRecharge())
const hideRecharge = computed(() => !withRecharge.value)

const loading = ref(true)
const error = ref('')

const bills = reactive({ items: [], page: 1, size: 10, total: 0, hasMore: false })
const tradeType = ref('')
const range = ref('all')
const monthRange = reactive({ startDate: '', endDate: '', label: '' })
const loadingBills = ref(false)
const loadingMore = ref(false)

const view = ref('list')
const monthly = reactive({ items: [], incomeSum: 0, outcomeSum: 0, net: 0 })
const loadingMonthly = ref(false)
let monthlyLoaded = false

const dialog = ref('')
const submitting = ref(false)
const form = reactive({
  amount: '',
  payPassword: '',
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

/* ---------------- 展示格式 ---------------- */

function money(v) {
  return Number(v || 0).toFixed(2)
}

function thousands(v) {
  return Number(v || 0).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

function signed(v) {
  const n = Number(v || 0)
  return (n >= 0 ? '+' : '-') + money(Math.abs(n))
}

function barHeight(v) {
  const value = Number(v || 0)
  if (value <= 0) return '0%'
  const max = Math.max(
    ...monthly.items.map((m) => Math.max(Number(m.income), Number(m.outcome))),
    1
  )
  return Math.max((value / max) * 100, 4) + '%'
}

/** 只列出有收支的月份，避免一串 0.00 占屏；柱状图仍保留 6 个月做时间参照 */
const activeMonths = computed(() =>
  monthly.items.filter((m) => Number(m.income) > 0 || Number(m.outcome) > 0)
)

/* ---------------- 数据加载 ---------------- */

async function loadWallet() {
  error.value = ''
  try {
    const data = await getWallet(hideRecharge.value)
    Object.assign(wallet, data)
  } catch (e) {
    error.value = e.message || '钱包加载失败'
  } finally {
    loading.value = false
  }
}

/** 切换「查看充值」：明细、概览、按月三处口径一起变 */
async function toggleRecharge() {
  withRecharge.value = !withRecharge.value
  setHideRecharge(hideRecharge.value)
  await Promise.all([loadWallet(), loadBills()])
  if (monthlyLoaded) await loadMonthly()
}

function ymd(d) {
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return d.getFullYear() + '-' + m + '-' + day
}

function rangeParams() {
  if (range.value === 'month') {
    return { startDate: monthRange.startDate, endDate: monthRange.endDate }
  }
  if (range.value === 'all') return {}
  const days = Number(range.value)
  const end = new Date()
  const start = new Date()
  start.setDate(start.getDate() - (days - 1))
  return { startDate: ymd(start), endDate: ymd(end) }
}

async function loadBills(reset = true) {
  if (reset) {
    loadingBills.value = true
    bills.page = 1
  }
  try {
    const data = await listBills({
      tradeType: tradeType.value,
      hideRecharge: hideRecharge.value,
      ...rangeParams(),
      page: bills.page,
      size: bills.size
    })
    bills.items = reset ? data.items || [] : bills.items.concat(data.items || [])
    bills.total = data.total || 0
    bills.hasMore = !!data.hasMore
  } catch (e) {
    toast(e.message, 'error')
    if (reset) bills.items = []
  } finally {
    loadingBills.value = false
    loadingMore.value = false
  }
}

async function loadMore() {
  if (loadingMore.value || !bills.hasMore) return
  loadingMore.value = true
  bills.page += 1
  await loadBills(false)
}

async function loadMonthly() {
  loadingMonthly.value = true
  try {
    const data = await getMonthly(6, hideRecharge.value)
    monthly.items = data.items || []
    monthly.incomeSum = data.incomeSum || 0
    monthly.outcomeSum = data.outcomeSum || 0
    monthly.net = data.net || 0
    monthlyLoaded = true
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    loadingMonthly.value = false
  }
}

function pickTrade(value) {
  if (tradeType.value === value) return
  tradeType.value = value
  loadBills()
}

function pickRange(key) {
  range.value = key
  if (key !== 'month') {
    monthRange.startDate = ''
    monthRange.endDate = ''
    monthRange.label = ''
  }
  loadBills()
}

function switchToMonth() {
  view.value = 'month'
  loadMonthly()
}

function pickMonth(m) {
  const parts = m.month.split('-')
  const y = Number(parts[0])
  const mo = Number(parts[1])
  const lastDay = new Date(y, mo, 0).getDate()
  monthRange.startDate = m.month + '-01'
  monthRange.endDate = m.month + '-' + String(lastDay).padStart(2, '0')
  monthRange.label = y + ' 年 ' + mo + ' 月'
  range.value = 'month'
  view.value = 'list'
  loadBills()
}

/* ---------------- 弹窗 ---------------- */

function resetForm() {
  form.amount = ''
  form.payPassword = ''
  form.oldPassword = ''
  form.newPassword = ''
  form.confirmPassword = ''
}

function openRecharge() {
  resetForm()
  dialog.value = 'recharge'
}

function openWithdraw() {
  resetForm()
  dialog.value = 'withdraw'
}

function openPassword() {
  resetForm()
  dialog.value = 'password'
}

function closeDialog() {
  if (submitting.value) return
  dialog.value = ''
}

function onAmountInput(event) {
  let raw = event.target.value.replace(/[^\d.]/g, '')
  const dot = raw.indexOf('.')
  if (dot > -1) {
    raw = raw.slice(0, dot + 1) + raw.slice(dot + 1).replace(/\./g, '').slice(0, 2)
  }
  form.amount = raw
}

function onPwdInput(key, event) {
  form[key] = event.target.value.replace(/\D/g, '').slice(0, 6)
}

function readAmount() {
  const raw = String(form.amount).trim()
  if (!raw) {
    toast('请输入金额', 'warn')
    return null
  }
  if (!/^\d+(\.\d{1,2})?$/.test(raw)) {
    toast('金额最多两位小数', 'warn')
    return null
  }
  const value = Number(raw)
  if (!value || value <= 0) {
    toast('金额必须大于 0', 'warn')
    return null
  }
  return value
}

async function submit() {
  if (submitting.value) return

  if (dialog.value === 'password') {
    if (!/^\d{6}$/.test(form.newPassword)) {
      toast('支付密码为 6 位数字', 'warn')
      return
    }
    if (form.newPassword !== form.confirmPassword) {
      toast('两次输入的密码不一致', 'warn')
      return
    }
    if (wallet.payPasswordSet && !/^\d{6}$/.test(form.oldPassword)) {
      toast('请输入原支付密码', 'warn')
      return
    }

    submitting.value = true
    try {
      await updatePayPassword({
        oldPassword: form.oldPassword,
        newPassword: form.newPassword
      })
      toast('支付密码已保存', 'success')
      dialog.value = ''
      await loadWallet()
    } catch (e) {
      toast(e.message, 'error')
    } finally {
      submitting.value = false
    }
    return
  }

  const amount = readAmount()
  if (amount === null) return

  if (dialog.value === 'withdraw') {
    if (wallet.payPasswordSet && !/^\d{6}$/.test(form.payPassword)) {
      toast('请输入 6 位支付密码', 'warn')
      return
    }
    if (amount > Number(wallet.balance)) {
      toast('余额不足，最多可提现 ' + money(wallet.balance) + ' 元', 'warn')
      return
    }
  }

  submitting.value = true
  try {
    if (dialog.value === 'recharge') {
      const data = await rechargeWallet(amount)
      toast('充值成功，余额 ' + money(data.balance) + ' 元', 'success')
    } else {
      const data = await withdrawWallet({ amount, payPassword: form.payPassword })
      toast(data.message || '提现申请已提交', 'success')
    }
    dialog.value = ''
    await refresh()
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    submitting.value = false
  }
}

async function refresh() {
  await loadWallet()
  await loadBills()
  if (monthlyLoaded) await loadMonthly()
}

onMounted(() => {
  loadWallet()
  loadBills()
})
</script>

<style scoped>
.wallet-page {
  max-width: 980px;
  margin: 0 auto;
  padding: 26px 0 60px;
}

.page-hd {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.page-title {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.page-sub {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 7px;
  font-size: 13px;
  color: var(--ink2);
}

.role-chip {
  padding: 1px 8px;
  font-size: 11px;
  color: #fff;
  background: var(--accent2);
  border-radius: 3px;
}

.pwd-link {
  flex: none;
  padding: 0;
  font-size: 12px;
  color: var(--accent);
  background: transparent;
  border: none;
  cursor: pointer;
}

.pwd-link:hover {
  text-decoration: underline;
}

.err {
  padding: 10px 14px;
  margin-bottom: 12px;
  font-size: 13px;
  color: #A32D2D;
  background: #FCEBEB;
  border-radius: var(--radius-sm);
}

/* 余额卡 */
.balance-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 20px 22px;
  background: #FFF6EE;
  border: 1.5px solid #EBD5C2;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
}

.bc-label {
  font-size: 12px;
  color: #A9744C;
}

.bc-amount {
  margin-top: 3px;
  font-size: 32px;
  font-weight: 700;
  letter-spacing: -0.5px;
  color: var(--accent);
}

.bc-sub {
  margin-top: 6px;
  font-size: 12px;
  color: #A9744C;
}

.bc-actions {
  display: flex;
  flex: none;
  gap: 10px;
}

.bc-actions .btn {
  height: 40px;
  padding: 0 26px;
}

.dot {
  margin: 0 5px;
  color: var(--ink3);
}

/* 查看充值开关 */
.rc-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  margin-top: 12px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  transition: border-color 0.18s, background 0.18s;
}

.rc-bar.off {
  background: #FFF9F4;
  border-color: #EBD5C2;
}

.switch {
  position: relative;
  flex: none;
  width: 40px;
  height: 22px;
  padding: 0;
  background: #D8D2C9;
  border: none;
  border-radius: 11px;
  cursor: pointer;
  transition: background 0.2s;
}

.switch.on {
  background: var(--accent);
}

.knob {
  position: absolute;
  top: 3px;
  left: 3px;
  width: 16px;
  height: 16px;
  background: #fff;
  border-radius: 50%;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.2);
  transition: transform 0.2s;
}

.switch.on .knob {
  transform: translateX(18px);
}

.rc-text {
  flex: 1;
  min-width: 0;
}

.rc-title {
  font-size: 13px;
  font-weight: 700;
}

.rc-hint {
  margin-top: 2px;
  font-size: 11px;
  color: var(--ink3);
}

.rc-tag {
  flex: none;
  padding: 3px 9px;
  font-size: 11px;
  color: var(--accent);
  background: #FBE9E2;
  border-radius: 4px;
}

.rc-tag b {
  font-weight: 700;
}

.stat-tag {
  padding: 0 4px;
  margin-left: 3px;
  font-size: 10px;
  font-weight: 400;
  color: var(--accent);
  background: #FBE9E2;
  border-radius: 3px;
}

/* 四个数字 */
.stat-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  margin-top: 12px;
}

.stat {
  padding: 12px 14px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
}

.stat-k {
  font-size: 12px;
  color: var(--ink3);
}

.stat-v {
  margin-top: 4px;
  font-size: 18px;
  font-weight: 700;
}

.in {
  color: var(--accent);
}

.out {
  color: var(--accent3);
}

/* 流水 */
.flow {
  margin-top: 14px;
}

.flow-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border);
}

.tabs,
.view-tabs {
  display: flex;
  gap: 4px;
}

.tab,
.view-tabs button {
  padding: 5px 12px;
  font-size: 12px;
  color: var(--ink2);
  background: transparent;
  border: 1px solid transparent;
  border-radius: 6px;
  cursor: pointer;
}

.tab.on {
  font-weight: 700;
  color: var(--accent);
  border-color: var(--accent);
}

.view-tabs button.on {
  font-weight: 700;
  color: var(--ink);
  background: var(--surface2);
}

.ranges {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin: 12px 0 4px;
}

.range {
  padding: 4px 10px;
  font-size: 12px;
  color: var(--ink2);
  background: transparent;
  border: 1px solid var(--border);
  border-radius: 20px;
  cursor: pointer;
}

.range.on {
  color: #fff;
  background: var(--accent);
  border-color: var(--accent);
}

.range.month-chip {
  color: var(--accent);
  border-color: var(--accent);
}

.hint {
  padding: 28px 0;
  font-size: 13px;
  color: var(--ink3);
  text-align: center;
}

.empty {
  padding: 34px 0 26px;
  text-align: center;
}

.empty-mark {
  width: 46px;
  height: 46px;
  margin: 0 auto 10px;
  font-size: 15px;
  line-height: 46px;
  color: var(--ink3);
  background: var(--surface2);
  border-radius: 50%;
}

.empty p {
  font-size: 13px;
  color: var(--ink3);
}

.empty-btn {
  height: 34px;
  margin-top: 12px;
  font-size: 12px;
}

.bill-list {
  list-style: none;
}

.bill-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 2px;
  border-bottom: 1px solid var(--border);
}

.bill-mark {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  font-size: 11px;
  border-radius: 50%;
}

.mark-in {
  color: var(--accent);
  background: #FBE9E2;
}

.mark-out {
  color: var(--accent3);
  background: #E6F4EC;
}

.bill-main {
  flex: 1;
  min-width: 0;
}

.bill-title {
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.bill-sub {
  margin-top: 3px;
  font-size: 11px;
  color: var(--ink3);
}

.bill-right {
  flex: none;
  text-align: right;
}

.bill-amount {
  font-size: 14px;
  font-weight: 700;
}

.bill-after {
  margin-top: 3px;
  font-size: 11px;
  color: var(--ink3);
}

.more {
  padding-top: 14px;
  text-align: center;
}

.more-btn {
  height: 34px;
  font-size: 12px;
}

.end {
  padding-top: 14px;
  font-size: 11px;
  color: var(--ink3);
  text-align: center;
}

/* 按月视图 */
.chart {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  height: 132px;
  margin-top: 18px;
  padding-bottom: 2px;
  border-bottom: 1px solid var(--border);
}

.chart-col {
  display: flex;
  flex: 1;
  flex-direction: column;
  justify-content: flex-end;
  height: 100%;
}

.bars {
  display: flex;
  flex: 1;
  align-items: flex-end;
  justify-content: center;
  gap: 4px;
}

.bar {
  flex: 1;
  max-width: 14px;
  border-radius: 3px 3px 0 0;
}

.bar-in {
  background: #E9A985;
}

.bar-out {
  background: #A9C7B0;
}

.chart-label {
  padding-top: 6px;
  font-size: 11px;
  color: var(--ink3);
  text-align: center;
}

.legend {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 10px;
  font-size: 11px;
  color: var(--ink2);
}

.lg {
  display: inline-block;
  width: 9px;
  height: 9px;
  margin-right: 5px;
  border-radius: 2px;
}

.lg-in {
  background: #E9A985;
}

.lg-out {
  background: #A9C7B0;
}

.legend-tip {
  margin-left: auto;
  color: var(--ink3);
}

.months {
  margin-top: 4px;
  list-style: none;
}

.month-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 11px 14px;
  margin-top: 8px;
  background: var(--surface2);
  border: 1px solid transparent;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: border-color 0.18s, background 0.18s;
}

.month-row:hover {
  background: var(--surface);
  border-color: var(--accent);
}

.month-name {
  font-size: 13px;
  font-weight: 700;
}

.month-sub {
  margin-top: 3px;
  font-size: 11px;
  color: var(--ink2);
}

.month-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.month-net {
  font-size: 13px;
  font-weight: 700;
}

.month-go {
  font-size: 11px;
  color: var(--ink3);
}

.month-sum {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding-top: 14px;
  margin-top: 12px;
  font-size: 12px;
  color: var(--ink2);
  border-top: 1px solid var(--border);
}

/* 弹窗 */
.mask {
  position: fixed;
  inset: 0;
  z-index: 60;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: rgba(26, 23, 18, 0.45);
}

.dialog {
  width: 100%;
  max-width: 420px;
  max-height: 88vh;
  overflow-y: auto;
  padding: 22px;
  background: var(--surface);
  border-radius: 14px;
  box-shadow: var(--shadow-lg);
}

.dialog-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 16px;
}

.dialog h3 {
  font-size: 16px;
  font-weight: 700;
}

.dialog-sub {
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--ink3);
}

.dialog-x {
  flex: none;
  width: 26px;
  height: 26px;
  font-size: 13px;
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

.quick {
  display: flex;
  gap: 8px;
  margin-bottom: 14px;
}

.quick-btn {
  flex: 1;
  height: 34px;
  font-size: 12px;
  color: var(--ink2);
  background: var(--surface2);
  border: 1px solid transparent;
  border-radius: 6px;
  cursor: pointer;
}

.quick-btn.on {
  color: var(--accent);
  background: #FBE9E2;
  border-color: var(--accent);
}

.field {
  display: block;
  margin-bottom: 12px;
}

.field span {
  display: block;
  margin-bottom: 6px;
  font-size: 12px;
  color: var(--ink2);
}

.avail {
  padding: 9px 12px;
  margin-bottom: 14px;
  font-size: 12px;
  color: var(--ink2);
  background: var(--surface2);
  border-radius: var(--radius-sm);
}

.avail b {
  color: var(--accent);
}

.pwd-tip {
  font-size: 11px;
  line-height: 1.6;
  color: var(--ink3);
}

.dialog-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 20px;
}

.dialog-foot .btn {
  height: 40px;
  padding: 0 20px;
}

@media (max-width: 720px) {
  .wallet-page {
    padding: 18px 0 44px;
  }

  .balance-card {
    flex-direction: column;
    align-items: flex-start;
  }

  .bc-actions {
    width: 100%;
  }

  .bc-actions .btn {
    flex: 1;
  }

  .stat-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .rc-bar {
    flex-wrap: wrap;
    row-gap: 8px;
  }

  .rc-tag {
    width: 100%;
  }

  .bill-after {
    display: none;
  }

  .month-sum {
    flex-direction: column;
    gap: 6px;
  }
}
</style>
