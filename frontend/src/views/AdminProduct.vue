<template>
  <div class="page">
    <h2>货源审核</h2>

    <div class="card filter">
      <select v-model="auditStatus" @change="load">
        <option :value="0">待审核</option>
        <option :value="1">已通过</option>
        <option :value="2">已驳回</option>
      </select>
      <button class="btn ghost" @click="load">刷新</button>
    </div>

    <p class="err" v-if="err">{{ err }}</p>

    <div class="card">
      <table>
        <thead>
          <tr>
            <th>商品名称</th>
            <th>发布人</th>
            <th>品类</th>
            <th>单价</th>
            <th>库存</th>
            <th>上架时间</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="p in list" :key="p.id">
            <td>
              <router-link :to="'/products/' + p.id">{{ p.productName }}</router-link>
            </td>
            <td>{{ p.userName || '-' }}</td>
            <td>{{ p.category }}</td>
            <td>¥{{ Number(p.price).toFixed(2) }}</td>
            <td>{{ p.stock }}</td>
            <td class="time">{{ fmt(p.listedAt) }}</td>
            <td>
              <span :class="['tag', p.auditStatus === 1 ? '' : p.auditStatus === 2 ? 'red' : 'gray']">
                {{ auditMap[p.auditStatus] }}
              </span>
            </td>
            <td class="ops">
              <template v-if="p.auditStatus === 0">
                <a href="javascript:;" @click="audit(p, 1)">通过</a>
                <a href="javascript:;" class="danger" @click="audit(p, 2)">驳回</a>
              </template>
              <span class="done" v-else>—</span>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="empty" v-if="!list.length">没有该状态的商品</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'

const auditMap = { 0: '待审核', 1: '已通过', 2: '已驳回' }

const auditStatus = ref(0)
const list = ref([])
const err = ref('')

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

async function load() {
  err.value = ''
  try {
    list.value = await api('/product/audit/list?auditStatus=' + auditStatus.value)
  } catch (e) {
    err.value = e.message
    list.value = []
  }
}

async function audit(p, result) {
  const tip = result === 1 ? '通过' : '驳回'
  if (!confirm(`确定${tip}「${p.productName}」吗？`)) return
  try {
    await api(`/product/${p.id}/audit?auditStatus=${result}`, { method: 'PUT' })
    await load()
  } catch (e) {
    alert(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.page {
  max-width: 1000px;
  margin: 0 auto;
  padding: 24px 16px 40px;
}
h2 {
  font-size: 20px;
  margin: 0 0 16px;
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
}
.filter select {
  padding: 8px 10px;
  border: 1px solid #d0d7de;
  border-radius: 6px;
  font-size: 14px;
  outline: none;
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
.time {
  font-size: 12px;
  color: #8a94a6;
}
.ops a {
  margin-right: 10px;
}
.ops .danger {
  color: #c0392b;
}
.done {
  color: #b0b8c4;
}
.btn {
  background: #2f7d4f;
  color: #fff;
  border: none;
  padding: 8px 16px;
  border-radius: 6px;
  font-size: 14px;
  cursor: pointer;
}
.btn.ghost {
  background: #fff;
  color: #2f7d4f;
  border: 1px solid #2f7d4f;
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
  padding: 28px;
  text-align: center;
  color: #8a94a6;
  font-size: 13px;
}
.err {
  color: #c0392b;
  font-size: 13px;
}
</style>
