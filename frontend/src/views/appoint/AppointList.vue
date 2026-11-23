<template>
  <div class="page">
    <!-- 标题区 -->
    <header class="page-hd">
      <div>
        <h1 class="page-title">预约专家</h1>
        <p class="page-sub">共 {{ total }} 位专家 · 按领域筛选 · 排行榜实时排名</p>
      </div>
      <div class="hd-actions">
        <div class="search-box">
          <input
            v-model="keyword"
            class="search-input"
            placeholder="搜姓名 / 领域 / 地区"
            @keydown.enter="applySearch"
          />
          <button class="search-btn" @click="applySearch">搜索</button>
        </div>
        <button class="my-btn" @click="goMy">我的预约</button>
      </div>
    </header>

    <!-- 领域筛选 + 排序 -->
    <div class="filter-bar">
      <div class="cats">
        <span
          v-for="c in CATEGORIES"
          :key="c"
          class="cat"
          :class="{ active: category === c }"
          @click="selectCategory(c)"
        >
          {{ c }}
        </span>
      </div>
      <div class="sort-box">
        <select v-model="sort" class="sort-select" @change="reload">
          <option value="hot">综合热度</option>
          <option value="appoint">预约最多</option>
          <option value="view">阅读最高</option>
        </select>
      </div>
    </div>

    <!-- 主体双栏 -->
    <div class="two-col">
      <!-- 左：专家列表 -->
      <div class="main-col">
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
          <button class="retry-btn" @click="reload">重新加载</button>
        </div>

        <div v-else-if="experts.length" class="goods-grid">
          <article v-for="e in experts" :key="e.id" class="expert-card">
            <div class="expert-cover" :style="coverStyle(e.specialty)">
              <span class="expert-avatar">{{ initial(e.name) }}</span>
            </div>
            <div class="expert-body">
              <div class="expert-name">{{ e.name }}</div>
              <div class="expert-meta">
                <span class="meta-tag">{{ e.specialty }}</span>
                <span v-if="e.location" class="meta-loc">{{ e.location }}</span>
              </div>
              <div class="expert-stat">
                已接 {{ e.appointCount }} 单 · {{ readText(e.viewSum) }} 阅读
              </div>
              <div class="expert-foot">
                <button class="book-btn" @click="goBook(e)">立即预约</button>
              </div>
            </div>
          </article>
        </div>

        <div v-else class="widget">
          <p class="empty">没有符合条件的专家</p>
        </div>

        <div v-if="hasMore && experts.length" class="more-row">
          <button class="more-btn" :disabled="loadingMore" @click="loadMore">
            {{ loadingMore ? '加载中…' : '加载更多' }}
          </button>
        </div>
      </div>

      <!-- 右：排行榜 -->
      <aside class="side-col">
        <div class="widget">
          <div class="widget-title">专家排行榜</div>
          <p class="rank-sub">按预约次数 + 知识总阅读量</p>
          <ul class="rank-list">
            <li
              v-for="(r, i) in rank"
              :key="r.id"
              class="rank-item"
              @click="goExpert(r)"
            >
              <span class="rank-no" :class="'no-' + (i + 1)">{{ i + 1 }}</span>
              <span class="rank-avatar">{{ initial(r.name) }}</span>
              <span class="rank-main">
                <span class="rank-name">{{ r.name }}</span>
                <span class="rank-data">{{ r.appointCount }} 单 · {{ readText(r.viewSum) }}</span>
              </span>
            </li>
            <li v-if="!rank.length" class="empty">暂无排名数据</li>
          </ul>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { listExperts, getRank } from '../../api/appoint'
import { toast } from '../../utils/toast'

const router = useRouter()

const CATEGORIES = ['全部', '种植技术', '养殖技术', '政策资讯', '市场行情']

const keyword = ref('')
const category = ref('全部')
const sort = ref('hot')

const experts = ref([])
const rank = ref([])
const total = ref(0)
const loading = ref(true)
const loadingMore = ref(false)
const error = ref('')
const page = ref(1)
const size = 12
const hasMore = ref(false)

// 领域配色，和商品卡片 CAT_STYLE 一致的语言
const SPECIALTY_STYLE = {
  种植技术: { bg: 'linear-gradient(135deg,#E8F1E3,#CDE3C3)', ink: '#2D7A4F' },
  养殖技术: { bg: 'linear-gradient(135deg,#F8EBDD,#EAD2BB)', ink: '#95602C' },
  政策资讯: { bg: 'linear-gradient(135deg,#FCE9DC,#F5CFB4)', ink: '#B8590C' },
  市场行情: { bg: 'linear-gradient(135deg,#E5EFF5,#C7DDE9)', ink: '#2D5D7A' },
  综合: { bg: 'linear-gradient(135deg,#F1ECE1,#E0D9C8)', ink: '#6B6352' }
}

function coverStyle(specialty) {
  const s = SPECIALTY_STYLE[specialty] || SPECIALTY_STYLE['综合']
  return { background: s.bg, color: s.ink }
}

function initial(name) {
  return (name || '专').slice(0, 1)
}

function readText(v) {
  const n = Number(v || 0)
  return n >= 1000 ? (n / 1000).toFixed(1) + 'k' : String(n)
}

async function loadRank() {
  try {
    const data = await getRank(5)
    rank.value = Array.isArray(data.items) ? data.items : []
  } catch (e) {
    rank.value = []
  }
}

