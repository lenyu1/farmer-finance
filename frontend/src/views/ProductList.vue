<template>
  <div class="page">
    <div class="head">
      <h2>货源大厅</h2>
      <router-link v-if="isFarmer" to="/products/new" class="btn">+ 发布货源</router-link>
    </div>

    <div class="card filter">
      <input v-model="keyword" placeholder="搜索农产品名称" @keyup.enter="load" />
      <select v-model="category" @change="load">
        <option value="">全部品类</option>
        <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
      </select>
      <button class="btn" @click="load">搜索</button>
      <button class="btn ghost" @click="reset">重置</button>
    </div>

    <p class="err" v-if="err">{{ err }}</p>

    <div class="grid">
      <router-link v-for="p in list" :key="p.id" :to="'/products/' + p.id" class="item">
        <div class="cover">
          <img v-if="p.imageUrl" :src="firstImage(p.imageUrl)" alt="" />
          <span v-else>暂无图片</span>
        </div>
        <div class="info">
          <div class="name">{{ p.productName }}</div>
          <div class="meta">{{ p.origin || '产地未填' }} · {{ p.category }}</div>
          <div class="bottom">
            <span class="price">¥{{ Number(p.price).toFixed(2) }}</span>
            <span class="unit">/斤</span>
            <span class="stock">库存 {{ p.stock }}</span>
          </div>
        </div>
      </router-link>
    </div>

    <div class="empty" v-if="!list.length && !err">暂无在售商品</div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'

const categories = ['粮食', '蔬菜', '水果', '禽畜', '水产', '其他']
const keyword = ref('')
const category = ref('')
const list = ref([])
const err = ref('')

const isFarmer = computed(() => {
  try {
    const u = JSON.parse(localStorage.getItem('rxt_user') || 'null')
    return u && u.role === 'FARMER'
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

const firstImage = (url) => String(url).split(',')[0]

async function load() {
  err.value = ''
  try {
    const query = `?keyword=${encodeURIComponent(keyword.value)}&category=${encodeURIComponent(category.value)}`
    list.value = await api('/product/list' + query)
  } catch (e) {
    err.value = e.message
    list.value = []
  }
}

function reset() {
  keyword.value = ''
  category.value = ''
  load()
}

onMounted(load)
</script>

<style scoped>
.page {
  max-width: 1000px;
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
  padding: 14px;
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
.btn.ghost {
  background: #fff;
  color: #2f7d4f;
  border: 1px solid #2f7d4f;
}
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(210px, 1fr));
  gap: 14px;
}
.item {
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  text-decoration: none;
  color: inherit;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.06);
}
.item:hover {
  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.12);
}
.cover {
  height: 140px;
  background: #f2f4f7;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #b0b8c4;
  font-size: 13px;
}
.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.info {
  padding: 12px;
}
.name {
  font-size: 15px;
  font-weight: 600;
  color: #22303f;
  margin-bottom: 4px;
}
.meta {
  font-size: 12px;
  color: #8a94a6;
  margin-bottom: 8px;
}
.bottom {
  display: flex;
  align-items: baseline;
  gap: 2px;
}
.price {
  color: #c0392b;
  font-size: 16px;
  font-weight: 600;
}
.unit {
  font-size: 12px;
  color: #8a94a6;
}
.stock {
  margin-left: auto;
  font-size: 12px;
  color: #8a94a6;
}
.empty {
  padding: 40px;
  text-align: center;
  color: #8a94a6;
  font-size: 14px;
}
.err {
  color: #c0392b;
  font-size: 13px;
}
</style>
