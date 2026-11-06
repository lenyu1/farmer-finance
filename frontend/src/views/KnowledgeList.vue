<template>
  <div class="page">
    <div class="head">
      <h2>农业知识</h2>
      <router-link v-if="canWrite" to="/knowledge/new" class="btn">+ 发布知识</router-link>
    </div>

    <div class="card filter">
      <input v-model="keyword" placeholder="搜索标题" @keyup.enter="load" />
      <select v-model="category" @change="load">
        <option value="">全部分类</option>
        <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
      </select>
      <button class="btn" @click="load">搜索</button>
    </div>

    <p class="err" v-if="err">{{ err }}</p>

    <div class="card list">
      <div class="row" v-for="k in list" :key="k.id">
        <div class="cover">
          <img v-if="k.coverUrl" :src="k.coverUrl" alt="" />
          <span v-else>知识</span>
        </div>
        <div class="body">
          <router-link :to="'/knowledge/' + k.id" class="title">{{ k.title }}</router-link>
          <p class="brief">{{ brief(k.content) }}</p>
          <div class="meta">
            <span class="tag">{{ k.category }}</span>
            <span>{{ k.authorName || '平台' }}</span>
            <span>{{ fmt(k.createdAt) }}</span>
            <span>浏览 {{ k.viewCount || 0 }}</span>
          </div>
        </div>
      </div>
      <div class="empty" v-if="!list.length">暂无文章</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'

const categories = ['种植技术', '养殖技术', '政策解读', '市场行情', '其他']
const keyword = ref('')
const category = ref('')
const list = ref([])
const err = ref('')

const canWrite = computed(() => {
  try {
    const u = JSON.parse(localStorage.getItem('rxt_user') || 'null')
    return u && ['PARTNER', 'ADMIN'].includes(u.role)
  } catch {
    return false
  }
})

function currentUser() {
  try {
    return JSON.parse(localStorage.getItem('rxt_user') || 'null')
  } catch {
    return null
  }
}

async function api(path, opt = {}) {
  const u = currentUser()
  const res = await fetch('/api' + path, {
    method: opt.method || 'GET',
    headers: { 'Content-Type': 'application/json', 'X-User-Id': u ? u.id : '' },
    body: opt.body === undefined ? undefined : JSON.stringify(opt.body)
  })
  const json = await res.json().catch(() => ({ code: 500, message: '返回内容不是 JSON' }))
  if (json.code !== 200) throw new Error(json.message || '请求失败')
  return json.data
}

const fmt = (s) => (s ? String(s).replace('T', ' ').slice(0, 16) : '-')
const brief = (t) => (t ? (t.length > 70 ? t.slice(0, 70) + '...' : t) : '')

async function load() {
  err.value = ''
  try {
    const q = `?keyword=${encodeURIComponent(keyword.value)}&category=${encodeURIComponent(category.value)}`
    list.value = await api('/knowledge/list' + q)
  } catch (e) {
    err.value = e.message
    list.value = []
  }
}

onMounted(load)
</script>

<style scoped>
.page {
  max-width: 900px;
  margin: 0 auto;
  padding: 24px 16px 40px;
}
.head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
}
h2 {
  font-size: 20px;
  margin: 0;
}
.card {
  background: #fff;
  border-radius: 8px;
  padding: 14px 16px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.08);
  margin-bottom: 16px;
}
.filter {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
.filter input,
.filter select {
  padding: 8px 10px;
  border: 1px solid #d0d7de;
  border-radius: 6px;
  font-size: 14px;
  outline: none;
}
.filter input {
  flex: 1;
  min-width: 180px;
}
.btn {
  background: #2f7d4f;
  color: #fff;
  border: none;
  padding: 8px 16px;
  border-radius: 6px;
  font-size: 14px;
  cursor: pointer;
  text-decoration: none;
}
.row {
  display: flex;
  gap: 14px;
  padding: 14px 0;
  border-bottom: 1px solid #f2f4f7;
}
.row:last-child {
  border-bottom: none;
}
.cover {
  width: 120px;
  height: 84px;
  border-radius: 6px;
  background: #f2f4f7;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #b0b8c4;
  font-size: 12px;
  flex-shrink: 0;
}
.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.body {
  flex: 1;
  min-width: 0;
}
.title {
  font-size: 16px;
  font-weight: 600;
  color: #22303f;
  text-decoration: none;
}
.title:hover {
  color: #2f7d4f;
}
.brief {
  margin: 6px 0 8px;
  font-size: 13px;
  color: #8a94a6;
  line-height: 1.6;
}
.meta {
  display: flex;
  gap: 12px;
  align-items: center;
  font-size: 12px;
  color: #b0b8c4;
}
.tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
  background: #eef7f1;
  color: #2f7d4f;
}
.empty {
  padding: 32px;
  text-align: center;
  color: #8a94a6;
  font-size: 13px;
}
.err {
  color: #c0392b;
  font-size: 13px;
}
</style>
