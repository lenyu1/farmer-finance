<template>
  <div class="page">
    <button class="back" @click="goBack">← 返回需求大厅</button>

    <div v-if="loading" class="widget"><p class="empty">正在加载需求…</p></div>

    <div v-else-if="error" class="widget">
      <p class="empty">{{ error }}</p>
      <button class="retry" @click="load">重新加载</button>
    </div>

    <template v-else-if="d">
      <div class="widget detail">
        <div class="head">
          <span class="cat-tag">{{ d.category }}</span>
          <span class="status" :class="statusClass">{{ d.statusText }}</span>
          <span class="time">发布于 {{ d.createdAt }}</span>
        </div>

        <h1 class="title">{{ d.title }}</h1>

        <div v-if="d.auditStatus !== 1" class="audit-banner" :class="d.auditStatus === 2 ? 'rejected' : 'pending'">
          {{ d.auditStatus === 2 ? '该需求已被驳回' : '该需求正在审核中' }}<span v-if="d.auditStatus === 2 && d.auditRemark">：{{ d.auditRemark }}</span>
        </div>

        <div class="facts">
          <div class="fact">
            <span class="k">需求数量</span>
            <span class="v">{{ fmtQty(d.quantity) }} {{ d.unit || '' }}</span>
          </div>
          <div class="fact">
            <span class="k">期望单价</span>
            <span class="v" :class="{ price: d.expectPrice != null }">
              {{ d.expectPrice != null ? '≤ ' + fmtPrice(d.expectPrice) + ' 元' : '面议' }}
            </span>
          </div>
          <div class="fact">
            <span class="k">交付日期</span>
            <span class="v">{{ d.deadline ? d.deadline + ' 前' : '面议' }}</span>
          </div>
        </div>

        <div class="section">
          <div class="section-title">需求说明</div>
          <p class="content">{{ d.content }}</p>
        </div>

        <div class="publisher">
          <span class="avatar">{{ initial }}</span>
          <div class="pub-main">
            <div class="pub-name">{{ d.publisherName }}</div>
            <div class="pub-sub">发布方</div>
          </div>
          <span class="cert">平台认证</span>
        </div>
      </div>

      <div class="foot-actions">
        <button class="btn btn-primary main" @click="contact">联系发布人</button>
        <button class="btn btn-ghost" @click="goBack">返回大厅</button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { toast } from '../../utils/toast'
import { getDemand } from '../../api/demand'
import { openChat } from '../../utils/chat'

const route = useRoute()
const router = useRouter()

const d = ref(null)
const loading = ref(false)
const error = ref('')

const initial = computed(() => {
  const name = d.value ? d.value.publisherName : ''
  return (name || '?').slice(0, 1)
})

const statusClass = computed(() => {
  const s = d.value ? d.value.status : 0
  return s === 1 ? 'st-done' : s === 2 ? 'st-mute' : 'st-wait'
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    d.value = await getDemand(route.params.id)
  } catch (e) {
    error.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function goBack() {
  router.push('/demands')
}

function contact() {
  if (!d.value) return
  openChat({ id: d.value.publisherId, name: d.value.publisherName, roleText: '投资方' })
  toast('已打开与发布人的对话', 'success')
}

function fmtQty(n) {
  const v = Number(n)
  return Number.isInteger(v) ? String(v) : v.toFixed(2)
}

function fmtPrice(n) {
  return Number(n).toFixed(2)
}

load()
</script>

<style scoped>
.page {
  padding-top: 22px;
}

.back {
  margin-bottom: 14px;
  font-size: 13px;
  color: var(--ink2);
  background: transparent;
  border: none;
  cursor: pointer;
}

.back:hover {
  color: var(--accent);
}

.detail {
  padding: 20px 22px;
}

.head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.cat-tag {
  font-size: 12px;
  color: #fff;
  background: var(--accent);
  border-radius: 4px;
  padding: 2px 8px;
}

.status {
  font-size: 12px;
  font-weight: 700;
  border-radius: 4px;
  padding: 2px 8px;
}

.st-wait {
  color: #c76b00;
  background: #fff3e0;
}

.st-done {
  color: var(--accent3);
  background: #e6f4ec;
}

.st-mute {
  color: var(--ink3);
  background: #f0efed;
}

.time {
  margin-left: auto;
  font-size: 11px;
  color: var(--ink3);
}

.title {
  font-size: 20px;
  font-weight: 700;
}

.audit-banner {
  margin-top: 12px;
  padding: 9px 12px;
  font-size: 12px;
  border-radius: var(--radius-sm);
}

.audit-banner.pending {
  color: #c76b00;
  background: #fff3e0;
}

.audit-banner.rejected {
  color: #a32d2d;
  background: #fcebeb;
}

.facts {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-top: 16px;
  padding: 14px 0;
  border-top: 1px dashed var(--border);
  border-bottom: 1px dashed var(--border);
}

.fact .k {
  display: block;
  font-size: 11px;
  color: var(--ink3);
}

.fact .v {
  display: block;
  margin-top: 4px;
  font-size: 15px;
  font-weight: 700;
}

.price {
  color: var(--accent);
}

.section {
  margin-top: 16px;
}

.section-title {
  font-size: 12px;
  font-weight: 700;
  color: var(--ink3);
  margin-bottom: 8px;
}

.content {
  font-size: 13px;
  line-height: 1.8;
  color: var(--ink2);
  white-space: pre-wrap;
}

.publisher {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 16px;
  padding: 11px 12px;
  background: #f7f4ec;
  border-radius: var(--radius-sm);
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: var(--accent);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.pub-name {
  font-size: 13px;
  font-weight: 700;
}

.pub-sub {
  font-size: 11px;
  color: var(--ink3);
}

.cert {
  margin-left: auto;
  font-size: 11px;
  color: var(--accent3);
  background: #e6f4ec;
  border-radius: 4px;
  padding: 2px 8px;
}

.foot-actions {
  display: flex;
  gap: 10px;
  margin-top: 14px;
}

.main {
  flex: 1;
}

.retry {
  display: block;
  padding: 7px 18px;
  margin: 0 auto 2px;
  font-size: 12px;
  color: var(--accent);
  background: #fff4ef;
  border: 1px solid #f3d6c7;
  border-radius: var(--radius-sm);
  cursor: pointer;
}
</style>
