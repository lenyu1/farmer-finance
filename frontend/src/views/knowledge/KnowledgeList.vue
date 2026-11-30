<template>
  <div class="kb-page">
    <header class="page-hd">
      <div>
        <h1 class="page-title">农业知识</h1>
        <p class="page-sub">
          <template v-if="loading && !items.length">正在加载…</template>
          <template v-else>
            共 {{ total }} 篇<template v-if="activeCat"> · {{ activeCat }}</template>
            · {{ experts.length || 4 }} 位专家分享种植养殖技术与政策行情
          </template>
        </p>
      </div>

      <div class="hd-actions">
        <div class="search">
          <input
            v-model="keyword"
            type="text"
            placeholder="搜标题或正文"
            @keyup.enter="applySearch"
          />
          <button v-if="keyword" class="clear" title="清空" @click="clearSearch">×</button>
          <button class="search-btn" @click="applySearch">搜索</button>
        </div>
        <button v-if="isExpert" class="btn btn-primary write-btn" @click="router.push('/knowledge/new')">
          写文章
        </button>
      </div>
    </header>

    <!-- 四个品类入口：点一下筛选，再点一下取消 -->
    <section class="cats">
      <button
        v-for="c in cats"
        :key="c.category"
        class="cat"
        :class="{ on: activeCat === c.category }"
        :style="{ '--cat': metaOf(c.category).color, '--tint': metaOf(c.category).tint }"
        @click="pickCat(c.category)"
      >
        <span class="cat-mark">{{ metaOf(c.category).mark }}</span>
        <span class="cat-main">
          <b>{{ c.category }}</b>
          <small>{{ c.count }} 篇</small>
        </span>
      </button>
    </section>

    <div class="body">
      <main class="list-col">
        <div class="list-hd">
          <div class="list-title">
            {{ mode === 'mine' ? '我的文章' : activeCat || '全部文章' }}
            <span v-if="keyword" class="filter-chip" @click="clearSearch">“{{ keyword }}” ×</span>
            <span class="list-count">{{ total }} 篇</span>
          </div>
          <button
            v-if="isExpert"
            class="mine-btn"
            :class="{ on: mode === 'mine' }"
            @click="toggleMine"
          >
            {{ mode === 'mine' ? '看全部文章' : '我的文章' }}
          </button>
        </div>

        <p v-if="error" class="err">
          {{ error }}
          <button class="retry" @click="loadPage(1, false)">重试</button>
        </p>

        <div v-if="loading" class="loading">正在加载文章…</div>

        <template v-else-if="items.length">
          <div class="cards">
            <article v-for="it in items" :key="it.id" class="kcard" @click="open(it)">
              <div
                class="thumb"
                :style="{ '--cat': metaOf(it.category).color, '--tint': metaOf(it.category).tint }"
              >
                <span>{{ metaOf(it.category).mark }}</span>
              </div>
              <div class="kbody">
                <h3>
                  {{ it.title }}
                  <em v-if="it.status !== 1" class="state">{{ statusText(it.status) }}</em>
                </h3>
                <p class="excerpt">{{ it.excerpt }}</p>
                <div class="kmeta">
                  <span class="author">{{ it.authorName }}</span>
                  <span class="dot">·</span>
                  <span>{{ it.createdAt }}</span>
                  <span class="views">{{ it.viewCount }} 次阅读</span>
                </div>
              </div>
            </article>
          </div>

          <div class="more">
            <button v-if="hasMore" class="more-btn" :disabled="loadingMore" @click="loadMore">
              {{ loadingMore ? '加载中…' : '加载更多' }}
            </button>
            <span v-else class="end">共 {{ total }} 篇，已经到底了</span>
          </div>
        </template>

        <div v-else class="empty">
          <div class="empty-mark">知</div>
          <p>{{ emptyText }}</p>
          <button
            v-if="isExpert && mode === 'mine'"
            class="btn btn-primary"
            @click="router.push('/knowledge/new')"
          >
            写第一篇
          </button>
          <button v-else class="btn btn-ghost" @click="resetFilter">看全部文章</button>
        </div>
      </main>

      <aside class="rail">
        <section class="widget">
          <div class="widget-title">
            热门文章
            <small>按阅读量</small>
          </div>
          <ol v-if="hot.length" class="hot">
            <li v-for="(h, i) in hot" :key="h.id" @click="open(h)">
              <span class="rank" :class="{ top: i < 3 }">{{ i + 1 }}</span>
              <span class="hot-main">
                <b>{{ h.title }}</b>
                <small>{{ h.category }} · {{ h.viewCount }} 次阅读</small>
              </span>
            </li>
          </ol>
          <p v-else class="rail-empty">还没有阅读数据</p>
        </section>

        <section id="experts" class="widget">
          <div class="widget-title">
            专家榜
            <small>按文章浏览量</small>
          </div>
          <ul v-if="experts.length" class="experts">
            <li v-for="(e, i) in experts" :key="e.id">
              <span class="rank" :class="{ top: i < 3 }">{{ i + 1 }}</span>
              <span class="avatar">{{ (e.name || '专').slice(0, 1) }}</span>
              <span class="e-main">
                <b @click="openAuthor(e)">{{ e.name }}</b>
                <small :title="e.intro">{{ e.location || '农业专家' }}</small>
              </span>
              <span class="e-num">
                {{ e.articleCount }} 篇
                <small>{{ e.viewSum }} 阅读</small>
              </span>
            </li>
          </ul>
          <p v-else class="rail-empty">还没有专家发文</p>
        </section>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getUser } from '../../utils/auth'
