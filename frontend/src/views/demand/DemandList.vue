<template>
  <div class="page">
    <div class="hd">
      <h1 class="title">需求大厅</h1>
      <button class="btn btn-primary publish" @click="goPublish">＋ 发布需求</button>
    </div>

    <div class="tabs">
      <span class="tab" :class="{ on: tab === 'hall' }" @click="switchTab('hall')">大厅</span>
      <span class="tab" :class="{ on: tab === 'mine' }" @click="switchTab('mine')">我的</span>
    </div>

    <div v-if="tab === 'hall'" class="filters">
      <span
        v-for="cat in cats"
        :key="cat"
        class="cat"
        :class="{ active: activeCat === cat }"
        @click="activeCat = cat"
      >
        {{ cat }}
      </span>
      <select v-model="statusFilter" class="status-select" @change="load">
        <option :value="null">全部状态</option>
        <option :value="0">待响应</option>
        <option :value="1">已匹配</option>
        <option :value="2">已关闭</option>
      </select>
      <input
        v-model="keyword"
        class="search"
        placeholder="搜索标题 / 发布人"
        @keyup.enter="load"
      />
      <button class="btn btn-ghost search-btn" @click="load">搜索</button>
    </div>

    <div v-if="loading" class="widget"><p class="empty">正在加载需求…</p></div>

    <div v-else-if="error" class="widget">
      <p class="empty">{{ error }}</p>
      <button class="retry" @click="load">重新加载</button>
    </div>

    <div v-else-if="list.length" class="grid">
      <article
        v-for="d in list"
        :key="d.id"
        class="card"
        @click="goDetail(d)"
      >
        <div class="card-top">
          <span class="cat-tag">{{ d.category }}</span>
          <span v-if="tab === 'mine'" class="status" :class="auditStatusClass(d.auditStatus)">{{ d.auditStatusText }}</span>
          <span v-else class="status" :class="demandStatusClass(d.status)">{{ d.statusText }}</span>
        </div>
        <div class="card-title">{{ d.title }}</div>
        <div class="meta">数量 {{ fmtQty(d.quantity) }} {{ d.unit || '' }}<template v-if="d.expectPrice != null"> · 期望 ≤ <b class="price">{{ fmtPrice(d.expectPrice) }}</b> 元</template></div>
        <div class="meta" v-if="tab === 'mine'">需求状态：{{ d.statusText }}</div>
        <div class="meta" v-if="d.deadline">交付 {{ d.deadline }} 前</div>

        <div v-if="tab === 'mine' && d.auditStatus === 2" class="reject-box">
          <div v-if="d.auditRemark" class="reject-reason">驳回原因：{{ d.auditRemark }}</div>
          <button class="act act-resubmit" @click.stop="onResubmit(d)">修改后重新提交</button>
        </div>

        <div class="foot">
          <span>{{ d.publisherName }}</span>
          <span>{{ shortTime(d.createdAt) }}</span>
        </div>

        <div v-if="tab === 'mine'" class="actions" @click.stop>
          <button
            v-if="d.status === 0"
            class="act act-ghost"
            @click="onMatch(d)"
          >标记已匹配</button>
          <button
            v-if="d.status === 1"
            class="act act-ghost"
            @click="onUnmatch(d)"
          >取消匹配</button>
          <button
            v-if="d.status === 0 || d.status === 1"
            class="act act-ghost"
            @click="onClose(d)"
          >关闭</button>
          <button
            v-if="d.status === 2"
            class="act act-ghost"
            @click="onReopen(d)"
          >重新打开</button>
          <button class="act act-danger" @click="onRemove(d)">删除</button>
        </div>
      </article>
    </div>

    <div v-else class="widget"><p class="empty">暂无需求</p></div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { toast } from '../../utils/toast'
import {
  listDemands,
  listMyDemands,
  closeDemand,
  reopenDemand,
  matchDemand,
  unmatchDemand,
  removeDemand
} from '../../api/demand'

const router = useRouter()
const cats = ['全部', '粮食', '蔬菜', '水果', '禽畜', '水产']

const tab = ref('hall')
const activeCat = ref('全部')
const statusFilter = ref(null)
const keyword = ref('')
const list = ref([])
const loading = ref(false)
const error = ref('')

