<template>
  <div class="page">
    <header class="hero">
      <h1 class="hero-title">{{ greeting }}，{{ userName }}</h1>
      <p class="hero-sub">
        <span class="role-chip">{{ roleText }}</span>
        {{ home.lead }}
      </p>
    </header>

    <!-- 全角色共用功能入口 -->
    <div class="entry-row">
      <div
        v-for="entry in PUBLIC_ENTRIES"
        :key="entry.title"
        class="entry"
        @click="handleEntry(entry)"
      >
        <div class="entry-mark">{{ entry.mark }}</div>
        <div class="entry-main">
          <div class="entry-title">{{ entry.title }}</div>
          <div class="entry-desc">{{ entry.desc }}</div>
        </div>
      </div>
    </div>

    <div class="two-col">
      <!-- 左：在售商品 -->
      <div id="goods" class="main-col">
        <!-- 搜索商品 -->
        <div class="search-bar">
          <div class="search-box">
            <svg class="search-icon" viewBox="0 0 16 16" aria-hidden="true">
              <circle cx="7" cy="7" r="4.6" fill="none" stroke="currentColor" stroke-width="1.5" />
              <path d="M10.4 10.4 L14 14" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
            </svg>
            <input
              v-model="keywordInput"
              class="search-input"
              type="text"
              maxlength="30"
              aria-label="搜索商品"
              placeholder="搜索商品名或农户，如：脐橙"
              @keyup.enter="applySearch"
              @keydown.esc="clearSearch"
            />
            <button v-if="keywordInput" class="search-clear" title="清空" @click="clearSearch">×</button>
          </div>
          <button class="search-btn" @click="applySearch">搜索</button>
        </div>

        <div v-if="keyword" class="search-tip">
          正在搜索「{{ keyword }}」
          <span class="search-tip-clear" @click="clearSearch">清除</span>
        </div>

        <div class="goods-head">
          <div class="cats">
            <span
              v-for="cat in CATS"
              :key="cat"
              class="cat"
              :class="{ active: activeCat === cat }"
              @click="activeCat = cat"
            >
              {{ cat }}
            </span>
          </div>
          <span class="goods-count">
            <template v-if="loading">正在加载货源…</template>
            <template v-else-if="keyword">找到 {{ products.length }} 件</template>
            <template v-else>{{ products.length }} 件 · 最新上架在前</template>
          </span>
        </div>

        <!-- 加载骨架 -->
        <div v-if="loading" class="goods-grid">
          <div v-for="n in 6" :key="n" class="goods-card skeleton">
            <div class="goods-cover sk-cover"></div>
            <div class="goods-body">
              <div class="sk-line w70"></div>
              <div class="sk-line w45"></div>
              <div class="sk-line w55"></div>
            </div>
          </div>
        </div>

        <div v-else-if="error" class="widget">
          <p class="empty">{{ error }}</p>
          <button class="retry-btn" @click="load">重新加载</button>
        </div>

        <div v-else-if="products.length" class="goods-grid">
          <article
            v-for="p in products"
            :key="p.id"
            class="goods-card"
            @click="openDetail(p)"
          >
            <div class="goods-cover" :style="coverStyle(p.category)">
              <img
                v-if="p.cover"
                :src="p.cover"
                class="goods-img"
                alt=""
                @error="$event.target.remove()"
              />
              <span v-else class="goods-mark">{{ categoryMark(p.category) }}</span>
              <span v-if="p.hoursAgo <= 6" class="goods-new">新上架</span>
            </div>
            <div class="goods-body">
              <div class="goods-name">{{ p.name }}</div>
              <div class="goods-meta">
                <span class="meta-farmer">{{ p.farmerName || '农户' }} · {{ relTime(p.hoursAgo) }}</span>
                <span class="meta-view">浏览 {{ p.viewCount || 0 }}</span>
              </div>
              <div class="goods-calc">{{ calcText(p.price, p.unit) }}</div>
              <div class="goods-foot">
                <span class="goods-price mono">
                  ¥{{ Number(p.price).toFixed(2) }}<small>/{{ p.unit }}</small>
                </span>
                <span class="goods-stock">余 {{ p.stock }} {{ p.unit }}</span>
              </div>
            </div>
          </article>
        </div>

        <div v-else class="widget">
          <p class="empty">
            {{
              keyword
                ? `没有找到「${keyword}」相关的在售商品，换个词试试`
                : activeCat === '全部'
                  ? '还没有在售货源，农户发布并通过平台审核后会出现在这里'
                  : '该品类暂时没有在售商品'
            }}
          </p>
        </div>
      </div>

      <!-- 右：个人事务 -->
      <aside class="side-col">
        <div class="widget">
          <div class="widget-title">
            我的钱包
            <small @click="goWallet">收支流水 →</small>
          </div>
          <div class="wallet-amount mono">
            {{ wallet.loading ? '--' : thousands(wallet.balance) }}
          </div>
          <div class="wallet-sub">
            可用余额
            <span v-if="!wallet.payPasswordSet" class="wallet-warn">· 尚未设置支付密码</span>
          </div>
          <div class="wallet-mini">
            <div class="wm-cell">
              <span class="wm-k">本月入账</span>
              <b class="wm-v mono in">+{{ money(wallet.monthIn) }}</b>
            </div>
            <div class="wm-cell">
              <span class="wm-k">本月出账</span>
              <b class="wm-v mono out">-{{ money(wallet.monthOut) }}</b>
            </div>
            <div class="wm-cell">
              <span class="wm-k">待结算</span>
              <b class="wm-v mono">{{ money(wallet.pendingSettle) }}</b>
            </div>
          </div>
          <p v-if="wallet.hideRecharge" class="wallet-tip">已按偏好排除充值金额</p>
          <button class="wallet-btn" @click="goWallet">充值 / 提现</button>
        </div>

        <div class="widget">
          <div class="widget-title">
            待办事项
            <small @click="openTodo">全部 →</small>
          </div>
          <ul v-if="todos.length" class="todo-list">
            <li
              v-for="item in todos.slice(0, 3)"
              :key="item.key"
              @click="goTodo(item)"
            >
              <span class="todo-text">{{ item.label }}</span>
              <b class="todo-num">{{ item.count }}</b>
            </li>
          </ul>
          <p v-else class="empty">暂无待办事项</p>
        </div>

        <!-- 待办事项下方：交易区块 -->
        <div class="widget">
          <div class="widget-title">
            我的交易
            <small @click="goAllOrders">全部订单 →</small>
          </div>

          <div class="cart-row" @click="goCart">
            <div class="cart-left">
              <span class="cart-ico">车</span>
              <span class="cart-name">购物车</span>
              <span class="cart-note">
                {{ cartCount ? cartCount + ' 件待结算' : '还没有加入商品' }}
              </span>
            </div>
            <span class="cart-sum mono">¥{{ cartAmount }}</span>
          </div>

          <div class="order-grid">
            <div
              v-for="tab in ORDER_TABS"
              :key="tab.label"
              class="order-cell"
              @click="goOrders(tab)"
            >
              <div class="order-num mono" :class="{ zero: tab.count === 0 }">
                {{ tab.count }}
              </div>
              <div class="order-label">{{ tab.label }}</div>
            </div>
          </div>
        </div>

        <div class="widget">
          <div class="widget-title">
            平台公告
            <small @click="goAnnouncements">更多 →</small>
          </div>
          <ul v-if="announcements.length" class="notice-list">
            <li v-for="n in announcements" :key="n.id" @click="goAnnouncements">{{ n.title }}</li>
          </ul>
          <p v-else class="empty">暂无公告</p>
        </div>
      </aside>
    </div>

    <!-- 待办：全部浮窗 -->
    <div v-if="todoOpen" class="todo-mask" @click.self="todoOpen = false">
      <div class="todo-dialog">
        <div class="todo-hd">
          <h3 class="todo-h3">待办事项</h3>
          <button class="todo-x" @click="todoOpen = false">×</button>
        </div>
        <ul v-if="todos.length" class="todo-all">
          <li
            v-for="item in todos"
            :key="item.key"
            @click="goTodo(item)"
          >
            <span class="todo-text">{{ item.label }}</span>
            <span class="todo-badge">{{ item.count }}</span>
            <span class="todo-arrow">›</span>
          </li>
        </ul>
        <p v-else class="empty">暂无待办事项</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { getUser, roleName } from '../../utils/auth'