import { toast } from '../../utils/toast'
import {
  listKnowledge,
  listMyKnowledge,
  getCategories,
  getHotKnowledge,
  getExpertRank
} from '../../api/knowledge'

const route = useRoute()
const router = useRouter()
const user = ref(getUser())
const isExpert = computed(() => !!user.value && user.value.role === 'EXPERT')

/** 四个分类的色板：色块、缩略图、标签都用这一套，和首页的米色底配得上 */
const META = {
  种植技术: { color: '#2D7A4F', tint: '#EAF3DE', mark: '种' },
  养殖技术: { color: '#0F6E56', tint: '#E1F5EE', mark: '养' },
  政策资讯: { color: '#BA7517', tint: '#FAEEDA', mark: '策' },
  市场行情: { color: '#534AB7', tint: '#EEEDFE', mark: '市' }
}

function metaOf(category) {
  return META[category] || { color: '#5F5E5A', tint: '#F1EFE8', mark: '知' }
}

const cats = ref(
  Object.keys(META).map((category) => ({ category, count: 0 }))
)
const items = ref([])
const total = ref(0)
const hasMore = ref(false)
const loading = ref(true)
const loadingMore = ref(false)
const error = ref('')
const activeCat = ref('')
const keyword = ref('')
const mode = ref('all')
const hot = ref([])
const experts = ref([])

const SIZE = 8

const emptyText = computed(() => {
  if (mode.value === 'mine') return '你还没有写过文章，写一篇技术要点吧'
  if (keyword.value.trim()) return '没有找到相关文章，换个关键词试试'
  if (activeCat.value) return '这个分类下还没有文章'
  return '还没有文章'
})

function statusText(status) {
  return status === 0 ? '草稿' : status === 2 ? '已下架' : '已发布'
}

async function fetchPage(p, append) {
  const params = {
    category: activeCat.value,
    keyword: keyword.value.trim(),
    page: p,
    size: SIZE
  }
  const data =
    mode.value === 'mine'
      ? await listMyKnowledge({ page: p, size: SIZE })
      : await listKnowledge(params)

  const rows = data.items || []
  items.value = append ? items.value.concat(rows) : rows
  total.value = data.total || 0
  hasMore.value = !!data.hasMore
}

