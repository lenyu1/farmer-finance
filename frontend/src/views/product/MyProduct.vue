<template>
  <div class="page">
    <header class="page-hd">
      <div>
        <h1 class="page-title">我的货源</h1>
        <p class="page-sub">管理你发布的农产品，审核通过后会在货源大厅展示</p>
      </div>
      <button class="publish-btn" @click="router.push('/my-products/new')">+ 发布货源</button>
    </header>

    <div class="stat-row">
      <div v-for="s in stats" :key="s.label" class="stat">
        <div class="stat-num mono">{{ s.value }}</div>
        <div class="stat-label">{{ s.label }}</div>
        <div v-if="s.mix" class="stat-mix" :title="s.mix">{{ s.mix }}</div>
      </div>
    </div>

    <div class="filter-row">
      <div class="tabs">
        <span
          v-for="tab in TABS"
          :key="tab"
          class="tab"
          :class="{ active: activeTab === tab }"
          @click="activeTab = tab"
        >
          {{ tab }}<em>{{ countOf(tab) }}</em>
        </span>
      </div>
      <span class="filter-tip">商品需审核通过后才会上架</span>
    </div>

    <div v-if="loading" class="empty-box">
      <p class="empty">正在加载你的货源…</p>
    </div>

    <div v-else-if="loadError" class="empty-box">
      <p class="empty">{{ loadError }}</p>
      <button class="retry-btn" @click="load">重新加载</button>
    </div>

    <div v-else-if="list.length" class="table-wrap">
      <table class="goods-table">
        <thead>
          <tr>
            <th>商品</th>
            <th>品类</th>
            <th>单价</th>
            <th>库存</th>
            <th>状态</th>
            <th>上架时间</th>
            <th class="ta-r">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="g in list" :key="g.id">
            <td>
              <div class="cell-name">
                <img v-if="g.cover" :src="g.cover" class="thumb-img" :alt="g.name" />
                <span v-else class="thumb" :style="coverStyle(g.category)">
                  {{ categoryMark(g.category) }}
                </span>
                <span class="name">{{ g.name }}</span>
              </div>
              <p v-if="g.auditStatus === 2 && g.auditRemark" class="reject-line">
                驳回原因：{{ g.auditRemark }}
              </p>
            </td>
            <td>{{ g.category }}</td>
            <td class="mono">¥{{ Number(g.price).toFixed(2) }}<em class="unit">/{{ g.unit }}</em></td>
            <td class="mono" :class="{ zero: g.stock === 0 }">{{ g.stock }} {{ g.unit }}</td>
            <td>
              <span class="tag" :class="statusClass(g.statusText)">{{ g.statusText }}</span>
            </td>
            <td class="muted">{{ g.listedAt }}</td>
            <td class="ta-r">
              <span class="op" @click="editGoods(g)">编辑</span>
              <span
                class="op"
                :class="{ disabled: g.auditStatus !== 1 }"
                @click="toggleStatus(g)"
              >
                {{ g.statusText === '在售' ? '下架' : '上架' }}
              </span>
              <span class="op danger" @click="removeGoods(g)">删除</span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-else class="empty-box">
      <p class="empty">该状态下暂无商品</p>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { toast } from '../../utils/toast'
import { listMyProducts, deleteProduct, updateProductStatus } from '../../api/product'

const router = useRouter()

const TABS = ['全部', '在售', '待审核', '已驳回', '已下架']
const activeTab = ref('全部')

const goods = ref([])
const loading = ref(true)
const loadError = ref('')
/** 正在上下架的商品ID，避免连点 */
const busyId = ref('')

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await listMyProducts()
    goods.value = Array.isArray(data) ? data : []
  } catch (e) {
    loadError.value = e.message
  } finally {
    loading.value = false
  }
}

onMounted(load)

const list = computed(() => {
  if (activeTab.value === '全部') return goods.value
  return goods.value.filter((g) => g.statusText === activeTab.value)
})

function countOf(tab) {
  if (tab === '全部') return goods.value.length
  return goods.value.filter((g) => g.statusText === tab).length
}

const stats = computed(() => [
  { label: '在售商品', value: countOf('在售') },
  { label: '待审核', value: countOf('待审核') },
  { label: '已驳回', value: countOf('已驳回') },
  { label: '已下架', value: countOf('已下架') },
  { label: '全部商品', value: goods.value.length }
])

const CAT_STYLE = {
  粮食: { bg: '#E3D3AC', ink: '#8A6A2F', mark: '粮' },
  蔬菜: { bg: '#CDE3C3', ink: '#2D7A4F', mark: '蔬' },
  水果: { bg: '#F5CFB4', ink: '#B8590C', mark: '果' },
  禽畜: { bg: '#EAD2BB', ink: '#95602C', mark: '禽' },
  水产: { bg: '#C7DDE9', ink: '#2D5D7A', mark: '水' }
}

function coverStyle(category) {
  const s = CAT_STYLE[category] || CAT_STYLE['蔬菜']
  return { background: s.bg, color: s.ink }
}

function categoryMark(category) {
  return (CAT_STYLE[category] || CAT_STYLE['蔬菜']).mark
}

function statusClass(status) {
  if (status === '在售') return 'tag-done'
  if (status === '待审核') return 'tag-wait'
  if (status === '已驳回') return 'tag-fail'
  return 'tag-mute'
}

/**
 * 删除商品：确认后调接口，后端会一并清理 product_image 记录和磁盘图片文件
 */