import { MENUS, menuPath, menuReady } from '../../config/menu'
import { toast } from '../../utils/toast'
import { calcText } from '../../config/unit'
import { listProducts } from '../../api/product'
import { listCart } from '../../api/cart'
import { getOrderCounts } from '../../api/order'
import { getWallet } from '../../api/wallet'
import { getHomeTodos } from '../../api/home'
import { listAnnouncements } from '../../api/announcement'
import { isHideRecharge } from '../../utils/walletPref'

const router = useRouter()
const user = ref(getUser())
const activeCat = ref('全部')

/* 待办：服务端按角色实时聚合，业务处理完自动消失 */
const todos = ref([])
const todoOpen = ref(false)

const userName = computed(() => (user.value ? user.value.name || user.value.phone : '访客'))
const roleText = computed(() => (user.value ? roleName(user.value.role) : '访客'))
const role = computed(() => (user.value ? user.value.role : 'FARMER'))

const hour = new Date().getHours()
const greeting = hour < 11 ? '早上好' : hour < 18 ? '下午好' : '晚上好'

/* ---------------- 全角色共用入口 ---------------- */
const PUBLIC_ENTRIES = [
  { mark: '货', title: '货源大厅', desc: '按品类挑当季农产品', scroll: true },
  { mark: '需', title: '需求大厅', desc: '发布或响应采购需求', path: '/demands' },
  { mark: '融', title: '融资服务', desc: '申请、审核与放款进度', menuKey: 'finance' },
  { mark: '知', title: '农业知识', desc: '种植养殖技术文章', path: '/knowledge' },
  { mark: '问', title: '在线问答', desc: '向专家提问、答疑解惑', path: '/knowledge#experts' }
]

