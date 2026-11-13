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
          <span class="goods-count">{{ filtered.length }} 件 · 最新上架在前</span>
        </div>

        <div v-if="filtered.length" class="goods-grid">
          <article
            v-for="p in filtered"
            :key="p.id"
            class="goods-card"
            @click="handleGoods(p)"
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
              <div class="goods-meta">{{ p.origin }} · {{ relTime(p.hoursAgo) }}</div>
              <div class="goods-calc">{{ calcText(p.price, p.unit) }}</div>
              <div class="goods-foot">
                <span class="goods-price mono">
                  ¥{{ p.price.toFixed(2) }}<small>/{{ p.unit }}</small>
                </span>
                <span class="goods-stock">余 {{ p.stock }} {{ p.unit }}</span>
              </div>
            </div>
          </article>
        </div>

        <div v-else class="widget">
          <p class="empty">该品类暂时没有在售商品</p>
        </div>
      </div>

      <!-- 右：个人事务 -->
      <aside class="side-col">
        <div class="widget">
          <div class="widget-title">我的钱包</div>
          <div class="wallet-amount mono">--</div>
          <div class="wallet-sub">接入钱包接口后显示可用余额</div>
          <button class="wallet-btn" @click="handleTask('钱包')">查看收支流水</button>
        </div>

        <div class="widget">
          <div class="widget-title">
            待办事项
            <small @click="handleTask('待办')">全部 →</small>
          </div>
          <ul v-if="home.todos.length" class="todo-list">
            <li v-for="item in home.todos" :key="item" @click="handleTask('待办')">
              {{ item }}
            </li>
          </ul>
          <p v-else class="empty">暂时没有待办事项</p>
        </div>

        <!-- 待办事项下方：交易区块 -->
        <div class="widget">
          <div class="widget-title">
            我的交易
            <small @click="handleTask('订单')">全部订单 →</small>
          </div>

          <div class="cart-row" @click="handleTask('购物车')">
            <div class="cart-left">
              <span class="cart-ico">车</span>
              <span class="cart-name">购物车</span>
              <span class="cart-note">{{ cartCount }} 件待结算</span>
            </div>
            <span class="cart-sum mono">¥{{ cartAmount }}</span>
          </div>

          <div class="order-grid">
            <div
              v-for="tab in ORDER_TABS"
              :key="tab.label"
              class="order-cell"
              @click="handleTask(tab.label)"
            >
              <div class="order-num mono" :class="{ zero: tab.count === 0 }">
                {{ tab.count }}
              </div>
              <div class="order-label">{{ tab.label }}</div>
            </div>
          </div>
        </div>

        <div class="widget">
          <div class="widget-title">平台公告</div>
          <ul class="notice-list">
            <li v-for="n in notices" :key="n">{{ n }}</li>
          </ul>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import { getUser, roleName } from '../../utils/auth'
import { toast } from '../../utils/toast'
import { calcText } from '../../config/unit'

const user = ref(getUser())
const activeCat = ref('全部')

const userName = computed(() => (user.value ? user.value.name || user.value.phone : '访客'))
const roleText = computed(() => (user.value ? roleName(user.value.role) : '访客'))
const role = computed(() => (user.value ? user.value.role : 'FARMER'))

const hour = new Date().getHours()
const greeting = hour < 11 ? '早上好' : hour < 18 ? '下午好' : '晚上好'

/* ---------------- 全角色共用入口 ---------------- */
const PUBLIC_ENTRIES = [
  { mark: '货', title: '货源大厅', desc: '按品类挑当季农产品', scroll: true },
  { mark: '需', title: '需求大厅', desc: '发布或响应采购需求' },
  { mark: '融', title: '融资服务', desc: '申请、审核与放款进度' },
  { mark: '知', title: '农业知识', desc: '种植养殖技术文章' },
  { mark: '问', title: '在线问答', desc: '向专家提问、答疑解惑' }
]