function switchTab(t) {
  tab.value = t
  load()
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    if (tab.value === 'mine') {
      list.value = await listMyDemands()
    } else {
      list.value = await listDemands({
        category: activeCat.value === '全部' ? undefined : activeCat.value,
        status: statusFilter.value,
        keyword: keyword.value || undefined
      })
    }
  } catch (e) {
    error.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function goDetail(d) {
  router.push('/demand/' + d.id)
}

function goPublish() {
  router.push('/demands/new')
}

function onResubmit(d) {
  router.push('/demands/' + d.id + '/edit')
}

async function onClose(d) {
  try {
    await closeDemand(d.id)
    toast('已关闭需求', 'success')
    load()
  } catch (e) {
    toast(e.message || '关闭失败', 'error')
  }
}

async function onReopen(d) {
  try {
    await reopenDemand(d.id)
    toast('已重新打开需求', 'success')
    load()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  }
}

async function onMatch(d) {
  try {
    await matchDemand(d.id)
    toast('已标记为匹配', 'success')
    load()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  }
}

async function onUnmatch(d) {
  try {
    await unmatchDemand(d.id)
    toast('已取消匹配', 'success')
    load()
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  }
}

async function onRemove(d) {
  try {
    await removeDemand(d.id)
    toast('已删除需求', 'success')
    load()
  } catch (e) {
    toast(e.message || '删除失败', 'error')
  }
}

function demandStatusClass(status) {
  return status === 1 ? 'st-done' : status === 2 ? 'st-mute' : 'st-wait'
}

function auditStatusClass(status) {
  return status === 1 ? 'st-done' : status === 2 ? 'st-fail' : 'st-wait'
}

function fmtQty(n) {
  const v = Number(n)
  return Number.isInteger(v) ? String(v) : v.toFixed(2)
}

function fmtPrice(n) {
  return Number(n).toFixed(2)
}

function shortTime(s) {
  if (!s) return ''
  return s.slice(5, 16)
}

onMounted(load)
</script>

<style scoped>
.page {
  padding-top: 22px;
}

.hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.title {
  font-size: 22px;
  font-weight: 700;
}

.publish {
  height: 40px;
}

.tabs {
  display: flex;
  gap: 4px;
  margin-bottom: 14px;
}

.tab {
  padding: 6px 16px;
  font-size: 13px;
  color: var(--ink2);
  border-radius: 8px;
  cursor: pointer;
}

.tab.on {
  color: var(--accent);
  font-weight: 700;
  background: #fff4ef;
}

.filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  padding-bottom: 12px;
  margin-bottom: 14px;
  border-bottom: 1px solid var(--border);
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

.status-select,
.search {
  height: 34px;
  padding: 0 10px;
  font-size: 13px;
  color: var(--ink);
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  outline: none;
}

.status-select {
  margin-left: auto;
}

.search {
  width: 180px;
}

.search-btn {
  height: 34px;
  padding: 0 14px;
  font-size: 13px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 14px;
}

.card {
  position: relative;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  padding: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.card:hover {
  border-color: var(--accent);
  box-shadow: var(--shadow-lg);
  transform: translateY(-2px);
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.cat-tag {
  font-size: 11px;
  color: var(--accent3);
  background: #e6f4ec;
  border-radius: 4px;
  padding: 2px 8px;
}

.status {
  font-size: 11px;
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

.st-fail {
  color: #a32d2d;
  background: #fcebeb;
}

.card-title {
  font-size: 14px;
  font-weight: 700;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.meta {
  margin-top: 6px;
  font-size: 12px;
  color: var(--ink2);
}

.price {
  color: var(--accent);
  font-weight: 700;
}

.foot {
  display: flex;
  justify-content: space-between;
  margin-top: 10px;
  padding-top: 9px;
  border-top: 1px dashed var(--border);
  font-size: 11px;
  color: var(--ink3);
}

.actions {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}

.act {
  flex: 1;
  height: 30px;
  font-size: 12px;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.act-ghost {
  color: var(--ink2);
  background: transparent;
  border: 1.5px solid var(--border);
}

.act-ghost:hover {
  border-color: var(--accent);
  color: var(--accent);
}

.act-danger {
  color: #a32d2d;
  background: transparent;
  border: 1.5px solid #f3c1c1;
}

.act-danger:hover {
  border-color: #a32d2d;
}

.reject-box {
  margin-top: 10px;
  padding: 9px 10px;
  background: #fcebeb;
  border-radius: var(--radius-sm);
}

.reject-reason {
  font-size: 12px;
  color: #a32d2d;
  line-height: 1.6;
  margin-bottom: 8px;
}

.act-resubmit {
  display: block;
  width: 100%;
  height: 30px;
  font-size: 12px;
  color: #fff;
  background: var(--accent);
  border: none;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.act-resubmit:hover {
  filter: brightness(0.95);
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