/* ---------------- 货源大厅（真实接口 /api/product） ---------------- */
const CATS = ['全部', '粮食', '蔬菜', '水果', '禽畜', '水产']

const products = ref([])
const loading = ref(true)
const error = ref('')

/* 搜索：keywordInput 是输入框里的字，keyword 是真正提交给后端的词 */
const keywordInput = ref('')
const keyword = ref('')
let searchTimer = null

/** 输入停顿 400ms 再查，避免每敲一个字都发请求 */
watch(keywordInput, (val) => {
  if (searchTimer) clearTimeout(searchTimer)
  const next = val.trim()
  if (next === keyword.value) return
  searchTimer = setTimeout(() => {
    keyword.value = next
  }, 400)
})

/** 回车或点按钮立即生效 */
function applySearch() {
  if (searchTimer) clearTimeout(searchTimer)
  keyword.value = keywordInput.value.trim()
}

function clearSearch() {
  if (searchTimer) clearTimeout(searchTimer)
  keywordInput.value = ''
  if (keyword.value !== '') keyword.value = ''
  else load()
}

/** 切品类、改搜索词时向后端重新取，避免只筛当前这一页 */
async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await listProducts({
      category: activeCat.value === '全部' ? '' : activeCat.value,
      keyword: keyword.value
    })
    products.value = Array.isArray(data) ? data : []
  } catch (e) {
    products.value = []
    error.value = e.message || '货源加载失败'
  } finally {
    loading.value = false
  }
}

watch([activeCat, keyword], load)

const CAT_STYLE = {
  粮食: { bg: 'linear-gradient(135deg,#F4EBD7,#E3D3AC)', ink: '#8A6A2F', mark: '粮' },
  蔬菜: { bg: 'linear-gradient(135deg,#E8F1E3,#CDE3C3)', ink: '#2D7A4F', mark: '蔬' },
  水果: { bg: 'linear-gradient(135deg,#FCE9DC,#F5CFB4)', ink: '#B8590C', mark: '果' },
  禽畜: { bg: 'linear-gradient(135deg,#F8EBDD,#EAD2BB)', ink: '#95602C', mark: '禽' },
  水产: { bg: 'linear-gradient(135deg,#E5EFF5,#C7DDE9)', ink: '#2D5D7A', mark: '水' }
}

function coverStyle(category) {
  const s = CAT_STYLE[category] || CAT_STYLE['蔬菜']
  return { background: s.bg, color: s.ink }
}

function categoryMark(category) {
  return (CAT_STYLE[category] || CAT_STYLE['蔬菜']).mark
}

function relTime(hours) {
  if (hours < 1) return '刚刚上架'
  if (hours < 24) return hours + ' 小时前上架'
  if (hours < 48) return '昨天上架'
  return Math.floor(hours / 24) + ' 天前上架'
}

