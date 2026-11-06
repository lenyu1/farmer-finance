<template>
  <div class="page">
    <div class="head">
      <h2>我的货源</h2>
      <router-link to="/products/new" class="btn">+ 发布货源</router-link>
    </div>

    <p class="err" v-if="err">{{ err }}</p>

    <div class="card">
      <table>
        <thead>
          <tr>
            <th>商品名称</th>
            <th>品类</th>
            <th>单价</th>
            <th>库存</th>
            <th>审核</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="p in list" :key="p.id">
            <td>
              <router-link :to="'/products/' + p.id">{{ p.productName }}</router-link>
            </td>
            <td>{{ p.category }}</td>
            <td>¥{{ Number(p.price).toFixed(2) }}</td>
            <td>{{ p.stock }}</td>
            <td>
              <span :class="['tag', auditClass(p.auditStatus)]">{{ auditMap[p.auditStatus] }}</span>
            </td>
            <td>
              <span :class="['tag', p.status === 1 ? '' : 'gray']">{{ p.status === 1 ? '在售' : '已下架' }}</span>
            </td>
            <td class="ops">
              <router-link :to="'/products/' + p.id + '/edit'">编辑</router-link>
              <a href="javascript:;" @click="toggle(p)">{{ p.status === 1 ? '下架' : '上架' }}</a>
              <a href="javascript:;" class="danger" @click="remove(p)">删除</a>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="empty" v-if="!list.length">还没有发布货源</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'

const list = ref([])
const err = ref('')

const auditMap = { 0: '待审核', 1: '已通过', 2: '已驳回' }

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

const auditClass = (s) => (s === 1 ? '' : s === 2 ? 'red' : 'gray')

async function load() {
  err.value = ''
  try {
    list.value = await api('/product/mine')
  } catch (e) {
    err.value = e.message
  }
}

async function toggle(p) {
  try {
    await api(`/product/${p.id}/status?status=${p.status === 1 ? 0 : 1}`, { method: 'PUT' })
    await load()
  } catch (e) {
    alert(e.message)
  }
}

async function remove(p) {
  if (!confirm(`确定删除「${p.productName}」吗？`)) return
  try {
    await api('/product/' + p.id, { method: 'DELETE' })
    await load()
  } catch (e) {
    alert(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.page {
  max-width: 960px;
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
  padding: 8px 16px 16px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.08);
}
table {
  width: 100%;
  border-collapse: collapse;
  font-size: 14px;
}
th,
td {
  padding: 10px 8px;
  border-bottom: 1px solid #eef1f4;
  text-align: left;
}
th {
  color: #5b6472;
  font-weight: 500;
  background: #fafbfc;
}
a {
  color: #2f7d4f;
  text-decoration: none;
}
.ops a {
  margin-right: 10px;
}
.ops .danger {
  color: #c0392b;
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
.tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
  background: #eef7f1;
  color: #2f7d4f;
}
.tag.gray {
  background: #f0f2f5;
  color: #6b7280;
}
.tag.red {
  background: #fdecea;
  color: #c0392b;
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
