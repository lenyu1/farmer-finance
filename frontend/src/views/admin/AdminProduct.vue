<template>
  <div class="admin-page">
    <AdminTabs active="product" :pending="stats.pendingProduct" :pending-demand="stats.pendingDemand" />

    <!-- 三个数字，点击即筛选 -->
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
      <div class="cats">
        <span
          v-for="c in CATS"
          :key="c"
          class="cat"
          :class="{ active: activeCat === c }"
          @click="activeCat = c"
        >
          {{ c }}
        </span>
      </div>
      <input
        v-model="keyword"
        class="search"
        type="search"
        placeholder="搜索商品名称、农户或手机号"
        @input="onKeyword"
      />
    </div>

    <div v-if="loading" class="widget">
      <p class="empty">正在加载…</p>
    </div>

    <div v-else-if="error" class="widget">
      <p class="empty">{{ error }}</p>
      <button class="btn retry" @click="load">重新加载</button>
    </div>

    <div v-else-if="!visible.length" class="widget">
      <p class="empty">{{ list.length ? '该品类下没有商品' : '这个状态下暂时没有商品' }}</p>
    </div>

    <div v-else class="panel">
      <article v-for="p in visible" :key="p.id" class="row">
        <div class="row-cover" :style="coverStyle(p.category)">
          <img v-if="p.cover" :src="p.cover" alt="" @error="$event.target.remove()" />
          <span v-else class="row-mark">{{ categoryMark(p.category) }}</span>
        </div>

        <div class="row-info">
          <div class="row-title">
            <span class="row-name">{{ p.name }}</span>
            <span class="tag" :class="tagClass(p)">{{ p.statusText }}</span>
          </div>
          <div class="row-meta">
            {{ p.farmerName }} · {{ p.category }} · 库存 {{ p.stock }} {{ p.unit }} ·
            {{ relTime(p.listedAt) }}
          </div>
        </div>

        <div class="row-price mono">
          ¥{{ Number(p.price).toFixed(2) }}<small>/{{ p.unit }}</small>
        </div>

        <div class="row-ops">
          <button
            v-if="p.auditStatus !== 1"
            class="btn ok"
            :disabled="busyId === p.id"
            @click="approve(p)"
          >
            {{ p.auditStatus === 2 ? '重新通过' : '通过' }}
          </button>
          <button
            v-if="p.auditStatus !== 2"
            class="btn"
            :disabled="busyId === p.id"
            @click="openReject(p)"
          >
            驳回
          </button>
          <button
            v-if="p.auditStatus === 1"
            class="btn"
            :disabled="busyId === p.id"
            @click="toggleStatus(p)"
          >
            {{ p.status === 1 ? '下架' : '上架' }}
          </button>
          <button class="btn ghost" @click="openDetail(p)">详情</button>
        </div>
      </article>
    </div>

    <!-- 商品详情 -->
    <div v-if="detail" class="mask" @click.self="detail = null">
      <div class="dialog detail">
        <div class="dialog-head">
          <div>
            <h3>{{ detail.name }}</h3>
            <p class="dialog-sub">
              {{ detail.farmerName }} · {{ detail.farmerPhone }} · {{ detail.listedAt }}
            </p>
          </div>
          <span class="tag" :class="tagClass(detail)">{{ detail.statusText }}</span>
        </div>

        <div class="detail-images">
          <div v-for="(img, i) in detail.images" :key="img" class="detail-img">
            <img :src="img" alt="" />
            <span v-if="i === 0" class="cover-flag">封面</span>
          </div>
          <p v-if="!detail.images || !detail.images.length" class="empty">这个商品没有图片</p>
        </div>

        <div class="detail-fields">
          <div class="field"><span>品类</span><b>{{ detail.category }}</b></div>
          <div class="field">
            <span>单价</span
            ><b class="mono">¥{{ Number(detail.price).toFixed(2) }} / {{ detail.unit }}</b>
          </div>
          <div class="field"><span>库存</span><b>{{ detail.stock }} {{ detail.unit }}</b></div>
          <div class="field"><span>商品编号</span><b class="mono">{{ detail.id }}</b></div>
        </div>

        <div class="detail-desc">
          {{ detail.detail || '农户没有填写商品描述' }}
        </div>

        <p v-if="detail.auditRemark" class="detail-remark">驳回原因：{{ detail.auditRemark }}</p>

        <div class="dialog-foot">
          <button class="btn ghost" @click="detail = null">关闭</button>
          <button v-if="detail.auditStatus !== 2" class="btn" @click="rejectFromDetail">
            驳回
          </button>
          <button v-if="detail.auditStatus !== 1" class="btn ok" @click="approveFromDetail">
            审核通过
          </button>
        </div>
      </div>
    </div>

    <!-- 驳回理由 -->
    <div v-if="rejectTarget" class="mask" @click.self="closeReject">
      <div class="dialog">
        <h3>驳回「{{ rejectTarget.name }}」</h3>
        <p class="dialog-sub">农户会在「我的货源」里看到这条原因，改完可以重新提交</p>

        <div class="quick-reasons">
          <span
            v-for="r in REASONS"
            :key="r"
            class="chip"
            :class="{ active: remark === r }"
            @click="remark = r"
          >
            {{ r }}
          </span>
        </div>

        <textarea
          v-model="remark"
          rows="3"
          maxlength="100"
          placeholder="补充说明，最多 100 字"
        ></textarea>

        <div class="dialog-foot">
          <button class="btn ghost" @click="closeReject">取消</button>
          <button
            class="btn danger"
            :disabled="!remark.trim() || busyId === rejectTarget.id"
            @click="doReject"
          >
            确认驳回
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import AdminTabs from '../../components/AdminTabs.vue'
import {
  getStats,
  listProducts,
  getProductDetail,
  auditProduct,
  setProductStatus
} from '../../api/admin'
import { toast } from '../../utils/toast'

