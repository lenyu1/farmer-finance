<template>
  <section class="widget review">
    <div class="rv-hd">
      <div class="widget-title">商品评价</div>
      <span class="rv-count">{{ total }} 条</span>
    </div>

    <!-- 评分概览 -->
    <div v-if="scoreCount" class="rv-summary">
      <div class="rv-avg">
        <div class="rv-avg-num mono">{{ avgText }}</div>
        <div class="rv-stars">{{ stars(avgScore) }}</div>
        <div class="rv-avg-sub">{{ scoreCount }} 人已评分</div>
      </div>
      <div class="rv-dist">
        <div v-for="n in [5, 4, 3, 2, 1]" :key="n" class="rv-bar-row">
          <span class="rv-bar-k">{{ n }} 星</span>
          <span class="rv-track"><i :style="{ width: pct(n) + '%' }"></i></span>
          <span class="rv-bar-v mono">{{ dist[n - 1] || 0 }}</span>
        </div>
      </div>
    </div>

    <!-- 发表评价：资格由后端判断（须买过并已完成订单） -->
    <div v-if="mine" class="rv-mine">
      <div class="rv-mine-left">
        <span class="rv-mine-tag">已评价</span>
        <span class="rv-mine-text">{{ mine.content }}</span>
        <span class="rv-mine-stars">{{ stars(mine.score) }}</span>
      </div>
      <button class="rv-del-text" :disabled="removing" @click="removeMine">删除</button>
    </div>

    <div v-else-if="!canPost" class="rv-blocked">
      <span>{{ blockedText }}</span>
    </div>

    <div v-else class="rv-form">
      <div class="rv-form-hd">
        <span class="rv-form-title">写下你的评价</span>
        <span class="rv-picker">
          <button
            v-for="n in 5"
            :key="n"
            class="rv-star-btn"
            :class="{ on: n <= score }"
            :title="n + ' 星'"
            @click="score = n"
          >
            ★
          </button>
        </span>
        <span class="rv-score-text">{{ SCORE_TEXT[score] }}</span>
      </div>

      <textarea
        v-model="content"
        class="rv-input"
        maxlength="300"
        rows="3"
        placeholder="说说货源品质、发货速度、农户沟通情况，帮助其他买家判断…"
      ></textarea>

      <div class="rv-form-foot">
        <span class="rv-counter" :class="{ full: content.length >= 300 }">
          {{ content.length }}/300
        </span>
        <button class="btn btn-primary rv-submit" :disabled="submitting" @click="submit">
          {{ submitting ? '发布中…' : '发布评价' }}
        </button>
      </div>
    </div>

    <!-- 列表 -->
    <div v-if="loading" class="rv-hint">正在加载评价…</div>
    <div v-else-if="error" class="rv-hint">
      {{ error }}
      <button class="rv-retry" @click="loadFirst">重试</button>
    </div>
    <div v-else-if="!list.length" class="rv-hint">
      {{ canPost ? '还没有人评价这件商品，欢迎写下第一条' : '还没有人评价这件商品' }}
    </div>

    <ul v-else class="rv-list">
      <li v-for="c in list" :key="c.id" class="rv-item">
        <div class="rv-avatar">{{ (c.userName || '匿').slice(0, 1) }}</div>
        <div class="rv-main">
          <div class="rv-row1">
            <span
              class="rv-name"
              :class="{ linkable: c.userId && c.userRole !== 'ADMIN' }"
              @click="goProfile(c)"
            >{{ c.userName }}</span>
            <span class="rv-role">{{ roleName(c.userRole) }}</span>
            <span class="rv-time">{{ c.time }}</span>
            <button v-if="c.mine" class="rv-del-text" @click="removeMine">删除</button>
          </div>
          <div class="rv-stars small">{{ stars(c.score) }}</div>
          <p class="rv-text">{{ c.content }}</p>
        </div>
      </li>
    </ul>

    <button v-if="hasMore" class="rv-more" :disabled="loadingMore" @click="loadMore">
      {{ loadingMore ? '加载中…' : '查看更早的评价' }}
    </button>
  </section>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { listComments, addComment, removeComment } from '../api/comment'
import { roleName } from '../utils/auth'
import { toast } from '../utils/toast'

const router = useRouter()

const props = defineProps({
  targetType: { type: String, default: 'PRODUCT' },
  targetId: { type: String, required: true },
  /** 父级额外限制，与后端返回的资格取交集 */
  canComment: { type: Boolean, default: true },
  disabledText: { type: String, default: '' }
})

const SCORE_TEXT = { 1: '很差', 2: '一般', 3: '还行', 4: '满意', 5: '非常满意' }

const PAGE_SIZE = 5

const list = ref([])
const total = ref(0)
const avgScore = ref(0)
const scoreCount = ref(0)
const dist = ref([0, 0, 0, 0, 0])
const mine = ref(null)
const page = ref(1)
const hasMore = ref(false)