async function loadPage(p, append) {
  if (!append) {
    loading.value = true
    error.value = ''
  }
  try {
    await fetchPage(p, append)
  } catch (e) {
    error.value = e.message || '文章加载失败'
    if (!append) items.value = []
    total.value = 0
    hasMore.value = false
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

function loadMore() {
  if (loadingMore.value || !hasMore.value) return
  loadingMore.value = true
  const next = Math.floor(items.value.length / SIZE) + 1
  loadPage(next, true)
}

function pickCat(category) {
  activeCat.value = activeCat.value === category ? '' : category
  mode.value = 'all'
  loadPage(1, false)
}

function applySearch() {
  mode.value = 'all'
  loadPage(1, false)
}

function clearSearch() {
  keyword.value = ''
  loadPage(1, false)
}

function resetFilter() {
  activeCat.value = ''
  keyword.value = ''
  mode.value = 'all'
  loadPage(1, false)
}

function toggleMine() {
  if (!isExpert.value) return
  mode.value = mode.value === 'mine' ? 'all' : 'mine'
  if (mode.value === 'mine') {
    activeCat.value = ''
    keyword.value = ''
  }
  loadPage(1, false)
}

function open(item) {
  router.push('/knowledge/' + item.id)
}

function openAuthor(expert) {
  if (!expert.id) return
  router.push('/u/' + expert.id)
}

async function loadSide() {
  try {
    const [catsData, hotData, expertData] = await Promise.all([
      getCategories(),
      getHotKnowledge(5),
      getExpertRank(5)
    ])
    if (catsData && Array.isArray(catsData.items)) {
      cats.value = catsData.items.map((c) => ({
        category: c.category,
        count: Number(c.count) || 0
      }))
    }
    hot.value = (hotData && hotData.items) || []
    experts.value = (expertData && expertData.items) || []
  } catch (e) {
    toast('侧栏数据加载失败', 'warn')
  }
}

onMounted(async () => {
  user.value = getUser()
  loadPage(1, false)
  await loadSide()
  // 首页「在线问答」入口带 #experts 进来，滚到专家榜
  if (route.hash === '#experts') {
    setTimeout(() => {
      const el = document.getElementById('experts')
      if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
    }, 80)
  }
})
</script>

<style scoped>
.page-hd {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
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

.hd-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.search {
  position: relative;
  display: flex;
  align-items: center;
  height: 36px;
  padding-left: 12px;
  padding-right: 4px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
}

.search:focus-within {
  border-color: var(--accent);
}

.search input {
  width: 158px;
  border: none;
  outline: none;
  background: transparent;
  font-size: 13px;
}

.search input::placeholder {
  color: var(--ink3);
}

.clear {
  width: 20px;
  height: 20px;
  border: none;
  background: transparent;
  color: var(--ink3);
  font-size: 15px;
  line-height: 1;
  cursor: pointer;
}

.search-btn {
  height: 26px;
  padding: 0 12px;
  border: none;
  border-radius: 5px;
  background: var(--surface2);
  color: var(--ink2);
  font-size: 12px;
  cursor: pointer;
}

.search-btn:hover {
  background: var(--accent);
  color: #fff;
}

.write-btn {
  height: 36px;
  padding: 0 16px;
  font-size: 13px;
}

/* 品类入口 */
.cats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  margin-bottom: 18px;
}

.cat {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 13px;
  text-align: left;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  cursor: pointer;
  transition: border-color 0.18s, background 0.18s;
}

.cat:hover {
  border-color: var(--cat);
}

.cat.on {
  background: var(--tint);
  border-color: var(--cat);
}

.cat-mark {
  width: 34px;
  height: 34px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 9px;
  background: var(--tint);
  color: var(--cat);
  font-size: 14px;
  font-weight: 700;
}

.cat.on .cat-mark {
  background: var(--cat);
  color: #fff;
}

.cat-main b {
  display: block;
  font-size: 13px;
  font-weight: 700;
}

.cat-main small {
  display: block;
  margin-top: 2px;
  font-size: 11px;
  color: var(--ink3);
}

/* 主体 */
.body {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 16px;
  align-items: start;
}

.list-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.list-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  font-weight: 700;
}

.list-count {
  font-size: 11px;
  font-weight: 400;
  color: var(--ink3);
}

.filter-chip {
  padding: 1px 7px;
  border-radius: 10px;
  background: var(--surface2);
  color: var(--ink2);
  font-size: 11px;
  font-weight: 400;
  cursor: pointer;
}

.filter-chip:hover {
  color: var(--accent);
}

.mine-btn {
  height: 28px;
  padding: 0 12px;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--ink2);
  font-size: 12px;
  cursor: pointer;
}

.mine-btn.on {
  border-color: var(--accent);
  color: var(--accent);
  background: #FBF0E9;
}

