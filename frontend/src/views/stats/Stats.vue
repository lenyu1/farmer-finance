<template>
  <div class="page">
    <!-- 标题区 + 时间筛选 -->
    <header class="hero">
      <div class="hero-left">
        <h1 class="hero-title">{{ title }}</h1>
        <p class="hero-sub">
          <span class="role-chip">{{ roleText }}</span>
          {{ lead }}
        </p>
      </div>
      <div class="range-switch">
        <span
          v-for="r in RANGES"
          :key="r.value"
          class="range-item"
          :class="{ active: days === r.value }"
          @click="switchRange(r.value)"
        >
          {{ r.label }}
        </span>
      </div>
      <div class="type-switch">
        <span
          v-for="t in TYPES"
          :key="t.value"
          class="type-item"
          :class="{ active: type === t.value }"
          @click="switchType(t.value)"
        >
          {{ t.label }}
        </span>
      </div>
    </header>

    <!-- 加载 / 错误态 -->
    <div v-if="loading" class="widget">
      <div class="kpi-grid">
        <div v-for="n in 4" :key="n" class="kpi-card skeleton-card">
          <div class="sk-line w60"></div>
          <div class="sk-line w80 tall"></div>
        </div>
      </div>
      <p class="empty">正在汇总经营数据…</p>
    </div>

    <div v-else-if="error" class="widget">
      <p class="empty">{{ error }}</p>
      <button class="retry-btn" @click="load">重新加载</button>
    </div>

    <template v-else>
      <!-- 第一行：KPI 大数字卡 -->
      <div class="kpi-grid">
        <div
          v-for="k in kpis"
          :key="k.label"
          class="kpi-card"
        >
          <div class="kpi-label">{{ k.label }}</div>
          <div class="kpi-value mono" :style="{ color: k.color || 'var(--accent)' }">
            {{ k.prefix || '' }}{{ formatNum(k.value) }}{{ k.suffix || '' }}
          </div>
          <div v-if="k.sub" class="kpi-sub">{{ k.sub }}</div>
        </div>
      </div>

      <!-- 第二行：折线趋势 + 环形占比 -->
      <div class="chart-row">
        <div class="widget chart-main">
          <div class="widget-title">
            {{ typeLabel }}趋势
            <small>{{ rangeLabel }}</small>
          </div>
          <div ref="trendRef" class="chart-box"></div>
        </div>

        <div class="widget chart-side">
          <div class="widget-title">{{ sideTitle }}</div>
          <div ref="pieRef" class="chart-box"></div>
        </div>
      </div>

      <!-- 第三行：Top 排行 + 库存预警 -->
      <div class="chart-row">
        <div class="widget chart-main">
          <div class="widget-title">{{ typeLabel }}排行 TOP{{ rank.length }}</div>
          <ul v-if="rank.length" class="rank-list">
            <li v-for="(r, i) in rank" :key="r.name" class="rank-item">
              <span class="rank-no" :class="'no-' + (i + 1)">{{ i + 1 }}</span>
              <span class="rank-name">{{ r.name }}</span>
              <span class="rank-cat">{{ r.category }}</span>
              <span class="rank-bar">
                <i :style="{ width: barWidth(r, rank) }"></i>
              </span>
              <span class="rank-val mono">{{ r.cnt }}</span>
            </li>
          </ul>
          <p v-else class="empty">暂无{{ typeLabel }}数据</p>
        </div>

        <div class="widget chart-side">
          <div class="widget-title">{{ lowStockTitle }}</div>
          <ul v-if="lowStock.length" class="stock-list">
            <li v-for="s in lowStock" :key="s.name" class="stock-item">
              <div class="stock-main">
                <span class="stock-name">{{ s.name }}</span>
                <span class="stock-meta">{{ s.category }} · 余 {{ s.stock }} {{ s.unit }}</span>
              </div>
              <span class="tag tag-wait">库存紧张</span>
            </li>
          </ul>
          <p v-else class="empty">库存充足，无需补货</p>
        </div>
      </div>

      <!-- 资金方/管理员额外：融资状态分布 -->
      <div v-if="financeStatus.length" class="widget finance-block">
        <div class="widget-title">融资申请分布</div>
        <div ref="financeRef" class="chart-box finance-chart"></div>
      </div>

      <!-- 管理员额外：待办 -->
      <div v-if="todo.length" class="widget todo-block">
        <div class="widget-title">待办事项</div>
        <div class="todo-grid">
          <div
            v-for="t in todo"
            :key="t.label"
            class="todo-cell"
            @click="goTodo(t)"
          >
            <div class="todo-num mono">{{ t.count }}</div>
            <div class="todo-label">{{ t.label }}</div>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts/core'