/** 后端返回的评价资格：必须买过并已完成订单 */
const serverCanComment = ref(true)
const serverReason = ref('')

const loading = ref(true)
const loadingMore = ref(false)
const error = ref('')

const score = ref(5)
const content = ref('')
const submitting = ref(false)
const removing = ref(false)

const avgText = computed(() => Number(avgScore.value || 0).toFixed(1))

/** 表单是否显示：后端资格 + 父级限制，两者都满足才行 */
const canPost = computed(() => serverCanComment.value && props.canComment)

/** 不能评价时显示的说明，优先后端给出的具体原因 */
const blockedText = computed(
  () => serverReason.value || props.disabledText || '当前账号不能评价这件商品'
)

function stars(value) {
  const n = Math.round(Number(value) || 0)
  return '★'.repeat(Math.max(0, Math.min(5, n))) + '☆'.repeat(Math.max(0, 5 - n))
}

function pct(n) {
  if (!scoreCount.value) return 0
  return Math.round(((dist.value[n - 1] || 0) / scoreCount.value) * 100)
}

function fill(data) {
  total.value = data.total || 0
  avgScore.value = data.avgScore || 0
  scoreCount.value = data.scoreCount || 0
  dist.value = Array.isArray(data.dist) && data.dist.length === 5 ? data.dist : [0, 0, 0, 0, 0]
  mine.value = data.mine || null
  hasMore.value = !!data.hasMore
  serverCanComment.value = data.canComment !== false
  serverReason.value = data.canCommentReason || ''
}

async function loadFirst() {
  loading.value = true
  error.value = ''
  try {
    const data = await listComments(props.targetType, props.targetId, { page: 1, size: PAGE_SIZE })
    list.value = data.list || []
    page.value = 1
    fill(data)
  } catch (e) {
    error.value = e.message || '评价加载失败'
  } finally {
    loading.value = false
  }
}

async function loadMore() {
  if (loadingMore.value) return
  loadingMore.value = true
  try {
    const next = page.value + 1
    const data = await listComments(props.targetType, props.targetId, { page: next, size: PAGE_SIZE })
    list.value = list.value.concat(data.list || [])
    page.value = next
    fill(data)
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    loadingMore.value = false
  }
}

async function submit() {
  if (submitting.value) return
  const text = content.value.trim()
  if (!text) {
    toast('请先写点评价内容', 'warn')
    return
  }
  submitting.value = true
  try {
    await addComment({
      targetType: props.targetType,
      targetId: props.targetId,
      content: text,
      score: score.value
    })
    toast('评价已发布', 'success')
    content.value = ''
    score.value = 5
    await loadFirst()
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    submitting.value = false
  }
}

/** 评论人昵称可点进个人主页；管理员不生成入口 */
function goProfile(c) {
  if (!c || !c.userId) return
  if (c.userRole === 'ADMIN') return
  router.push('/u/' + c.userId)
}

async function removeMine() {
  if (!mine.value || removing.value) return
  if (!window.confirm('确定删除这条评价？删除后可以重新评价')) return
  removing.value = true
  try {
    await removeComment(mine.value.id)
    toast('评价已删除', 'success')
    await loadFirst()
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    removing.value = false
  }
}

watch(
  () => props.targetId,
  (val) => {
    if (val) loadFirst()
  }
)

onMounted(loadFirst)
</script>

<style scoped>
.review {
  margin-top: 18px;
}

