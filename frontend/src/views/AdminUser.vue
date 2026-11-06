<template>
  <div class="page">
    <h2>用户管理</h2>

    <div class="card filter">
      <input v-model="keyword" placeholder="搜索手机号或昵称" @keyup.enter="load" />
      <select v-model="role" @change="load">
        <option value="">全部角色</option>
        <option value="FARMER">农户</option>
        <option value="INVESTOR">投资方</option>
        <option value="PARTNER">合作方</option>
        <option value="ADMIN">管理员</option>
      </select>
      <button class="btn" @click="load">搜索</button>
    </div>

    <p class="err" v-if="err">{{ err }}</p>

    <div class="card">
      <table>
        <thead>
          <tr>
            <th>手机号</th>
            <th>昵称</th>
            <th>真实姓名</th>
            <th>角色</th>
            <th>实名</th>
            <th>账号</th>
            <th>注册时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="u in list" :key="u.id">
            <td>{{ u.phone }}</td>
            <td>{{ u.name }}</td>
            <td>{{ u.realName || '-' }}</td>
            <td>{{ roleMap[u.role] || u.role }}</td>
            <td>
              <span :class="['tag', verifyClass(u.verifyStatus)]">{{ verifyMap[u.verifyStatus] }}</span>
            </td>
            <td>
              <span :class="['tag', u.status === 1 ? '' : 'gray']">{{ u.status === 1 ? '正常' : '禁用' }}</span>
            </td>
            <td class="time">{{ fmt(u.createdAt) }}</td>
            <td class="ops">
              <a href="javascript:;" @click="toggleStatus(u)">{{ u.status === 1 ? '禁用' : '启用' }}</a>
              <template v-if="u.verifyStatus === 1">
                <a href="javascript:;" @click="auditVerify(u, 2)">实名通过</a>
                <a href="javascript:;" class="danger" @click="auditVerify(u, 3)">驳回</a>
              </template>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="empty" v-if="!list.length">没有符合条件的用户</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'

const roleMap = { FARMER: '农户', INVESTOR: '投资方', PARTNER: '合作方', ADMIN: '管理员' }
const verifyMap = { 0: '未认证', 1: '待审核', 2: '已通过', 3: '已驳回' }
const verifyClass = (s) => (s === 2 ? '' : s === 1 ? 'orange' : s === 3 ? 'red' : 'gray')

const keyword = ref('')
const role = ref('')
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
    const q = `?keyword=${encodeURIComponent(keyword.value)}&role=${role.value}`
    list.value = await api('/user/list' + q)
  } catch (e) {
    err.value = e.message
    list.value = []
  }
}

async function toggleStatus(u) {
  const target = u.status === 1 ? 0 : 1
  if (target === 0 && !confirm(`确定禁用「${u.name}」吗？禁用后无法登录。`)) return
  try {
    await api(`/user/${u.id}/status?status=${target}`, { method: 'PUT' })
    await load()
  } catch (e) {
    alert(e.message)
  }
}

async function auditVerify(u, verifyStatus) {
  try {
    await api(`/user/${u.id}/verify?verifyStatus=${verifyStatus}`, { method: 'PUT' })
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
.time {
  font-size: 12px;
  color: #8a94a6;
}
.ops a {
  color: #2f7d4f;
  text-decoration: none;
  margin-right: 10px;
  font-size: 13px;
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
.tag.orange {
  background: #fff4e5;
  color: #b26a00;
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