/* ---------------- 购物车（真实接口 /api/cart） ---------------- */
const cartCount = ref(0)
const cartAmount = ref('0.00')

async function loadCart() {
  try {
    const data = await listCart()
    cartCount.value = data.totalCount || 0
    cartAmount.value = Number(data.totalAmount || 0).toFixed(2)
  } catch (e) {
    // 购物车加载失败不影响首页主体，保持 0 即可
    cartCount.value = 0
    cartAmount.value = '0.00'
  }
}

function goCart() {
  router.push('/cart')
}

/* ---------------- 我的钱包（真实接口 /api/wallet） ---------------- */
const wallet = reactive({
  loading: true,
  balance: 0,
  monthIn: 0,
  monthOut: 0,
  pendingSettle: 0,
  payPasswordSet: true,
  hideRecharge: false
})

async function loadWallet() {
  try {
    // 口径跟着钱包页的「查看充值」开关走，两处数字才对得上
    const data = await getWallet(isHideRecharge())
    Object.assign(wallet, {
      balance: data.balance || 0,
      monthIn: data.monthIn || 0,
      monthOut: data.monthOut || 0,
      pendingSettle: data.pendingSettle || 0,
      payPasswordSet: !!data.payPasswordSet,
      hideRecharge: !!data.hideRecharge
    })
  } catch (e) {
    // 钱包加载失败不影响首页主体，金额保持 0
  } finally {
    wallet.loading = false
  }
}

function goWallet() {
  router.push('/wallet')
}

function money(v) {
  return Number(v || 0).toFixed(2)
}