const CATS = ['全部', '粮食', '蔬菜', '水果', '禽畜', '水产']

const REASONS = ['图片不清晰', '品类填错', '价格异常', '缺商品描述', '疑似重复发布']

const CAT_STYLE = {
  粮食: { bg: 'linear-gradient(135deg,#F4EBD7,#E3D3AC)', ink: '#8A6A2F', mark: '粮' },
  蔬菜: { bg: 'linear-gradient(135deg,#E8F1E3,#CDE3C3)', ink: '#2D7A4F', mark: '蔬' },
  水果: { bg: 'linear-gradient(135deg,#FCE9DC,#F5CFB4)', ink: '#B8590C', mark: '果' },
  禽畜: { bg: 'linear-gradient(135deg,#F8EBDD,#EAD2BB)', ink: '#95602C', mark: '禽' },
  水产: { bg: 'linear-gradient(135deg,#E5EFF5,#C7DDE9)', ink: '#2D5D7A', mark: '水' }
}

const stats = ref({ pendingProduct: 0, passedProduct: 0, rejectedProduct: 0 })
const activeStatus = ref(0)
const activeCat = ref('全部')
const keyword = ref('')
const list = ref([])
const loading = ref(true)
const error = ref('')
const busyId = ref('')

const detail = ref(null)
const rejectTarget = ref(null)
const remark = ref('')

const statCards = computed(() => [
  { value: 0, label: '待审核', count: stats.value.pendingProduct, cls: 'warn' },
  { value: 1, label: '已通过', count: stats.value.passedProduct, cls: 'good' },
  { value: 2, label: '已驳回', count: stats.value.rejectedProduct, cls: 'bad' }
])

const visible = computed(() =>
  list.value.filter((p) => activeCat.value === '全部' || p.category === activeCat.value)
)

function coverStyle(category) {
  const s = CAT_STYLE[category] || CAT_STYLE['蔬菜']
  return { background: s.bg, color: s.ink }
}

function categoryMark(category) {
  return (CAT_STYLE[category] || CAT_STYLE['蔬菜']).mark
}

function tagClass(p) {
  if (p.auditStatus === 0) return 'tag-wait'
  if (p.auditStatus === 2) return 'tag-bad'
  return p.status === 1 ? 'tag-good' : 'tag-off'
}

/** 后端给的是 yyyy-MM-dd HH:mm，这里转成「3 分钟前」 */
function relTime(text) {
  if (!text) return '时间未知'
  const time = new Date(text.replace(/-/g, '/')).getTime()
  if (Number.isNaN(time)) return text
  const diff = Date.now() - time
  const min = Math.floor(diff / 60000)
  if (min < 1) return '刚刚'
  if (min < 60) return min + ' 分钟前'
  const hour = Math.floor(min / 60)
  if (hour < 24) return hour + ' 小时前'
  const day = Math.floor(hour / 24)
  if (day < 30) return day + ' 天前'
  return text.slice(0, 10)
}