import { LineChart, BarChart, PieChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { getUser, roleName } from '../../utils/auth'
import { getDashboard } from '../../api/stats'

echarts.use([LineChart, BarChart, PieChart, GridComponent, TooltipComponent, LegendComponent, CanvasRenderer])

const router = useRouter()
const user = ref(getUser())
const role = computed(() => (user.value ? user.value.role : 'FARMER'))
const roleText = computed(() => (user.value ? roleName(user.value.role) : '访客'))

const RANGES = [
  { value: 7, label: '近7天' },
  { value: 30, label: '近30天' },
  { value: 90, label: '近90天' }
]

const TYPES = [
  { value: 'sale', label: '收入' },
  { value: 'purchase', label: '支出' }
]

const loading = ref(true)
const error = ref('')
const days = ref(30)
const type = ref('sale')
const data = ref(null)

const trendRef = ref(null)
const pieRef = ref(null)
const financeRef = ref(null)
let trendChart = null
let pieChart = null
let financeChart = null

/* ---------------- 标题与引导 ---------------- */
const ROLE_META = {
  FARMER: { title: '我的经营', lead: '一屏看懂我的收成与销路' },
  INVESTOR: { title: '我的采购', lead: '采购规模与品类偏好一目了然' },
  FUNDER: { title: '我的交易', lead: '买卖流水与融资进度跟踪' },
  EXPERT: { title: '我的交易', lead: '买卖流水与答疑数据一览' },
  ADMIN: { title: '平台总览', lead: '全平台运营数据实时汇总' }
}

const title = computed(() => (ROLE_META[role.value] || ROLE_META.FARMER).title)
const lead = computed(() => (ROLE_META[role.value] || ROLE_META.FARMER).lead)
const rangeLabel = computed(() => '近 ' + days.value + ' 天')
const typeLabel = computed(() => (type.value === 'purchase' ? '支出' : '收入'))
const isPurchase = computed(() => type.value === 'purchase')

const sideTitle = computed(() =>
  role.value === 'ADMIN' ? '身份占比' : (isPurchase.value ? '支出品类占比' : '收入品类占比')
)
const lowStockTitle = computed(() =>
  role.value === 'FARMER' ? '库存预警' : '最近成交'
)

/* ---------------- KPI 卡装配 ---------------- */
const kpis = computed(() => {
  const o = data.value?.overview || {}
  switch (role.value) {
    case 'ADMIN':
      return [
        { label: '注册用户', value: o.totalUser },
        { label: '在售商品', value: o.onlineProduct },
        { label: '累计订单', value: o.totalOrder },
        { label: '成交金额', value: o.totalAmount, prefix: '¥', color: 'var(--accent)' },
        { label: '放款总额', value: o.totalLoan, prefix: '¥', color: 'var(--accent)' },
        { label: '待审商品', value: o.pendingProduct, color: 'var(--accent2)' }
      ]
    case 'FUNDER':
    case 'EXPERT':
    case 'INVESTOR':
    case 'FARMER':
    default:
      return [
        { label: isPurchase.value ? '累计支出额' : '累计收入额', value: o.totalAmount, prefix: '¥', color: 'var(--accent)' },
        { label: isPurchase.value ? '支出订单' : '收入订单', value: o.totalOrder },
        { label: isPurchase.value ? '累计支出量' : '累计收入量', value: o.totalCount },
        { label: isPurchase.value ? '待收货' : '待发货', value: o.pendingCount, color: 'var(--accent2)' }
      ]
  }
})

const rank = computed(() => data.value?.rank || [])
const lowStock = computed(() => data.value?.lowStock || [])
const todo = computed(() => data.value?.todo || [])
const financeStatus = computed(() => data.value?.financeStatus || [])

/* ---------------- 图表渲染 ---------------- */
const CAT_COLORS = {
  粮食: '#8A6A2F',
  蔬菜: '#2D7A4F',
  水果: '#B8590C',
  禽畜: '#95602C',
  水产: '#2D5D7A',
  其他: '#9C9589'
}

function catColor(name) {
  return CAT_COLORS[name] || '#C8440A'
}

function renderTrend() {
  const list = data.value?.trend || []
  if (!trendRef.value) return
  if (!trendChart) trendChart = echarts.init(trendRef.value)

  if (!list.length) {
    // 无数据：清空并显示空态提示
    trendChart.clear()
    trendChart.setOption({
      title: {
        text: '暂无' + typeLabel.value + '数据',
        left: 'center',
        top: 'middle',
        textStyle: { color: '#9C9589', fontSize: 13, fontWeight: 'normal' }
      }
    })
    return
  }

  const hasAmount = list.some((d) => d.amount !== undefined)
  const series = []
  const yAxis = []

  if (hasAmount) {
    yAxis.push({ type: 'value', name: '成交额(¥)', position: 'left', axisLabel: { color: '#9C9589' }, splitLine: { lineStyle: { color: '#EDE9DF' } } })
    series.push({
      name: '成交额',
      type: 'line',
      smooth: true,
      data: list.map((d) => d.amount),
      itemStyle: { color: '#C8440A' },
      lineStyle: { width: 2.5, color: '#C8440A' },
      areaStyle: { color: 'rgba(200,68,10,0.08)' }
    })
  }
  yAxis.push({ type: 'value', name: '订单数', position: 'right', axisLabel: { color: '#9C9589' }, splitLine: { show: false } })
  series.push({
    name: '订单数',
    type: 'bar',
    barMaxWidth: 18,
    data: list.map((d) => d.cnt),
    itemStyle: { color: '#E8A030', borderRadius: [4, 4, 0, 0] }
  })

  trendChart.setOption({
    grid: { left: 10, right: 10, top: 40, bottom: 8, containLabel: true },
    tooltip: { trigger: 'axis' },
    legend: { top: 0, textStyle: { color: '#5C574E', fontSize: 11 } },
    xAxis: {
      type: 'category',
      data: list.map((d) => d.day),
      axisLine: { lineStyle: { color: '#D8D2C4' } },
      axisLabel: { color: '#9C9589', fontSize: 10 }
    },
    yAxis,
    series
  })
}

function renderPie() {
  const roleDist = data.value?.roleDist
  const category = data.value?.category
  let items = []
  if (role.value === 'ADMIN' && roleDist && roleDist.length) {
    items = roleDist.map((r) => ({ name: r.name, value: r.value }))
  } else if (category && category.length) {
    items = category.map((c) => ({ name: c.category, value: c.cnt }))
  }
  if (!pieRef.value) {
    if (pieChart) pieChart.clear()
    return
  }
  if (!pieChart) pieChart = echarts.init(pieRef.value)

  if (!items.length) {
    // 无数据：清空并显示空态提示
    pieChart.clear()
    pieChart.setOption({
      title: {
        text: '暂无' + typeLabel.value + '数据',
        left: 'center',
        top: 'middle',
        textStyle: { color: '#9C9589', fontSize: 13, fontWeight: 'normal' }
      }
    })
    return
  }

  pieChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, textStyle: { color: '#5C574E', fontSize: 11 } },
    color: items.map((i) => catColor(i.name)),
    series: [
      {
        type: 'pie',
        radius: ['45%', '68%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#FFFDF8', borderWidth: 2 },
        label: { show: false },
        data: items
      }
    ]
  })
}

