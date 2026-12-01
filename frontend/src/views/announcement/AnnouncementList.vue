<template>
  <div class="page">
    <div class="hd">
      <div>
        <h1 class="title">平台公告</h1>
        <p class="sub">平台动态、规则调整与重要通知</p>
      </div>
    </div>

    <div v-if="loading" class="widget"><p class="empty">正在加载公告…</p></div>

    <div v-else-if="error" class="widget">
      <p class="empty">{{ error }}</p>
      <button class="btn retry" @click="load">重新加载</button>
    </div>

    <div v-else-if="!list.length" class="widget"><p class="empty">暂无公告</p></div>

    <div v-else class="cards">
      <article
        v-for="a in list"
        :key="a.id"
        class="item"
        :class="{ top: a.isTop }"
        @click="openDetail(a)"
      >
        <div class="item-main">
          <span v-if="a.isTop" class="top-badge">置顶</span>
          <span class="item-title">{{ a.title }}</span>
        </div>
        <div class="item-side">
          <span class="item-time">{{ a.createdAt }}</span>
          <span class="item-arrow">›</span>
        </div>
      </article>

      <div class="foot">共 {{ list.length }} 条公告 · 已全部加载</div>
    </div>

    <!-- 公告详情浮窗 -->
    <div v-if="active" class="mask" @click.self="active = null">
      <div class="dialog">
        <div class="dialog-hd">
          <div class="dialog-title">
            <span v-if="active.isTop" class="top-badge">置顶</span>
            <span class="dialog-title-text">{{ active.title }}</span>
          </div>
          <button class="dialog-x" @click="active = null">×</button>
        </div>
        <p class="dialog-content">{{ active.content }}</p>
        <div class="dialog-meta">{{ active.createdAt }} · {{ active.publisherName }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { listAnnouncements } from '../../api/announcement'

const list = ref([])
const loading = ref(true)
const error = ref('')
const active = ref(null)

async function load() {
  loading.value = true
  error.value = ''
  try {
    list.value = await listAnnouncements()
  } catch (e) {
    error.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function openDetail(a) {
  active.value = a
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
  margin-bottom: 18px;
}

.title {
  font-size: 22px;
  font-weight: 700;
}

.sub {
  margin-top: 6px;
  font-size: 13px;
  color: var(--ink3);
}

.cards {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 15px 18px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s;
}

.item:hover {
  border-color: var(--accent);
  background: #fff4ef;
}

.item.top {
  border-left: 3px solid var(--accent);
}

.item-main {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.item-title {
  font-size: 14px;
  font-weight: 700;
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.top-badge {
  flex-shrink: 0;
  padding: 1px 8px;
  border-radius: 4px;
  background: var(--accent);
  color: #fff;
  font-size: 11px;
  font-weight: 400;
}

.item-side {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.item-time {
  font-size: 12px;
  color: var(--ink3);
}

.item-arrow {
  font-size: 18px;
  line-height: 1;
  color: var(--ink3);
}

.foot {
  padding: 10px 0 4px;
  text-align: center;
  font-size: 12px;
  color: var(--ink3);
}

/* 详情浮窗 */
.mask {
  position: fixed;
  inset: 0;
  z-index: 200;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background: rgba(40, 30, 20, 0.38);
}

.dialog {
  width: 520px;
  max-width: 100%;
  max-height: 76vh;
  display: flex;
  flex-direction: column;
  padding: 20px 22px 18px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow-lg);
}

.dialog-hd {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.dialog-title {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  flex: 1;
}

.dialog-title-text {
  font-size: 16px;
  font-weight: 700;
  line-height: 1.5;
}

.dialog-x {
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  font-size: 20px;
  line-height: 1;
  color: var(--ink3);
  background: transparent;
  border: none;
  border-radius: 50%;
  cursor: pointer;
}

.dialog-x:hover {
  color: var(--ink);
  background: var(--surface2);
}

.dialog-content {
  font-size: 14px;
  color: var(--ink2);
  line-height: 1.8;
  white-space: pre-wrap;
  overflow-y: auto;
}

.dialog-meta {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed var(--border);
  font-size: 12px;
  color: var(--ink3);
}

.retry {
  display: block;
  margin: 12px auto 0;
  height: 36px;
  padding: 0 18px;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--ink2);
  cursor: pointer;
}
</style>
