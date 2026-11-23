<template>
  <div class="orders-page">
    <header class="page-hd">
      <div>
        <h1 class="page-title">我的订单</h1>
        <p class="page-sub">
          <template v-if="loading">正在加载…</template>
          <template v-else>
            共 {{ counts.all || 0 }} 笔 · 已成交
            <span class="mono">¥{{ money(amount) }}</span>
          </template>
        </p>
      </div>
      <button class="link-btn" @click="router.push('/cart')">去购物车结算 →</button>
    </header>

    <section class="toolbar">
      <div class="seg">
        <button :class="{ on: side === 'buy' }" @click="switchSide('buy')">我买到的</button>
        <button :class="{ on: side === 'sell' }" @click="switchSide('sell')">我卖出的</button>
      </div>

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
      </div>

      <div v-if="range === 'custom'" class="custom">
        <input v-model="customStart" type="date" :max="customEnd || today" />
        <span class="tilde">至</span>
        <input v-model="customEnd" type="date" :min="customStart" :max="today" />
        <button class="mini-btn" @click="applyCustom">查询</button>
      </div>
    </section>

    <div class="tabs">
      <button
        v-for="t in TABS"
        :key="String(t.value)"
        class="tab"
        :class="{ on: status === t.value }"
        @click="pickStatus(t.value)"
      >
        {{ t.label }}
        <span v-if="countOf(t.value)" class="count mono">{{ countOf(t.value) }}</span>
      </button>
    </div>

    <div v-if="loading" class="widget">
      <p class="empty">正在加载订单…</p>
    </div>

    <div v-else-if="error" class="widget">
      <p class="empty">{{ error }}</p>
      <button class="retry" @click="load()">重新加载</button>
    </div>

    <div v-else-if="!orders.length" class="widget empty-box">
      <p class="empty">{{ emptyText }}</p>
      <button v-if="side === 'buy'" class="btn btn-primary" @click="router.push('/')">
        去货源大厅逛逛
      </button>
    </div>

    <div v-else class="order-list">
      <article v-for="o in orders" :key="o.id" class="order-card">
        <div class="card-top">
          <span class="no mono">{{ o.id }}</span>
          <span class="sep">·</span>
          <span class="time">{{ o.createdAt }}</span>
          <span class="status" :class="statusClass(o.status)">{{ o.statusText }}</span>
        </div>

        <div class="card-body">
          <div class="thumb" @click="goProduct(o)">
            <img v-if="o.productCover" :src="o.productCover" alt="" @error="$event.target.remove()" />
            <span v-else class="mark">{{ markOf(o) }}</span>
          </div>

          <div class="info">
            <p class="name" @click="goProduct(o)">{{ o.productName }}</p>
            <p class="spec">
              ¥{{ money(o.unitPrice) }}/{{ o.unit }} × {{ o.count }} {{ o.unit }}
            </p>
            <p class="peer">
              <template v-if="side === 'sell'">
                买家 {{ o.peerName }} <span class="dot">·</span> {{ o.receiverPhone }}
              </template>
              <template v-else>
                农户 {{ o.peerName }}
              </template>
            </p>
            <p v-if="side === 'buy'" class="peer">
              收货 {{ o.receiverName }} <span class="dot">·</span> {{ o.receiverPhone }}
            </p>
            <p class="addr">{{ o.address }}</p>
          </div>

          <div class="right">
            <p class="amount">
              合计 <span class="mono">¥{{ money(o.totalAmount) }}</span>
            </p>

            <div class="ops">
              <button
                v-if="o.status === 0 && side === 'buy'"
                class="btn-sm primary"
                :disabled="busy === o.id"
                @click="pay(o)"
              >
                去支付
              </button>
              <button
                v-if="o.status === 1 && side === 'sell'"
                class="btn-sm primary"
                :disabled="busy === o.id"
                @click="ship(o)"
              >
                去发货
              </button>
              <button
                v-if="o.status === 2 && side === 'buy'"
                class="btn-sm primary"
                :disabled="busy === o.id"
                @click="confirmReceive(o)"
              >
                确认收货
              </button>
              <button
                v-if="canCancel(o)"
                class="btn-sm ghost"
                :disabled="busy === o.id"
                @click="cancel(o)"
              >
                取消订单
              </button>
              <button v-if="o.status === 3 && side === 'buy'" class="btn-sm ghost" @click="goProduct(o)">
                去评价
              </button>
              <button class="btn-sm ghost" @click="openDetail(o)">详情</button>
            </div>
          </div>
        </div>
      </article>

      <button v-if="hasMore" class="more" :disabled="loadingMore" @click="loadMore">
        {{ loadingMore ? '加载中…' : '加载更多订单' }}
      </button>
    </div>

    <!-- 支付密码确认 -->
    <div v-if="payTarget" class="mask" @click.self="closePay">
      <div class="dialog pay-dialog">
        <div class="dialog-head">
          <div>
            <h3>支付确认</h3>
            <p class="dialog-sub mono">{{ payTarget.id }}</p>
          </div>
          <button class="dialog-x" @click="closePay">✕</button>
        </div>

        <div class="pay-amount">
          <span>应付金额</span>
          <b class="mono">¥{{ money(payTarget.totalAmount) }}</b>
        </div>

        <p class="pay-balance">
          钱包余额 <span class="mono">¥{{ money(walletBalance) }}</span>
          <template v-if="walletBalance >= Number(payTarget.totalAmount || 0)">
            ，支付后剩 <span class="mono">¥{{ money(walletBalance - Number(payTarget.totalAmount || 0)) }}</span>
          </template>
        </p>

        <template v-if="payPwdSet">
          <label class="pay-field">
            <span>支付密码</span>
            <input
              v-model="payPwd"
              type="password"
              inputmode="numeric"
              autocomplete="off"
              maxlength="6"
              placeholder="请输入 6 位支付密码"
              @keyup.enter="confirmPay"
            />
          </label>
          <p class="pay-hint">密码为钱包的 6 位数字密码，忘记可到「我的钱包」重设</p>
        </template>

        <template v-else>
          <p class="pay-empty">你还没有设置支付密码，设置之后才能用钱包余额付款。</p>
        </template>

        <div class="pay-actions">
          <button class="btn-sm ghost" @click="closePay">取消</button>
          <button v-if="payPwdSet" class="btn-sm primary" :disabled="payBusy || payPwd.length !== 6" @click="confirmPay">
            {{ payBusy ? '支付中…' : '确认支付' }}
          </button>
          <button v-else class="btn-sm primary" @click="goSetPassword">去设置支付密码</button>
        </div>
      </div>
    </div>

    <!-- 订单详情 -->
    <div v-if="detailOpen" class="mask" @click.self="closeDetail">
      <div class="dialog">
        <div class="dialog-head">
          <div>
            <h3>订单详情</h3>
            <p class="dialog-sub mono">{{ detail ? detail.id : '加载中…' }}</p>
          </div>
          <button class="dialog-x" @click="closeDetail">✕</button>
        </div>

        <p v-if="detailLoading" class="dialog-loading">正在加载…</p>
        <p v-else-if="detailError" class="dialog-loading">{{ detailError }}</p>

        <template v-else-if="detail">
          <div class="detail-product">
            <div class="d-thumb">
              <img
                v-if="detail.productCover"
                :src="detail.productCover"
                alt=""
                @error="$event.target.remove()"
              />
              <span v-else class="mark">{{ (detail.productName || '货').slice(0, 1) }}</span>
            </div>
            <div>
              <p class="d-name">{{ detail.productName }}</p>
              <p class="d-spec">
                ¥{{ money(detail.unitPrice) }}/{{ detail.unit }} × {{ detail.count }} {{ detail.unit }}
              </p>
            </div>
            <span class="status" :class="statusClass(detail.status)">{{ detail.statusText }}</span>
          </div>

          <dl class="detail-rows">
            <div><dt>订单金额</dt><dd class="mono">¥{{ money(detail.totalAmount) }}</dd></div>
            <div><dt>下单时间</dt><dd>{{ detail.createdAt }}</dd></div>
            <div><dt>{{ detail.side === 'sell' ? '买家' : '农户' }}</dt><dd>{{ detail.peerName }}</dd></div>
            <div><dt>收货信息</dt><dd>{{ detail.receiverName }} {{ detail.receiverPhone }}</dd></div>
            <div><dt>收货地址</dt><dd>{{ detail.address }}</dd></div>
            <div v-if="detail.remark"><dt>买家备注</dt><dd>{{ detail.remark }}</dd></div>
          </dl>

          <div class="timeline">
            <div v-for="(s, i) in detail.timeline" :key="i" class="tl-row" :class="{ done: s.done }">
              <span class="tl-dot"></span>
              <span class="tl-text">{{ s.text }}</span>
              <span class="tl-time">{{ s.time || '—' }}</span>
            </div>
          </div>

          <p class="pay-tip">付款时需输入钱包支付密码，密码不对不会扣款</p>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  cancelOrder,
  confirmOrder,
  getOrder,
  listOrders,
  payOrder,
  shipOrder
} from '../../api/order'
import { getWallet } from '../../api/wallet'
import { toast } from '../../utils/toast'