.rv-hd {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rv-count {
  padding: 1px 8px;
  font-size: 11px;
  color: var(--ink3);
  background: var(--surface2);
  border-radius: 10px;
}

/* 评分概览 */
.rv-summary {
  display: grid;
  grid-template-columns: 150px 1fr;
  gap: 20px;
  align-items: center;
  margin-top: 14px;
  padding: 14px 16px;
  background: #FFFBF6;
  border: 1px solid #F1E4D3;
  border-radius: var(--radius-sm);
}

.rv-avg {
  text-align: center;
  border-right: 1px dashed #EBDCC8;
}

.rv-avg-num {
  font-size: 34px;
  font-weight: 700;
  line-height: 1.1;
  color: var(--accent);
}

.rv-stars {
  margin-top: 2px;
  font-size: 13px;
  letter-spacing: 2px;
  color: #E8A33D;
}

.rv-stars.small {
  margin-top: 4px;
  font-size: 11px;
}

.rv-avg-sub {
  margin-top: 3px;
  font-size: 11px;
  color: var(--ink3);
}

.rv-dist {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.rv-bar-row {
  display: grid;
  grid-template-columns: 34px 1fr 28px;
  gap: 8px;
  align-items: center;
}

.rv-bar-k,
.rv-bar-v {
  font-size: 11px;
  color: var(--ink3);
}

.rv-bar-v {
  text-align: right;
}

.rv-track {
  height: 6px;
  overflow: hidden;
  background: #EFE7D8;
  border-radius: 3px;
}

.rv-track i {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #F0B961, #E8A33D);
  border-radius: 3px;
  transition: width 0.3s;
}

/* 表单 */
.rv-form {
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px dashed var(--border);
}

.rv-form-hd {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.rv-form-title {
  font-size: 13px;
  font-weight: 700;
}

.rv-picker {
  display: flex;
  gap: 2px;
}

.rv-star-btn {
  padding: 0 1px;
  font-size: 18px;
  line-height: 1;
  color: #D8CFBC;
  background: none;
  border: none;
  cursor: pointer;
  transition: color 0.12s, transform 0.12s;
}

.rv-star-btn.on {
  color: #E8A33D;
}

.rv-star-btn:hover {
  transform: scale(1.12);
}

.rv-score-text {
  font-size: 11px;
  color: var(--ink3);
}

.rv-input {
  width: 100%;
  min-height: 74px;
  margin-top: 10px;
  padding: 10px 12px;
  font-family: inherit;
  font-size: 13px;
  line-height: 1.7;
  color: var(--ink);
  background: var(--surface2);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  resize: vertical;
  outline: none;
  transition: border-color 0.16s, background 0.16s;
}

.rv-input:focus {
  background: var(--surface);
  border-color: var(--accent2);
}

.rv-form-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 10px;
}

.rv-counter {
  font-size: 11px;
  color: var(--ink3);
}

.rv-counter.full {
  color: var(--accent);
}

.rv-submit {
  min-width: 110px;
  height: 36px;
  font-size: 13px;
}

/* 我的评价 */
.rv-mine {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 14px;
  padding: 10px 12px;
  background: #FFF8F3;
  border: 1px solid #F3DCCB;
  border-radius: var(--radius-sm);
}

.rv-mine-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.rv-mine-tag {
  flex: none;
  padding: 1px 7px;
  font-size: 10px;
  color: var(--accent3);
  background: #EAF3EC;
  border-radius: 3px;
}

.rv-mine-text {
  overflow: hidden;
  font-size: 12px;
  color: var(--ink2);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rv-mine-stars {
  flex: none;
  font-size: 11px;
  color: #E8A33D;
  letter-spacing: 1px;
}

.rv-del-text {
  margin-left: auto;
  padding: 0;
  font-size: 11px;
  color: var(--ink3);
  background: none;
  border: none;
  cursor: pointer;
  white-space: nowrap;
}

.rv-del-text:hover {
  color: var(--accent);
}

.rv-blocked {
  margin-top: 14px;
  padding: 10px 12px;
  font-size: 12px;
  color: var(--ink3);
  background: var(--surface2);
  border-radius: var(--radius-sm);
}

/* 列表 */
.rv-hint {
  padding: 22px 0 6px;
  font-size: 12px;
  color: var(--ink3);
  text-align: center;
}

.rv-retry {
  margin-left: 8px;
  font-size: 12px;
  color: var(--accent);
  background: none;
  border: none;
  cursor: pointer;
}

.rv-list {
  list-style: none;
  margin-top: 6px;
}

.rv-item {
  display: flex;
  gap: 12px;
  padding: 14px 0;
  border-bottom: 1px dashed var(--border);
}

.rv-item:last-child {
  border-bottom: none;
}

.rv-avatar {
  flex: none;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
  color: #fff;
  background: var(--accent2);
  border-radius: 50%;
}

.rv-main {
  min-width: 0;
  flex: 1;
}

.rv-row1 {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rv-name {
  font-size: 13px;
  font-weight: 700;
}

.rv-name.linkable {
  cursor: pointer;
}

.rv-name.linkable:hover {
  color: var(--accent);
}

.rv-role {
  padding: 1px 6px;
  font-size: 10px;
  color: var(--accent3);
  background: #EAF3EC;
  border-radius: 3px;
}

.rv-time {
  font-size: 11px;
  color: #A9A191;
}

.rv-text {
  margin-top: 4px;
  font-size: 13px;
  line-height: 1.75;
  color: var(--ink2);
  white-space: pre-wrap;
  word-break: break-word;
}

.rv-more {
  display: block;
  width: 100%;
  padding: 9px 0;
  margin-top: 10px;
  font-size: 12px;
  color: var(--ink2);
  background: var(--surface2);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.rv-more:hover:not(:disabled) {
  color: var(--accent);
  border-color: #E4D6C2;
}

@media (max-width: 720px) {
  .rv-summary {
    grid-template-columns: 1fr;
    gap: 12px;
  }

  .rv-avg {
    border-right: none;
    border-bottom: 1px dashed #EBDCC8;
    padding-bottom: 10px;
  }
}
</style>