let searchTimer = null
function onKeyword() {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(load, 300)
}

function switchStatus(value) {
  activeStatus.value = value
  load()
}

async function loadStats() {
  try {
    stats.value = await getStats()
  } catch (e) {
    /* 统计失败不挡列表 */
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    list.value = await listProducts({
      auditStatus: activeStatus.value,
      keyword: keyword.value.trim()
    })
  } catch (e) {
    error.value = e.message || '加载失败'
    list.value = []
  } finally {
    loading.value = false
  }
}

async function refresh() {
  await Promise.all([load(), loadStats()])
}

async function approve(p) {
  busyId.value = p.id
  try {
    const data = await auditProduct(p.id, { auditStatus: 1 })
    toast('「' + (data.name || p.name) + '」已通过审核', 'success')
    await refresh()
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    busyId.value = ''
  }
}

function openReject(p) {
  rejectTarget.value = p
  remark.value = ''
}

function closeReject() {
  rejectTarget.value = null
  remark.value = ''
}

async function doReject() {
  const target = rejectTarget.value
  if (!target) return
  const reason = remark.value.trim()
  if (!reason) {
    toast('请填写驳回原因', 'warn')
    return
  }
  busyId.value = target.id
  try {
    await auditProduct(target.id, { auditStatus: 2, remark: reason })
    toast('已驳回「' + target.name + '」', 'success')
    closeReject()
    detail.value = null
    await refresh()
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    busyId.value = ''
  }
}

async function toggleStatus(p) {
  const next = p.status === 1 ? 0 : 1
  busyId.value = p.id
  try {
    const data = await setProductStatus(p.id, next)
    toast('「' + p.name + '」' + data.statusText, 'success')
    await refresh()
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    busyId.value = ''
  }
}

async function openDetail(p) {
  try {
    detail.value = await getProductDetail(p.id)
  } catch (e) {
    toast(e.message, 'error')
  }
}

function rejectFromDetail() {
  const target = { id: detail.value.id, name: detail.value.name }
  detail.value = null
  openReject(target)
}

async function approveFromDetail() {
  const p = { id: detail.value.id, name: detail.value.name }
  detail.value = null
  await approve(p)
}

onMounted(() => {
  load()
  loadStats()
})
</script>

<style scoped>
/* ---------- 统计卡 ---------- */
.stat-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.stat {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 18px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  cursor: pointer;
  text-align: left;
  transition: all 0.15s;
}

.stat:hover {
  border-color: var(--ink3);
}

.stat.active {
  border-color: var(--accent);
  background: #FFF8F3;
}

.stat-label {
  font-size: 13px;
  color: var(--ink2);
}

.stat-num {
  font-size: 24px;
  font-weight: 700;
  font-family: ui-monospace, 'Cascadia Mono', Consolas, monospace;
}

.stat-num.warn {
  color: var(--accent);
}

.stat-num.good {
  color: var(--accent3);
}

.stat-num.bad {
  color: #A32D2D;
}

/* ---------- 筛选 ---------- */
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.cats {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.cat {
  padding: 5px 14px;
  border: 1.5px solid var(--border);
  border-radius: 20px;
  background: var(--surface);
  font-size: 12px;
  color: var(--ink2);
  cursor: pointer;
  transition: all 0.15s;
}

.cat:hover {
  border-color: var(--ink3);
}

.cat.active {
  background: var(--accent);
  border-color: var(--accent);
  color: #fff;
}

.search {
  flex: 1;
  min-width: 160px;
  padding: 8px 14px;
  border: 1.5px solid var(--border);
  border-radius: 20px;
  background: var(--surface);
  font-size: 13px;
  outline: none;
}

.search:focus {
  border-color: var(--accent);
}

/* ---------- 列表 ---------- */
.panel {
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  overflow: hidden;
}

.row {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 18px;
  border-bottom: 1px solid #EFEAE0;
}

.row:last-child {
  border-bottom: none;
}

.row:hover {
  background: #FBF8F1;
}

.row-cover {
  position: relative;
  width: 54px;
  height: 54px;
  flex-shrink: 0;
  border-radius: 9px;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
}

.row-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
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
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.row-meta {
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink3);
}