const route = useRoute()
const router = useRouter()

const TABS = [
  { label: '全部', value: null },
  { label: '待付款', value: 0 },
  { label: '待发货', value: 1 },
  { label: '待收货', value: 2 },
  { label: '已完成', value: 3 },
  { label: '已取消', value: 4 }
]

const RANGES = [
  { key: 'all', label: '全部时间' },
  { key: '7', label: '近 7 天' },
  { key: '30', label: '近 30 天' },
  { key: '90', label: '近 3 个月' },
  { key: 'custom', label: '自定义' }
]

const side = ref('buy')
const status = ref(null)
const range = ref('all')
const customStart = ref('')
const customEnd = ref('')

const loading = ref(true)
const error = ref('')
const orders = ref([])
const counts = ref({ all: 0, 0: 0, 1: 0, 2: 0, 3: 0, 4: 0 })
const amount = ref(0)
const page = ref(1)
const hasMore = ref(false)
const loadingMore = ref(false)
const busy = ref('')

/** 钱包余额，付款前用来提示够不够 */
const walletBalance = ref(0)
/** 钱包是否已设置支付密码，没设置时弹窗引导去设置 */
const payPwdSet = ref(true)

/** 待支付的订单与输入的密码 */
const payTarget = ref(null)
const payPwd = ref('')
const payBusy = ref(false)