function renderFinance() {
  if (!financeRef.value || !financeStatus.value.length) return
  if (!financeChart) financeChart = echarts.init(financeRef.value)

  financeChart.setOption({
    grid: { left: 10, right: 10, top: 20, bottom: 8, containLabel: true },
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: financeStatus.value.map((f) => f.name),
      axisLine: { lineStyle: { color: '#D8D2C4' } },
      axisLabel: { color: '#9C9589', fontSize: 11 }
    },
    yAxis: { type: 'value', axisLabel: { color: '#9C9589' }, splitLine: { lineStyle: { color: '#EDE9DF' } } },
    series: [
      {
        name: '申请数',
        type: 'bar',
        barMaxWidth: 30,
        data: financeStatus.value.map((f) => f.value),
        itemStyle: { color: '#C8440A', borderRadius: [4, 4, 0, 0] }
      }
    ]
  })
}

function renderCharts() {
  renderTrend()
  renderPie()
  renderFinance()
}

/* ---------------- 工具 ---------------- */
function formatNum(v) {
  const n = Number(v || 0)
  if (Number.isInteger(n)) return n.toLocaleString('zh-CN')
  return n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function barWidth(r, list) {
  const max = Math.max(...list.map((x) => Number(x.cnt) || 0), 1)
  return ((Number(r.cnt) || 0) / max) * 100 + '%'
}

function goTodo(t) {
  if (t.path) router.push(t.path)
}

/* ---------------- 加载 ---------------- */
async function load() {
  loading.value = true
  error.value = ''
  // 重新加载前销毁旧图表：loading 置 true 会让 v-if 把容器从 DOM 移除，
  // 旧实例绑定的 DOM 失效，必须 dispose 后才能在下一次 nextTick 里重新 init
  disposeCharts()
  try {
    const res = await getDashboard({ days: days.value, type: type.value })
    data.value = res
  } catch (e) {
    data.value = null
    error.value = e.message || '数据加载失败'
  } finally {
    loading.value = false
    // loading 置 false 后 v-else 分支才会挂载图表容器，
    // 必须等 DOM 更新完成再渲染 ECharts，否则容器还不存在导致图表空白
    nextTick(() => renderCharts())
  }
}

function disposeCharts() {
  if (trendChart) {
    trendChart.dispose()
    trendChart = null
  }
  if (pieChart) {
    pieChart.dispose()
    pieChart = null
  }
  if (financeChart) {
    financeChart.dispose()
    financeChart = null
  }
}

function switchRange(v) {
  if (days.value === v) return
  days.value = v
  load()
}

function switchType(v) {
  if (type.value === v) return
  type.value = v
  load()
}

/* ---------------- 响应式 ---------------- */
function onResize() {
  trendChart && trendChart.resize()
  pieChart && pieChart.resize()
  financeChart && financeChart.resize()
}

onMounted(() => {
  user.value = getUser()
  load()
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  disposeCharts()
})
</script>

<style scoped>
.page {
  padding-top: 4px;
}

.hero {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  padding: 22px 0 16px;
}

.hero-left {
  flex: 1;
  min-width: 0;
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

.range-switch {
  display: flex;
  gap: 4px;
  padding: 3px;
  background: var(--surface2);
  border-radius: 20px;
}

.range-item {
  padding: 5px 14px;
  font-size: 12px;
  color: var(--ink2);
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.16s;
  white-space: nowrap;
}

.range-item:hover {
  color: var(--ink);
}

.range-item.active {
  background: var(--accent);
  color: #fff;
  font-weight: 700;
}

/* 收入 / 支出 切换 */
.type-switch {
  display: flex;
  gap: 4px;
  padding: 3px;
  background: var(--surface2);
  border-radius: 20px;
}

.type-item {
  padding: 5px 18px;
  font-size: 12px;
  color: var(--ink2);
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.16s;
  white-space: nowrap;
}

.type-item:hover {
  color: var(--ink);
}

.type-item.active {
  background: var(--accent2);
  color: #fff;
  font-weight: 700;
}

/* KPI 卡片 */
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 14px;
}

.kpi-card {
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  padding: 16px 18px;
  transition: all 0.2s;
}

.kpi-card:hover {
  border-color: var(--accent);
  box-shadow: var(--shadow-lg);
  transform: translateY(-2px);
}

.kpi-label {
  font-size: 12px;
  color: var(--ink3);
}

.kpi-value {
  margin-top: 6px;
  font-size: 26px;
  font-weight: 700;
  color: var(--accent);
  line-height: 1.1;
}

.kpi-sub {
  margin-top: 4px;
  font-size: 11px;
  color: var(--ink3);
}

/* 图表行 */
.chart-row {
  display: grid;
  grid-template-columns: 1.9fr 1fr;
  gap: 14px;
  margin-top: 14px;
}

.chart-main {
  min-width: 0;
}

.chart-side {
  min-width: 0;
}

.chart-box {
  width: 100%;
  height: 260px;
}

.finance-chart {
  height: 200px;
}

.finance-block {
  margin-top: 14px;
}

.todo-block {
  margin-top: 14px;
}

/* 排行 */
.rank-list {
  list-style: none;
}

.rank-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 0;
  border-bottom: 1px dashed var(--border);
}