.row-price {
  font-size: 15px;
  font-weight: 700;
  white-space: nowrap;
}

.row-price small {
  font-size: 11px;
  font-weight: 400;
  color: var(--ink3);
}

.row-ops {
  display: flex;
  gap: 7px;
  flex-shrink: 0;
}

/* ---------- 标签与按钮 ---------- */
.tag {
  padding: 1px 8px;
  border-radius: 10px;
  font-size: 11px;
  font-weight: 400;
  white-space: nowrap;
}

.tag-wait {
  background: #FAEEDA;
  color: #854F0B;
}

.tag-good {
  background: #E7F1E9;
  color: var(--accent3);
}

.tag-bad {
  background: #FCEBEB;
  color: #A32D2D;
}

.tag-off {
  background: var(--surface2);
  color: var(--ink3);
}

.btn {
  padding: 6px 13px;
  border: 1.5px solid var(--border);
  border-radius: 8px;
  background: var(--surface);
  font-size: 12px;
  color: var(--ink2);
  cursor: pointer;
  transition: all 0.15s;
}

.btn:hover:not(:disabled) {
  border-color: var(--ink2);
  color: var(--ink);
}

.btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn.ok {
  background: var(--accent3);
  border-color: var(--accent3);
  color: #fff;
}

.btn.ok:hover:not(:disabled) {
  background: #256340;
  color: #fff;
}

.btn.danger {
  background: #A32D2D;
  border-color: #A32D2D;
  color: #fff;
}

.btn.ghost {
  background: transparent;
}

.btn.retry {
  margin-top: 10px;
}

.empty {
  padding: 26px 0;
  text-align: center;
  font-size: 13px;
  color: var(--ink3);
}

/* ---------- 弹窗 ---------- */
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
  max-width: 440px;
  padding: 22px;
  background: var(--surface);
  border-radius: 14px;
  box-shadow: var(--shadow-lg);
}

.dialog.detail {
  max-width: 560px;
  max-height: 88vh;
  overflow-y: auto;
}

.dialog h3 {
  font-size: 16px;
  font-weight: 700;
}

.dialog-sub {
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink3);
}

.dialog-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.dialog-foot {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 18px;
}

.detail-images {
  display: flex;
  gap: 10px;
  margin: 14px 0;
}

.detail-img {
  position: relative;
  width: 150px;
  height: 112px;
  border-radius: 9px;
  overflow: hidden;
  background: var(--surface2);
}

.detail-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-flag {
  position: absolute;
  left: 6px;
  bottom: 6px;
  padding: 1px 6px;
  border-radius: 4px;
  background: rgba(26, 23, 18, 0.6);
  color: #fff;
  font-size: 10px;
}

.detail-fields {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px 16px;
  padding: 12px 0;
  border-top: 1px solid #EFEAE0;
  border-bottom: 1px solid #EFEAE0;
}

.field {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
}

.field span {
  color: var(--ink3);
}

.detail-desc {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 8px;
  background: var(--bg);
  font-size: 12px;
  line-height: 1.7;
  color: var(--ink2);
}

.detail-remark {
  margin-top: 10px;
  font-size: 12px;
  color: #A32D2D;
}

.quick-reasons {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  margin: 14px 0 10px;
}

.chip {
  padding: 4px 11px;
  border: 1.5px solid var(--border);
  border-radius: 14px;
  font-size: 12px;
  color: var(--ink2);
  cursor: pointer;
}

.chip:hover {
  border-color: var(--ink3);
}

.chip.active {
  background: #FCEBEB;
  border-color: #A32D2D;
  color: #A32D2D;
}

textarea {
  width: 100%;
  padding: 9px 11px;
  border: 1.5px solid var(--border);
  border-radius: 8px;
  background: #fff;
  font-size: 13px;
  line-height: 1.6;
  outline: none;
  resize: vertical;
}

textarea:focus {
  border-color: var(--accent);
}

@media (max-width: 760px) {
  .stat-row {
    grid-template-columns: 1fr;
  }

  .toolbar {
    align-items: stretch;
    flex-direction: column;
  }

  .row {
    flex-wrap: wrap;
  }

  .row-ops {
    width: 100%;
    justify-content: flex-end;
  }

  .detail-fields {
    grid-template-columns: 1fr;
  }
}
</style>