async function reload() {
  loading.value = true
  error.value = ''
  page.value = 1
  try {
    const data = await listExperts({
      category: category.value === '全部' ? '' : category.value,
      keyword: keyword.value.trim(),
      sort: sort.value,
      page: 1,
      size
    })
    experts.value = Array.isArray(data.items) ? data.items : []
    total.value = data.total || 0
    hasMore.value = !!data.hasMore
  } catch (e) {
    experts.value = []
    error.value = e.message || '专家加载失败'
  } finally {
    loading.value = false
  }
}

async function loadMore() {
  if (!hasMore.value || loadingMore.value) return
  loadingMore.value = true
  try {
    const data = await listExperts({
      category: category.value === '全部' ? '' : category.value,
      keyword: keyword.value.trim(),
      sort: sort.value,
      page: page.value + 1,
      size
    })
    const items = Array.isArray(data.items) ? data.items : []
    experts.value = experts.value.concat(items)
    page.value = data.page
    hasMore.value = !!data.hasMore
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    loadingMore.value = false
  }
}

function applySearch() {
  reload()
}

function selectCategory(c) {
  if (category.value === c) return
  category.value = c
  reload()
}

function goBook(e) {
  router.push({ path: '/appoints/new', query: { expertId: e.id } })
}

function goExpert(e) {
  router.push('/u/' + e.id)
}

function goMy() {
  router.push('/appoints/my')
}

onMounted(() => {
  reload()
  loadRank()
})
</script>

<style scoped>
.page {
  padding-top: 22px;
}

.page-hd {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
}

.page-title {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.page-sub {
  margin-top: 7px;
  font-size: 12px;
  color: var(--ink3);
}

.hd-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.search-box {
  display: flex;
  align-items: center;
  gap: 6px;
}

.search-input {
  width: 180px;
  height: 32px;
  padding: 0 10px;
  font-size: 12px;
  color: var(--ink);
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  outline: none;
}

.search-input:focus {
  border-color: var(--accent);
}

.search-btn {
  height: 32px;
  padding: 0 12px;
  font-size: 12px;
  color: #fff;
  background: var(--accent);
  border: none;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.my-btn {
  height: 32px;
  padding: 0 14px;
  font-size: 12px;
  color: var(--accent);
  background: #FFF4EF;
  border: 1px solid #F3D6C7;
  border-radius: var(--radius-sm);
  cursor: pointer;
  white-space: nowrap;
}

.my-btn:hover {
  border-color: var(--accent);
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: 11px;
  margin: 18px 0 14px;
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

.sort-box {
  margin-left: auto;
}

.sort-select {
  height: 30px;
  padding: 0 8px;
  font-size: 12px;
  color: var(--ink2);
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  outline: none;
}

.two-col {
  display: grid;
  grid-template-columns: 1fr 240px;
  gap: 20px;
  align-items: start;
}

.main-col {
  min-width: 0;
}

.side-col {
  min-width: 0;
}

.goods-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(196px, 1fr));
  gap: 14px;
}

.expert-card {
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  overflow: hidden;
  transition: all 0.2s;
}

.expert-card:hover {
  border-color: var(--accent);
  box-shadow: var(--shadow-lg);
  transform: translateY(-2px);
}

.expert-cover {
  position: relative;
  height: 92px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.expert-avatar {
  width: 52px;
  height: 52px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  font-weight: 700;
  color: #fff;
  background: var(--accent2);
  border-radius: 50%;
}

.expert-body {
  padding: 11px 12px 13px;
}

.expert-name {
  font-size: 14px;
  font-weight: 700;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.expert-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 5px;
  font-size: 11px;
  color: var(--ink3);
  min-width: 0;
}

.meta-tag {
  flex: none;
  padding: 1px 6px;
  font-size: 10px;
  color: var(--accent3);
  background: #EAF3EC;
  border-radius: 3px;
}

.meta-loc {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.expert-stat {
  margin-top: 6px;
  font-size: 11px;
  color: var(--ink3);
}

.expert-foot {
  margin-top: 10px;
}

.book-btn {
  width: 100%;
  height: 30px;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
  background: var(--accent);
  border: none;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: opacity 0.18s;
}

.book-btn:hover {
  opacity: 0.88;
}

.more-row {
  display: flex;
  justify-content: center;
  margin-top: 18px;
}

.more-btn {
  padding: 7px 20px;
  font-size: 12px;
  color: var(--ink2);
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 20px;
  cursor: pointer;
}

.more-btn:hover {
  color: var(--accent);
  border-color: var(--accent);
}

.more-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* 排行榜 */
.widget {
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  padding: 15px 16px;
}

.widget-title {
  font-size: 14px;
  font-weight: 700;
}

.rank-sub {
  margin: 3px 0 10px;
  font-size: 11px;
  color: var(--ink3);
}

.rank-list {
  list-style: none;
}

.rank-item {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 0;
  border-bottom: 1px dashed var(--border);
  cursor: pointer;
}

.rank-item:last-child {
  border-bottom: none;
}

.rank-item:hover .rank-name {
  color: var(--accent);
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
  background: #C9C4B8;
  border-radius: 50%;
}

.rank-no.no-1 {
  background: #EF9F27;
}

.rank-no.no-2 {
  background: #B4B2A9;
}

.rank-no.no-3 {
  background: #D85A30;
}

.rank-avatar {
  flex: none;
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
  background: var(--accent2);
  border-radius: 50%;
}

.rank-main {
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.rank-name {
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rank-data {
  margin-top: 2px;
  font-size: 10px;
  color: var(--ink3);
}

.empty {
  padding: 20px 10px;
  font-size: 12px;
  color: var(--ink3);
  text-align: center;
}

.widget .empty {
  padding: 8px 0;
}

/* 骨架 */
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

@media (max-width: 900px) {
  .two-col {
    grid-template-columns: 1fr;
  }

  .page-hd {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