.cards {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.kcard {
  display: flex;
  gap: 12px;
  padding: 12px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  cursor: pointer;
  transition: border-color 0.18s, transform 0.18s;
}

.kcard:hover {
  border-color: #C9C0AC;
  transform: translateY(-1px);
}

.thumb {
  width: 62px;
  height: 62px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  background: var(--tint);
  color: var(--cat);
  font-size: 20px;
  font-weight: 700;
}

.kbody {
  flex: 1;
  min-width: 0;
}

.kbody h3 {
  font-size: 13.5px;
  font-weight: 700;
  line-height: 1.45;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.state {
  display: inline-block;
  margin-left: 4px;
  padding: 0 5px;
  border-radius: 4px;
  background: #FBF0E9;
  color: var(--accent);
  font-size: 10px;
  font-style: normal;
  font-weight: 400;
  vertical-align: 1px;
}

.excerpt {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.55;
  color: var(--ink3);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.kmeta {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-top: 7px;
  font-size: 11px;
  color: var(--ink3);
}

.kmeta .author {
  color: var(--ink2);
  font-weight: 700;
}

.views {
  margin-left: auto;
}

.more {
  display: flex;
  justify-content: center;
  padding: 16px 0 4px;
}

.more-btn {
  height: 34px;
  padding: 0 22px;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--surface);
  color: var(--ink2);
  font-size: 12px;
  cursor: pointer;
}

.more-btn:hover {
  border-color: var(--accent);
  color: var(--accent);
}

.more-btn:disabled {
  opacity: 0.6;
  cursor: default;
}

.end {
  font-size: 11px;
  color: var(--ink3);
}

.loading,
.err {
  padding: 26px 0;
  text-align: center;
  font-size: 12px;
  color: var(--ink3);
}

.err {
  color: var(--accent);
}

.retry {
  margin-left: 8px;
  border: none;
  background: none;
  color: var(--accent);
  font-size: 12px;
  text-decoration: underline;
  cursor: pointer;
}

.empty {
  padding: 46px 20px;
  text-align: center;
  background: var(--surface);
  border: 1.5px dashed var(--border);
  border-radius: var(--radius);
}

.empty-mark {
  width: 46px;
  height: 46px;
  margin: 0 auto 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  background: var(--surface2);
  color: var(--ink3);
  font-size: 18px;
  font-weight: 700;
}

.empty p {
  margin-bottom: 14px;
  font-size: 12px;
  color: var(--ink3);
}

/* 右侧栏 */
.rail {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.rail .widget {
  padding: 14px 16px;
}

.widget-title small {
  font-size: 11px;
  color: var(--ink3);
}

.hot {
  list-style: none;
}

.hot li {
  display: flex;
  gap: 8px;
  padding: 8px 0;
  border-bottom: 1px dashed var(--border);
  cursor: pointer;
}

.hot li:last-child {
  border-bottom: none;
}

.hot-main {
  flex: 1;
  min-width: 0;
}

.hot-main b {
  display: block;
  font-size: 12.5px;
  font-weight: 400;
  line-height: 1.45;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.hot li:hover b {
  color: var(--accent);
}

.hot-main small {
  display: block;
  margin-top: 3px;
  font-size: 11px;
  color: var(--ink3);
}

.rank {
  width: 14px;
  flex: none;
  font-size: 11px;
  color: var(--ink3);
  line-height: 1.6;
}

.rank.top {
  color: var(--accent);
  font-weight: 700;
}

.experts {
  list-style: none;
}

.experts li {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 0;
  border-bottom: 1px dashed var(--border);
}

.experts li:last-child {
  border-bottom: none;
}

.avatar {
  width: 28px;
  height: 28px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: var(--surface2);
  color: var(--ink2);
  font-size: 12px;
  font-weight: 700;
}

.e-main {
  flex: 1;
  min-width: 0;
}

.e-main b {
  font-size: 12.5px;
  cursor: pointer;
}

.e-main b:hover {
  color: var(--accent);
}

.e-main small {
  display: block;
  margin-top: 1px;
  font-size: 11px;
  color: var(--ink3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.e-num {
  flex: none;
  text-align: right;
  font-size: 11px;
  color: var(--ink2);
}

.e-num small {
  display: block;
  margin-top: 1px;
  font-size: 10px;
  color: var(--ink3);
}

.rail-empty {
  padding: 10px 0;
  font-size: 11px;
  color: var(--ink3);
}

@media (max-width: 900px) {
  .page-hd {
    flex-direction: column;
    align-items: flex-start;
  }

  .cats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .body {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 620px) {
  .search input {
    width: 120px;
  }

  .cards {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