async function loadWallet() {
  try {
    const data = await getWallet()
    walletBalance.value = Number(data.balance || 0)
    payPwdSet.value = !!data.payPasswordSet
  } catch (e) {
    walletBalance.value = 0
  }
}

const detailOpen = ref(false)
const detail = ref(null)
const detailLoading = ref(false)
const detailError = ref('')

const today = isoDate(new Date())

function isoDate(d) {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

function daysAgo(n) {
  const d = new Date()
  d.setDate(d.getDate() - (n - 1))
  return isoDate(d)
}

/** 当前筛选的日期范围，交给后端按「下单时间」过滤 */
const dateParams = computed(() => {
  if (range.value === 'all') return {}
  if (range.value === 'custom') {
    const params = {}
    if (customStart.value) params.startDate = customStart.value
    if (customEnd.value) params.endDate = customEnd.value
    return params
  }
  return { startDate: daysAgo(Number(range.value)), endDate: today }
})

const emptyText = computed(() => {
  if (status.value !== null) {
    return side.value === 'sell' ? '这个状态下还没有卖出的订单' : '这个状态下还没有订单'
  }
  return side.value === 'sell'
    ? '还没有人下单，耐心等等，也可以去货源大厅看看曝光'
    : '还没有订单，去货源大厅挑点当季农产品吧'
})

function money(v) {
  return Number(v || 0).toFixed(2)
}

function markOf(o) {
  return (o.productName || '货').slice(0, 1)
}

function statusClass(s) {
  return 's' + (s === null || s === undefined ? 4 : s)
}

function countOf(v) {
  if (v === null) return counts.value.all || 0
  return counts.value[String(v)] || 0
}

function canCancel(o) {
  return side.value === 'buy' && (o.status === 0 || o.status === 1)
}

async function load(append = false) {
  if (append) {
    loadingMore.value = true
  } else {
    loading.value = true
    error.value = ''
    page.value = 1
  }

  try {
    const data = await listOrders({
      side: side.value,
      status: status.value === null ? undefined : status.value,
      page: append ? page.value + 1 : 1,
      size: 10,
      ...dateParams.value
    })
    const items = Array.isArray(data.items) ? data.items : []
    orders.value = append ? orders.value.concat(items) : items
    counts.value = Object.assign({ all: 0, 0: 0, 1: 0, 2: 0, 3: 0, 4: 0 }, data.counts || {})
    amount.value = data.amount || 0
    hasMore.value = !!data.hasMore
    if (append) page.value += 1
  } catch (e) {
    if (append) {
      toast(e.message, 'error')
    } else {
      error.value = e.message
    }
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

function loadMore() {
  if (!hasMore.value || loadingMore.value) return
  load(true)
}

function switchSide(s) {
  if (side.value === s) return
  side.value = s
  status.value = null
  load()
}

function pickStatus(v) {
  if (status.value === v) return
  status.value = v
  load()
}

function pickRange(key) {
  range.value = key
  if (key !== 'custom') {
    load()
  } else if (customStart.value || customEnd.value) {
    load()
  }
}

function applyCustom() {
  if (customStart.value && customEnd.value && customStart.value > customEnd.value) {
    toast('开始日期不能晚于结束日期', 'warn')
    return
  }
  load()
}

async function runAction(o, fn, confirmText, successText) {
  if (confirmText && !window.confirm(confirmText)) return
  busy.value = o.id
  try {
    await fn(o.id)
    toast(successText, 'success')
    await load()
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    busy.value = ''
  }
}

async function pay(o) {
  const total = Number(o.totalAmount || 0)
  if (walletBalance.value < total) {
    const go = window.confirm(
      '钱包余额 ¥' + money(walletBalance.value) + '，不足以支付 ¥' + money(total) + '。\n是否去钱包充值？'
    )
    if (go) router.push('/wallet')
    return
  }
  payTarget.value = o
  payPwd.value = ''
}

function closePay() {
  if (payBusy.value) return
  payTarget.value = null
  payPwd.value = ''
}

function goSetPassword() {
  payTarget.value = null
  payPwd.value = ''
  toast('先设置支付密码，再回来付款', 'info')
  router.push('/wallet')
}

async function confirmPay() {
  if (!payTarget.value || payBusy.value) return
  if (!/^\d{6}$/.test(payPwd.value)) {
    toast('请输入 6 位数字支付密码', 'warn')
    return
  }

  payBusy.value = true
  try {
    const data = await payOrder(payTarget.value.id, payPwd.value)
    toast('付款成功，钱包余额 ¥' + money(data.balance), 'success')
    payTarget.value = null
    payPwd.value = ''
    await load()
    await loadWallet()
    if (detailOpen.value && detail.value && detail.value.id === data.id) {
      openDetail({ id: data.id })
    }
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    payBusy.value = false
  }
}

function cancel(o) {
  runAction(o, cancelOrder, '确定取消这笔订单？库存会退还给农户', '订单已取消')
}

function ship(o) {
  runAction(o, shipOrder, '确认这单已经发出？买家会看到「待收货」', '已标记发货')
}

function confirmReceive(o) {
  runAction(o, confirmOrder, '确认已经收到货？确认后订单完成，可以评价', '已确认收货')
}

function goProduct(o) {
  if (o.productId) router.push('/product/' + o.productId)
}

async function openDetail(o) {
  detailOpen.value = true
  detailLoading.value = true
  detailError.value = ''
  detail.value = null
  try {
    detail.value = await getOrder(o.id)
  } catch (e) {
    detailError.value = e.message
  } finally {
    detailLoading.value = false
  }
}

function closeDetail() {
  detailOpen.value = false
  detail.value = null
}

onMounted(() => {
  const qSide = route.query.side
  const qStatus = route.query.status
  if (qSide === 'sell') side.value = 'sell'
  if (qStatus !== undefined && qStatus !== '' && !Number.isNaN(Number(qStatus))) {
    status.value = Number(qStatus)
  }
  load()
  loadWallet()
})
</script>

<style scoped>
.orders-page {
  padding-top: 22px;
}

.page-hd {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.page-title {
  font-size: 20px;
  font-weight: 700;
}

.page-sub {
  margin-top: 4px;
  font-size: 12px;
  color: var(--ink3);
}

.link-btn {
  font-size: 12px;
  color: var(--accent);
  background: none;
  border: none;
  cursor: pointer;
}

.link-btn:hover {
  text-decoration: underline;
}

/* 工具条：买/卖切换 + 日期 */
.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  margin-bottom: 12px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.seg {
  display: flex;
  gap: 2px;
  padding: 3px;
  background: var(--surface2);
  border-radius: 9px;
}

.seg button {
  padding: 5px 14px;
  font-size: 12.5px;
  color: var(--ink2);
  background: transparent;
  border: none;
  border-radius: 7px;
  cursor: pointer;
}

.seg button.on {
  color: var(--accent);
  font-weight: 700;
  background: var(--surface);
  box-shadow: 0 1px 4px rgba(26, 23, 18, 0.08);
}

.ranges {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-left: auto;
}

.range {
  padding: 4px 10px;
  font-size: 11.5px;
  color: var(--ink2);
  background: transparent;
  border: 1px solid transparent;
  border-radius: 999px;
  cursor: pointer;
}

.range:hover {
  color: var(--accent);
}

.range.on {
  color: var(--accent);
  background: #FFF4EF;
  border-color: #F3DCCB;
}

.custom {
  display: flex;
  align-items: center;
  gap: 6px;
  width: 100%;
  padding-top: 8px;
  border-top: 1px dashed var(--border);
}

.custom input {
  padding: 5px 8px;
  font-size: 12px;
  background: #F7F4ED;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  outline: none;
}

.custom input:focus {
  background: #fff;
  border-color: var(--accent);
}

.tilde {
  font-size: 12px;
  color: var(--ink3);
}

.mini-btn {
  padding: 5px 12px;
  font-size: 12px;
  color: #fff;
  background: var(--accent);
  border: none;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

/* 状态标签 */
.tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-bottom: 14px;
}

.tab {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 12px;
  font-size: 12.5px;
  color: var(--ink2);
  background: transparent;
  border: 1px solid transparent;
  border-radius: 999px;
  cursor: pointer;
}

.tab:hover {
  color: var(--accent);
}

.tab.on {
  color: var(--accent);
  font-weight: 700;
  background: #FFF4EF;
  border-color: #F3DCCB;
}

.count {
  min-width: 16px;
  padding: 0 4px;
  font-size: 10.5px;
  line-height: 15px;
  color: var(--accent);
  text-align: center;
  background: #fff;
  border: 1px solid #F3DCCB;
  border-radius: 8px;
}

/* 订单卡片 */
.order-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.order-card {
  padding: 0;
  overflow: hidden;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  transition: border-color 0.18s;
}

.order-card:hover {
  border-color: #C9C2B2;
}

.card-top {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 9px 14px;
  font-size: 11.5px;
  color: var(--ink3);
  background: #FBF8F1;
  border-bottom: 1px solid var(--border);
}

.no {
  font-size: 11px;
}

.sep {
  color: var(--border);
}

.status {
  margin-left: auto;
  font-size: 12px;
  font-weight: 700;
}

.status.s0 {
  color: #BA7517;
}

.status.s1 {
  color: var(--accent);
}

.status.s2 {
  color: #1F5FA5;
}

.status.s3 {
  color: var(--accent3);
}

.status.s4 {
  color: var(--ink3);
}

.card-body {
  display: grid;
  grid-template-columns: 64px minmax(0, 1fr) auto;
  gap: 12px;
  align-items: center;
  padding: 14px;
}

.thumb {
  width: 64px;
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: #F3E7D8;
  border-radius: 9px;
  cursor: pointer;
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.mark {
  font-size: 20px;
  font-weight: 700;
  color: #C9A87C;
}

.info {
  min-width: 0;
}

.name {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink);
  cursor: pointer;
}

.name:hover {
  color: var(--accent);
}

.spec {
  margin-top: 4px;
  font-size: 12px;
  color: var(--ink2);
}

.peer {
  margin-top: 5px;
  font-size: 11.5px;
  color: var(--ink3);
}

.dot {
  margin: 0 3px;
  color: var(--border);
}

.addr {
  margin-top: 2px;
  font-size: 11.5px;
  color: var(--ink3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 10px;
}

.amount {
  font-size: 11.5px;
  color: var(--ink3);
}

.amount .mono {
  font-size: 14px;
  font-weight: 700;
  color: var(--accent);
}

.ops {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 7px;
}

.btn-sm {
  padding: 5px 12px;
  font-size: 12px;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: opacity 0.15s;
}

.btn-sm:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn-sm.primary {
  color: #fff;
  background: var(--accent);
  border: 1px solid var(--accent);
}

.btn-sm.ghost {
  color: var(--ink2);
  background: var(--surface);
  border: 1px solid var(--border);
}

.btn-sm.ghost:hover {
  color: var(--accent);
  border-color: #F3DCCB;
}

.more {
  align-self: center;
  padding: 9px 22px;
  margin-top: 4px;
  font-size: 12.5px;
  color: var(--ink2);
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: 999px;
  cursor: pointer;
}

.more:hover {
  color: var(--accent);
  border-color: #F3DCCB;
}

/* 空态与错误沿用通用 widget */
.widget {
  padding: 30px;
  text-align: center;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.empty {
  font-size: 13px;
  color: var(--ink3);
}

.empty-box .btn {
  margin-top: 14px;
}

.retry {
  margin-top: 12px;
  padding: 6px 16px;
  font-size: 12px;
  color: var(--accent);
  background: #FFF4EF;
  border: 1px solid #F3DCCB;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

/* 详情弹窗 */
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
  max-width: 520px;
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
}

.dialog h3 {
  font-size: 16px;
  font-weight: 700;
}

.dialog-sub {
  margin-top: 5px;
  font-size: 11px;
  color: var(--ink3);
}

.dialog-x {
  width: 24px;
  height: 24px;
  font-size: 12px;
  color: var(--ink3);
  background: transparent;
  border: none;
  border-radius: 5px;
  cursor: pointer;
}

.dialog-x:hover {
  color: var(--accent);
  background: #FFF4EF;
}

.dialog-loading {
  padding: 30px 0;
  font-size: 12.5px;
  color: var(--ink3);
  text-align: center;
}

/* 支付密码弹窗 */
.pay-dialog {
  max-width: 380px;
}

.pay-amount {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin: 16px 0 6px;
  padding: 14px;
  background: #FBF8F1;
  border-radius: var(--radius-sm);
}

.pay-amount span {
  font-size: 12px;
  color: var(--ink2);
}

.pay-amount b {
  font-size: 22px;
  color: var(--accent);
}

.pay-balance {
  font-size: 11.5px;
  color: var(--ink3);
}

.pay-field {
  display: block;
  margin-top: 16px;
}

.pay-field span {
  display: block;
  margin-bottom: 6px;
  font-size: 12px;
  color: var(--ink2);
}

.pay-field input {
  width: 100%;
  height: 40px;
  padding: 0 12px;
  font-size: 18px;
  letter-spacing: 8px;
  color: var(--ink);
  background: #F7F4EC;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  outline: none;
}

.pay-field input:focus {
  background: #fff;
  border-color: var(--accent);
}

.pay-hint {
  margin-top: 7px;
  font-size: 11px;
  color: var(--ink3);
}

.pay-empty {
  margin-top: 14px;
  padding: 12px;
  font-size: 12.5px;
  line-height: 1.6;
  color: #A32D2D;
  background: #FCEBEB;
  border-radius: var(--radius-sm);
}

.pay-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 18px;
}

.detail-product {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px;
  margin: 14px 0;
  background: #FBF8F1;
  border-radius: var(--radius-sm);
}

.d-thumb {
  width: 46px;
  height: 46px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: #F3E7D8;
  border-radius: 8px;
}

.d-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.d-name {
  font-size: 13px;
  font-weight: 700;
}

.d-spec {
  margin-top: 3px;
  font-size: 11.5px;
  color: var(--ink3);
}

.detail-product .status {
  margin-left: auto;
}

.detail-rows {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.detail-rows > div {
  display: flex;
  gap: 10px;
  font-size: 12.5px;
}

.detail-rows dt {
  flex: none;
  width: 70px;
  color: var(--ink3);
}

.detail-rows dd {
  color: var(--ink);
  word-break: break-all;
}

.timeline {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 12px 0 0;
  margin-top: 14px;
  border-top: 1px dashed var(--border);
}

.tl-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--ink3);
}

.tl-dot {
  width: 8px;
  height: 8px;
  background: var(--border);
  border-radius: 50%;
}

.tl-row.done .tl-dot {
  background: var(--accent3);
}

.tl-row.done .tl-text {
  color: var(--ink);
}

.tl-time {
  margin-left: auto;
  font-size: 11px;
  color: var(--ink3);
}

.pay-tip {
  margin-top: 14px;
  padding: 8px 10px;
  font-size: 11px;
  color: var(--ink3);
  background: #F7F4ED;
  border-radius: var(--radius-sm);
}

@media (max-width: 720px) {
  .page-hd {
    flex-direction: column;
    align-items: flex-start;
  }

  .ranges {
    margin-left: 0;
  }

  .card-body {
    grid-template-columns: 52px minmax(0, 1fr);
  }

  .thumb {
    width: 52px;
    height: 52px;
  }

  .right {
    grid-column: 1 / -1;
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
  }
}
</style>