/* ---------------- 商品（占位数据，待 /api/product 接口完成后替换） ---------------- */
const CATS = ['全部', '粮食', '蔬菜', '水果', '禽畜', '水产']

const PRODUCTS = [
  { id: 'P001', name: '赣南脐橙', category: '水果', price: 4.2, unit: '斤', stock: 800, origin: '江西赣州', farmer: '李建国', hoursAgo: 1 },
  { id: 'P002', name: '本地小油菜', category: '蔬菜', price: 1.8, unit: '把', stock: 260, origin: '山东寿光', farmer: '李建国', hoursAgo: 3 },
  { id: 'P003', name: '散养土鸡蛋', category: '禽畜', price: 12.5, unit: '斤', stock: 150, origin: '河北保定', farmer: '王技术', hoursAgo: 5 },
  { id: 'P004', name: '五常稻花香大米', category: '粮食', price: 6.8, unit: '斤', stock: 1200, origin: '黑龙江五常', farmer: '李建国', hoursAgo: 9 },
  { id: 'P005', name: '洪湖清水小龙虾', category: '水产', price: 28, unit: '斤', stock: 90, origin: '湖北洪湖', farmer: '陈明', hoursAgo: 14 },
  { id: 'P006', name: '烟台红富士苹果', category: '水果', price: 3.6, unit: '斤', stock: 640, origin: '山东烟台', farmer: '李建国', hoursAgo: 22 },
  { id: 'P007', name: '新鲜莲藕', category: '蔬菜', price: 3.2, unit: '斤', stock: 320, origin: '湖北荆州', farmer: '王技术', hoursAgo: 30 },
  { id: 'P008', name: '土鸡整只（冰鲜）', category: '禽畜', price: 22, unit: '只', stock: 60, origin: '安徽六安', farmer: '李建国', hoursAgo: 40 },
  { id: 'P009', name: '东北黏玉米', category: '粮食', price: 2.5, unit: '个', stock: 900, origin: '吉林松原', farmer: '李建国', hoursAgo: 55 },
  { id: 'P010', name: '洞庭湖草鱼', category: '水产', price: 9.5, unit: '斤', stock: 180, origin: '湖南岳阳', farmer: '陈明', hoursAgo: 72 }
]

const filtered = computed(() =>
  PRODUCTS.filter((p) => activeCat.value === '全部' || p.category === activeCat.value).sort(
    (a, b) => a.hoursAgo - b.hoursAgo
  )
)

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

/* ---------------- 交易占位数据 ---------------- */
const cartCount = 3
const cartAmount = '86.50'
const ORDER_TABS = [
  { label: '待付款', count: 1 },
  { label: '待发货', count: 2 },
  { label: '待收货', count: 0 },
  { label: '已完成', count: 5 }
]

/* ---------------- 各角色引导语与待办 ---------------- */
const notices = [
  '融资申请需上传土地承包合同与近半年银行流水',
  '商品发布后需平台审核通过才会在货源大厅展示',
  '线下预约确认后请按时到场，爽约将影响信用记录'
]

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
  if (entry.scroll) {
    const el = document.getElementById('goods')
    if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
    return
  }
  toast('「' + entry.title + '」模块还在开发中', 'info')
}

function handleGoods(product) {
  toast('「' + product.name + '」商品详情还在开发中', 'info')
}

function handleTask(title) {
  toast('「' + title + '」模块还在开发中', 'info')
}

onMounted(() => {
  user.value = getUser()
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
  margin-top: 3px;
  font-size: 11px;
  color: var(--ink3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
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

/* 钱包 */
.wallet-amount {
  margin: 4px 0 3px;
  font-size: 28px;
  font-weight: 700;
  color: var(--accent);
}

.wallet-sub {
  margin-bottom: 14px;
  font-size: 11px;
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
  padding: 0 0 0 15px;
  margin-bottom: 10px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--ink2);
  cursor: pointer;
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
</style>