function thousands(v) {
  return Number(v || 0).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

/* ---------------- 我的交易：真实订单计数 ---------------- */
const orderCounts = ref({ buy: {}, sell: {} })

const ORDER_TABS = computed(() => {
  const buy = orderCounts.value.buy || {}
  const sell = orderCounts.value.sell || {}
  const isFarmer = role.value === 'FARMER'
  return [
    { label: '待付款', count: buy.waitPay || 0, side: 'buy', status: 0 },
    {
      label: '待发货',
      // 农户看「我卖出的」里待发货的单，其他人看自己买到的还在等卖家发货
      count: isFarmer ? sell.waitShip || 0 : buy.waitShip || 0,
      side: isFarmer ? 'sell' : 'buy',
      status: 1
    },
    { label: '待收货', count: buy.waitReceive || 0, side: 'buy', status: 2 },
    { label: '已完成', count: buy.finished || 0, side: 'buy', status: 3 }
  ]
})

async function loadOrderCounts() {
  try {
    const data = await getOrderCounts()
    orderCounts.value = data || { buy: {}, sell: {} }
  } catch (e) {
    // 订单接口失败不影响首页主体，数字保持 0
  }
}

function goOrders(tab) {
  router.push({ path: '/orders', query: { side: tab.side, status: tab.status } })
}

function goAllOrders() {
  router.push('/orders')
}

/* ---------------- 各角色引导语与待办 ---------------- */
/* 平台公告：后端只回「显示中」的公告，主页最多展示前 3 条 */
const announcements = ref([])

async function loadAnnouncements() {
  try {
    const data = await listAnnouncements()
    announcements.value = (data || []).slice(0, 3)
  } catch (e) {
    announcements.value = []
  }
}

function goAnnouncements() {
  router.push('/announcements')
}

const ROLE_HOME = {
  FARMER: {
    lead: '今天也把地里的收成卖个好价钱',
    todos: ['2 笔订单待发货', '1 笔融资申请待补充土地承包合同', '1 条专家答疑回复未读']
  },
  INVESTOR: {
    lead: '看看今天要采购点什么',
    todos: ['2 条采购需求收到报价', '1 笔订单待收货', '3 个货源新上架']
  },
  FUNDER: {
    lead: '今天有几笔融资申请待审',
    todos: ['3 笔融资申请待审核', '1 笔放款待确认', '2 笔还款即将到期']
  },
  EXPERT: {
    lead: '农户的技术问题在等你',
    todos: ['2 条农户提问待答复', '1 场线下指导待确认', '1 篇知识文章待发布']
  },
  ADMIN: {
    lead: '平台整体运行情况',
    todos: ['5 个新用户待审核', '3 件商品待上架审核', '2 条用户投诉待处理']
  }
}

const home = computed(() => ROLE_HOME[role.value] || ROLE_HOME.FARMER)

/* ---------------- 交互 ---------------- */
function handleEntry(entry) {
  if (entry.menuKey) {
    const menu = MENUS.find((m) => m.key === entry.menuKey)
    const target = menu ? menuPath(menu, role.value) : null
    if (!menu || !target) {
      toast('「' + entry.title + '」仅对农户与资金方开放', 'info')
      return
    }
    if (!menuReady(menu, role.value)) {
      toast('「' + entry.title + '」模块还在开发中', 'info')
      return
    }
    router.push(target)
    return
  }
  if (entry.path) {
    router.push(entry.path)
    return
  }
  if (entry.scroll) {
    const el = document.getElementById('goods')
    if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
    return
  }
  toast('「' + entry.title + '」模块还在开发中', 'info')
}

function openDetail(product) {
  router.push('/product/' + product.id)
}

function handleTask(title) {
  toast('「' + title + '」模块还在开发中', 'info')
}

/* ---------------- 待办 ---------------- */
async function loadTodos() {
  try {
    const data = await getHomeTodos()
    // 只展示真正待处理的事项，数量为 0 的不显示
    todos.value = Array.isArray(data) ? data.filter((i) => i.count > 0) : []
  } catch (e) {
    // 待办加载失败不影响主页其它模块
    todos.value = []
  }
}

function openTodo() {
  todoOpen.value = true
}

function goTodo(item) {
  todoOpen.value = false
  if (item && item.path) router.push(item.path)
}

onMounted(() => {
  user.value = getUser()
  load()
  loadCart()
  loadOrderCounts()
  loadWallet()
  loadTodos()
  loadAnnouncements()
})
</script>

<style scoped>
.hero {
  padding: 26px 0 0;
}

.hero-title {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.hero-sub {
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

/* 共用入口 */
.entry-row {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 12px;
  margin-top: 20px;
}

.entry {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 13px 12px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  cursor: pointer;
  transition: all 0.2s;
}

.entry:hover {
  border-color: var(--accent);
  box-shadow: var(--shadow-lg);
  transform: translateY(-2px);
}

.entry-mark {
  flex: none;
  width: 34px;
  height: 34px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
  color: var(--accent);
  background: #FFF4EF;
  border-radius: var(--radius-sm);
}

.entry-title {
  font-size: 13px;
  font-weight: 700;
  white-space: nowrap;
}

.entry-desc {
  margin-top: 2px;
  font-size: 11px;
  color: var(--ink3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 双栏 */
.two-col {
  display: grid;
  grid-template-columns: 1fr 300px;
  gap: 20px;
  margin-top: 24px;
  align-items: start;
}

.main-col {
  min-width: 0;
  scroll-margin-top: 76px;
}

.side-col {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

/* 商品区 */
/* 搜索商品 */
.search-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}

.search-box {
  position: relative;
  flex: 1;
  display: flex;
  align-items: center;
  height: 40px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  transition: border-color 0.18s;
}

.search-box:focus-within {
  border-color: var(--accent);
}

.search-icon {
  position: absolute;
  left: 12px;
  width: 15px;
  height: 15px;
  color: var(--ink3);
  pointer-events: none;
}

.search-input {
  flex: 1;
  min-width: 0;
  height: 100%;
  padding: 0 34px 0 36px;
  background: transparent;
  border: none;
  outline: none;
  font-size: 13px;
  color: var(--ink);
}

.search-input::placeholder {
  color: var(--ink3);
}

.search-clear {
  position: absolute;
  right: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  padding: 0;
  font-size: 15px;
  line-height: 1;
  color: var(--ink3);
  background: transparent;
  border: none;
  border-radius: 50%;
  cursor: pointer;
}

.search-clear:hover {
  color: var(--ink);
  background: var(--surface2);
}

.search-btn {
  height: 40px;
  padding: 0 20px;
  font-size: 13px;
  font-weight: 700;
  color: #fff;
  background: var(--accent);
  border: none;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: opacity 0.16s;
}

.search-btn:hover {
  opacity: 0.88;
}

.search-tip {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: -2px 0 10px;
  font-size: 12px;
  color: var(--ink2);
}

.search-tip-clear {
  color: var(--accent);
  cursor: pointer;
}

.search-tip-clear:hover {
  text-decoration: underline;
}

.goods-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: 11px;
  margin-bottom: 13px;
  border-bottom: 1px solid var(--border);
}

.cats {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.cat {
  padding: 5px 13px;
  font-size: 13px;
  color: var(--ink2);
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.16s;
  white-space: nowrap;
}

.cat:hover {
  background: var(--surface2);
  color: var(--ink);
}

.cat.active {
  background: var(--accent);
  color: #fff;
  font-weight: 700;
}

.goods-count {
  margin-left: auto;
  font-size: 11px;
  color: var(--ink3);
  white-space: nowrap;
}

.goods-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(196px, 1fr));
  gap: 14px;
}

.goods-card {
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  overflow: hidden;
  cursor: pointer;
  transition: all 0.2s;
}

.goods-card:hover {
  border-color: var(--accent);
  box-shadow: var(--shadow-lg);
  transform: translateY(-2px);
}

.goods-cover {
  position: relative;
  height: 118px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.goods-mark {
  font-size: 40px;
  font-weight: 700;
  opacity: 0.35;
  user-select: none;
}

.goods-img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.goods-new {
  position: absolute;
  top: 9px;
  left: 9px;
  padding: 1px 7px;
  font-size: 10px;
  font-weight: 700;
  color: var(--accent);
  background: rgba(255, 253, 248, 0.92);
  border-radius: 3px;
}

.goods-body {
  padding: 11px 12px 13px;
}

.goods-name {
  font-size: 14px;
  font-weight: 700;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.goods-meta {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-top: 3px;
  font-size: 11px;
  color: var(--ink3);
}

.meta-farmer {
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.meta-view {
  flex: none;
  color: #A9A191;
}

.goods-foot {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: 9px;
}

.goods-calc {
  margin-top: 5px;
  font-size: 11px;
  color: var(--accent2);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.goods-price {
  font-size: 16px;
  font-weight: 700;
  color: var(--accent);
}

.goods-price small {
  margin-left: 1px;
  font-size: 10px;
  font-weight: 400;
  color: var(--ink3);
}

.goods-stock {
  font-size: 11px;
  color: var(--ink3);
}

/* 加载骨架：接口没回来前先占位，避免列表跳动 */
.skeleton {
  pointer-events: none;
}

.skeleton:hover {
  transform: none;
  border-color: var(--border);
  box-shadow: none;
}

.sk-cover {
  background: linear-gradient(90deg, #F1ECE1, #E7E0D0, #F1ECE1);
  background-size: 200% 100%;
  animation: sk 1.2s linear infinite;
}

.sk-line {
  height: 9px;
  margin-top: 9px;
  background: #F1ECE1;
  border-radius: 3px;
}

.sk-line.w70 {
  width: 70%;
}

.sk-line.w45 {
  width: 45%;
}

.sk-line.w55 {
  width: 55%;
}

@keyframes sk {
  0% {
    background-position: 200% 0;
  }
  100% {
    background-position: -200% 0;
  }
}

.retry-btn {
  display: block;
  padding: 7px 18px;
  margin: 0 auto 2px;
  font-size: 12px;
  color: var(--accent);
  background: #FFF4EF;
  border: 1px solid #F3D6C7;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.retry-btn:hover {
  border-color: var(--accent);
}

/* 钱包 */
.wallet-amount {
  margin: 4px 0 3px;
  font-size: 28px;
  font-weight: 700;
  color: var(--accent);
}

.wallet-sub {
  margin-bottom: 10px;
  font-size: 11px;
  color: var(--ink3);
}

.wallet-warn {
  color: var(--accent3);
}

.wallet-mini {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 6px;
  padding: 9px 0 2px;
  margin-bottom: 2px;
  border-top: 1px dashed var(--border);
}

.wm-cell {
  min-width: 0;
}

.wm-k {
  display: block;
  font-size: 10px;
  color: var(--ink3);
}

.wm-v {
  display: block;
  margin-top: 2px;
  font-size: 12px;
  font-weight: 700;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.in {
  color: var(--accent);
}

.out {
  color: var(--accent3);
}

.wallet-tip {
  margin-bottom: 8px;
  font-size: 10px;
  color: var(--ink3);
}

.wallet-btn {
  width: 100%;
  padding: 9px;
  font-size: 13px;
  color: #fff;
  background: var(--accent);
  border: none;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: opacity 0.18s;
}

.wallet-btn:hover {
  opacity: 0.88;
}

/* 待办 */
.todo-list {
  list-style: none;
}

.todo-list li {
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 0 0 15px;
  margin-bottom: 10px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--ink2);
  cursor: pointer;
}
.todo-list .todo-text {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.todo-list .todo-num {
  color: var(--accent);
  font-weight: 700;
}

/* 待办：全部浮窗 */
.todo-mask {
  position: fixed;
  inset: 0;
  z-index: 200;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background: rgba(40, 30, 20, 0.38);
}
.todo-dialog {
  width: 440px;
  max-width: 100%;
  max-height: 72vh;
  display: flex;
  flex-direction: column;
  padding: 18px 20px 14px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-lg);
}
.todo-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}
.todo-h3 {
  font-size: 16px;
  font-weight: 700;
}
.todo-x {
  width: 26px;
  height: 26px;
  font-size: 18px;
  line-height: 1;
  color: var(--ink3);
  background: transparent;
  border: none;
  border-radius: 50%;
  cursor: pointer;
}
.todo-x:hover {
  color: var(--ink);
  background: var(--surface2);
}
.todo-all {
  list-style: none;
  overflow-y: auto;
}
.todo-all li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 6px;
  border-bottom: 1px dashed var(--border);
  cursor: pointer;
}
.todo-all li:last-child {
  border-bottom: none;
}
.todo-all li:hover {
  background: #fff4ef;
}
.todo-all .todo-text {
  flex: 1;
  font-size: 13px;
  color: var(--ink);
}
.todo-badge {
  min-width: 22px;
  height: 20px;
  padding: 0 6px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
  background: var(--accent);
  border-radius: 10px;
}
.todo-arrow {
  font-size: 16px;
  color: var(--ink3);
}


.todo-list li:last-child {
  margin-bottom: 0;
}

.todo-list li::before {
  content: "";
  position: absolute;
  left: 2px;
  top: 7px;
  width: 5px;
  height: 5px;
  background: var(--accent2);
  border-radius: 50%;
}

.todo-list li:hover {
  color: var(--accent);
}

/* 我的交易 */
.cart-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  margin-bottom: 10px;
  background: #FFF4EF;
  border: 1px solid #F3D6C7;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: border-color 0.18s;
}

.cart-row:hover {
  border-color: var(--accent);
}

.cart-left {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.cart-ico {
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  font-weight: 700;
  color: #fff;
  background: var(--accent);
  border-radius: 4px;
}

.cart-name {
  font-size: 12px;
  font-weight: 700;
}

.cart-note {
  font-size: 11px;
  color: var(--ink3);
}

.cart-sum {
  font-size: 13px;
  font-weight: 700;
  color: var(--accent);
}

.order-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 6px;
}

.order-cell {
  padding: 9px 2px 7px;
  text-align: center;
  background: #F7F4EC;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: background 0.16s;
}

.order-cell:hover {
  background: #F1EBDE;
}

.order-num {
  font-size: 17px;
  font-weight: 700;
  color: var(--accent);
  line-height: 1.2;
}

.order-num.zero {
  color: var(--ink3);
}

.order-label {
  margin-top: 2px;
  font-size: 11px;
  color: var(--ink2);
  white-space: nowrap;
}

/* 公告 */
.notice-list {
  list-style: none;
}

.notice-list li {
  position: relative;
  padding-left: 13px;
  margin-bottom: 9px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--ink2);
}

.notice-list li:last-child {
  margin-bottom: 0;
}

.notice-list li::before {
  content: "";
  position: absolute;
  left: 0;
  top: 7px;
  width: 4px;
  height: 4px;
  background: var(--accent2);
  border-radius: 50%;
}

@media (max-width: 1000px) {
  .entry-row {
    grid-template-columns: repeat(3, 1fr);
  }

  .two-col {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .entry-row {
    grid-template-columns: repeat(2, 1fr);
  }

  .hero-title {
    font-size: 19px;
  }

  .goods-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

/* 质感增强：纯视觉，不改变布局与交互 */
.goods-img {
  transition: transform 0.35s var(--ease);
}

.goods-card:hover .goods-img {
  transform: scale(1.05);
}

.entry-mark {
  background: linear-gradient(135deg, #FFF4EF, #FBE6D7);
}
</style>