async function removeGoods(g) {
  const ok = window.confirm(
    '删除「' + g.name + '」？\n商品记录和已上传的图片会一起删除，无法恢复。'
  )
  if (!ok) return

  try {
    const data = await deleteProduct(g.id)
    goods.value = goods.value.filter((x) => x.id !== g.id)
    const n = data && data.removedImages ? data.removedImages : 0
    toast(n > 0 ? '已删除商品，同时清理 ' + n + ' 张图片' : '已删除商品', 'success')
  } catch (e) {
    toast(e.message, 'warn')
  }
}

function toggleStatus(g) {
  if (busyId.value) return
  if (g.auditStatus !== 1) {
    toast('商品审核通过后才能上架', 'info')
    return
  }
  const next = g.statusText === '在售' ? 0 : 1
  const tip =
    next === 1
      ? '上架「' + g.name + '」？审核已通过，上架后会出现在货源大厅。'
      : '下架「' + g.name + '」？下架后买家在货源大厅看不到，可以随时重新上架。'
  if (!window.confirm(tip)) return

  busyId.value = g.id
  updateProductStatus(g.id, next)
    .then((data) => {
      g.statusText = data.statusText
      toast(next === 1 ? '已上架' : '已下架', 'success')
    })
    .catch((e) => toast(e.message, 'warn'))
    .finally(() => {
      busyId.value = ''
    })
}

function editGoods(g) {
  router.push('/my-products/' + g.id + '/edit')
}
</script>

<style scoped>
.page-hd {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  padding: 26px 0 0;
}

.page-title {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.page-sub {
  margin-top: 7px;
  font-size: 13px;
  color: var(--ink2);
}

.publish-btn {
  flex: none;
  padding: 10px 18px;
  font-size: 13px;
  font-weight: 700;
  color: #fff;
  background: var(--accent);
  border: none;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: opacity 0.18s;
}

.publish-btn:hover {
  opacity: 0.88;
}

.stat-row {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 12px;
  margin-top: 20px;
}

.stat {
  padding: 14px 16px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.stat-num {
  font-size: 22px;
  font-weight: 700;
  color: var(--accent);
  line-height: 1.3;
}

.stat-label {
  margin-top: 2px;
  font-size: 11px;
  color: var(--ink3);
}

.stat-mix {
  margin-top: 3px;
  font-size: 10px;
  color: var(--accent2);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.filter-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 22px;
  padding-bottom: 11px;
  border-bottom: 1px solid var(--border);
}

.tabs {
  display: flex;
  gap: 2px;
}

.tab {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 5px 12px;
  font-size: 13px;
  color: var(--ink2);
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.16s;
}

.tab em {
  font-style: normal;
  font-size: 11px;
  color: var(--ink3);
}

.tab:hover {
  background: var(--surface2);
  color: var(--ink);
}

.tab.active {
  background: var(--accent);
  color: #fff;
  font-weight: 700;
}

.tab.active em {
  color: rgba(255, 255, 255, 0.75);
}

.filter-tip {
  margin-left: auto;
  font-size: 11px;
  color: var(--ink3);
}

.table-wrap {
  margin-top: 14px;
  overflow-x: auto;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.goods-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}

.goods-table th {
  padding: 11px 14px;
  font-size: 11px;
  font-weight: 700;
  color: var(--ink3);
  text-align: left;
  white-space: nowrap;
  background: #F7F4EC;
  border-bottom: 1px solid var(--border);
}

.goods-table td {
  padding: 12px 14px;
  border-bottom: 1px solid #EFEBE1;
  white-space: nowrap;
}

.goods-table tbody tr:last-child td {
  border-bottom: none;
}

.goods-table tbody tr:hover {
  background: #FBF8F1;
}

.cell-name {
  display: flex;
  align-items: center;
  gap: 9px;
}

.thumb {
  flex: none;
  width: 34px;
  height: 34px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
  border-radius: var(--radius-sm);
}

.thumb-img {
  flex: none;
  width: 34px;
  height: 34px;
  object-fit: cover;
  background: #F7F4EC;
  border-radius: var(--radius-sm);
}

.name {
  font-weight: 700;
}

.muted {
  color: var(--ink3);
}

.unit {
  margin-left: 1px;
  font-size: 11px;
  font-style: normal;
  font-weight: 400;
  color: var(--ink3);
}

.zero {
  color: var(--accent);
}

.ta-r {
  text-align: right;
}

.op {
  margin-left: 12px;
  font-size: 12px;
  color: var(--accent);
  cursor: pointer;
}

.op:hover {
  text-decoration: underline;
}

.op.danger {
  color: #A32D2D;
}

.op.disabled {
  color: var(--ink3);
  cursor: not-allowed;
}

.op.disabled:hover {
  text-decoration: none;
}

.reject-line {
  margin-top: 6px;
  padding-left: 4px;
  font-size: 11px;
  line-height: 1.5;
  color: #A32D2D;
}

.empty-box {
  margin-top: 14px;
  padding: 36px 0;
  text-align: center;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.empty {
  font-size: 13px;
  color: var(--ink3);
}

.retry-btn {
  margin-top: 12px;
  padding: 7px 16px;
  font-family: inherit;
  font-size: 12px;
  color: var(--accent);
  background: transparent;
  border: 1.5px solid var(--accent);
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.retry-btn:hover {
  background: var(--accent);
  color: #fff;
}

@media (max-width: 860px) {
  .page-hd {
    flex-direction: column;
    align-items: flex-start;
  }

  .stat-row {
    grid-template-columns: repeat(2, 1fr);
  }

  .page-title {
    font-size: 19px;
  }
}
</style>
