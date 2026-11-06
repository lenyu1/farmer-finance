<template>
  <div class="page">
    <h2>专家预约</h2>

    <div class="card">
      <h3>发起预约</h3>
      <div class="two">
        <div>
          <label>选择专家</label>
          <select v-model="form.expertId">
            <option value="">请选择</option>
            <option v-for="e in experts" :key="e.id" :value="e.id">
              {{ e.realName || e.name }}{{ e.phone ? '（' + e.phone + '）' : '' }}
            </option>
          </select>
        </div>
        <div>
          <label>预约时长（分钟）</label>
          <select v-model.number="form.duration">
            <option :value="30">30 分钟</option>
            <option :value="60">60 分钟</option>
            <option :value="120">120 分钟</option>
          </select>
        </div>
      </div>

      <label>预约时间</label>
      <input v-model="form.appointTime" type="datetime-local" />

      <label>预约主题</label>
      <input v-model="form.topic" placeholder="如：柑橘黄龙病防治现场指导" />

      <label>备注</label>
      <textarea v-model="form.remark" rows="2" placeholder="地点、联系方式等补充说明"></textarea>

      <p class="err" v-if="err">{{ err }}</p>
      <button class="btn" @click="submit">提交预约</button>
    </div>

    <div class="card">
      <h3>预约记录</h3>
      <table>
        <thead>
          <tr>
            <th>专家</th>
            <th>预约人</th>
            <th>时间</th>
            <th>主题</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="a in list" :key="a.id">
            <td>{{ a.expertName || '-' }}</td>
            <td>{{ a.userName || '-' }}</td>
            <td>{{ fmt(a.appointTime) }}</td>
            <td>{{ a.topic || '-' }}</td>
            <td>
              <span :class="['tag', statusClass(a.status)]">{{ statusMap[a.status] }}</span>
            </td>
            <td class="ops">
              <template v-if="isExpertOrAdmin && a.status === 0">
                <a href="javascript:;" @click="setStatus(a, 1)">确认</a>
                <a href="javascript:;" class="danger" @click="setStatus(a, 3)">拒绝</a>
              </template>
              <template v-if="a.status === 1">
                <a href="javascript:;" @click="setStatus(a, 2)">完成</a>
              </template>
              <template v-if="a.status === 0 && !isExpertOrAdmin">
                <a href="javascript:;" class="danger" @click="setStatus(a, 3)">取消</a>
              </template>
              <span class="done" v-if="a.status >= 2">—</span>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="empty" v-if="!list.length">还没有预约记录</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'

const statusMap = { 0: '待确认', 1: '已确认', 2: '已完成', 3: '已取消' }

const experts = ref([])
const list = ref([])
const err = ref('')
const form = reactive({ expertId: '', appointTime: '', duration: 60, topic: '', remark: '' })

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
const statusClass = (s) => (s === 1 ? '' : s === 3 ? 'gray' : 'orange')

const isExpertOrAdmin = computed(() => ['PARTNER', 'ADMIN'].includes((currentUser() || {}).role))

async function loadExperts() {
  try {
    experts.value = await api('/appointment/experts')
  } catch {
    experts.value = []
  }
}

async function loadList() {
  try {
    list.value = await api('/appointment/list')
  } catch (e) {
    err.value = e.message
  }
}

async function submit() {
  err.value = ''
  if (!form.expertId) {
    err.value = '请选择专家'
    return
  }
  if (!form.appointTime) {
    err.value = '请选择预约时间'
    return
  }
  try {
    await api('/appointment', {
      method: 'POST',
      body: {
        expertId: form.expertId,
        appointTime: String(form.appointTime).replace('T', ' ') + ':00',
        duration: form.duration,
        topic: form.topic,
        remark: form.remark
      }
    })
    alert('预约已提交，等待专家确认')
    form.topic = ''
    form.remark = ''
    await loadList()
  } catch (e) {
    err.value = e.message
  }
}

async function setStatus(a, status) {
  try {
    await api(`/appointment/${a.id}/status?status=${status}`, { method: 'PUT' })
    await loadList()
  } catch (e) {
    alert(e.message)
  }
}

onMounted(() => {
  loadExperts()
  loadList()
})
</script>

<style scoped>
.page {
  max-width: 900px;
  margin: 0 auto;
  padding: 24px 16px 40px;
}
h2 {
  font-size: 20px;
  margin: 0 0 16px;
}
h3 {
  font-size: 15px;
  margin: 0 0 12px;
}
.card {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.08);
  margin-bottom: 16px;
}
label {
  display: block;
  font-size: 13px;
  color: #5b6472;
  margin-bottom: 6px;
}
input,
select,
textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 9px 12px;
  margin-bottom: 12px;
  border: 1px solid #d0d7de;
  border-radius: 6px;
  outline: none;
  font-size: 14px;
  font-family: inherit;
}
input:focus,
select:focus,
textarea:focus {
  border-color: #2f7d4f;
}
.two {
  display: flex;
  gap: 12px;
}
.two > div {
  flex: 1;
}
.btn {
  background: #2f7d4f;
  color: #fff;
  border: none;
  padding: 9px 18px;
  border-radius: 6px;
  font-size: 14px;
  cursor: pointer;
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
.ops a {
  color: #2f7d4f;
  text-decoration: none;
  margin-right: 10px;
}
.ops .danger {
  color: #c0392b;
}
.done {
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
.tag.gray {
  background: #f0f2f5;
  color: #6b7280;
}
.tag.orange {
  background: #fff4e5;
  color: #b26a00;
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