.rank-item:last-child {
  border-bottom: none;
}

.rank-no {
  flex: none;
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 700;
  color: #fff;
  background: var(--ink3);
  border-radius: 50%;
}

.rank-no.no-1 {
  background: #E8A030;
}

.rank-no.no-2 {
  background: #B9B3A8;
}

.rank-no.no-3 {
  background: #C08A5E;
}

.rank-name {
  flex: none;
  max-width: 130px;
  font-size: 13px;
  font-weight: 700;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rank-cat {
  flex: none;
  font-size: 11px;
  color: var(--ink3);
}

.rank-bar {
  flex: 1;
  height: 8px;
  background: var(--surface2);
  border-radius: 4px;
  overflow: hidden;
}

.rank-bar i {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #C8440A, #E8A030);
  border-radius: 4px;
}

.rank-val {
  flex: none;
  min-width: 34px;
  text-align: right;
  font-size: 13px;
  font-weight: 700;
  color: var(--accent);
}

/* 库存预警 */
.stock-list {
  list-style: none;
}

.stock-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px dashed var(--border);
}

.stock-item:last-child {
  border-bottom: none;
}

.stock-main {
  min-width: 0;
}

.stock-name {
  display: block;
  font-size: 13px;
  font-weight: 700;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.stock-meta {
  display: block;
  margin-top: 2px;
  font-size: 11px;
  color: var(--ink3);
}

/* 待办 */
.todo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
  gap: 10px;
}

.todo-cell {
  padding: 14px;
  text-align: center;
  background: #F7F4EC;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: all 0.16s;
}

.todo-cell:hover {
  background: #FFF4EF;
  border: 1px solid #F3D6C7;
}

.todo-num {
  font-size: 22px;
  font-weight: 700;
  color: var(--accent);
}

.todo-label {
  margin-top: 4px;
  font-size: 12px;
  color: var(--ink2);
}

/* 骨架 */
.skeleton-card {
  pointer-events: none;
  min-height: 92px;
}

.skeleton-card:hover {
  transform: none;
  border-color: var(--border);
  box-shadow: none;
}

.sk-line {
  height: 9px;
  margin-top: 9px;
  background: #F1ECE1;
  border-radius: 3px;
}

.sk-line.w60 {
  width: 60%;
}

.sk-line.w80 {
  width: 80%;
}

.sk-line.tall {
  height: 22px;
  margin-top: 14px;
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

@media (max-width: 860px) {
  .hero {
    flex-direction: column;
    align-items: flex-start;
  }

  .chart-row {
    grid-template-columns: 1fr;
  }
}
</style>
