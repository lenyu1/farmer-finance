<template>
  <div class="page">
    <h2>融资审核</h2>

    <div class="card filter">
      <select v-model="auditStatus" @change="load">
        <option :value="0">待审核</option>
        <option :value="1">审核通过</option>
        <option :value="2">审核驳回</option>
        <option :value="3">已放款</option>
        <option :value="4">已还清</option>
      </select>
      <button class="btn ghost" @click="load">刷新</button>
    </div>

    <p class="err" v-if="err">{{ err }}</p>

    <div class="card">
      <table>
        <thead>
          <tr>
            <th>申请单号</th>
            <th>申请人</th>
            <th>申请金额</th>
            <th>期限/方式</th>
            <th>原因</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-for="a in list" :key="a.id">
            <tr>
              <td class="no">{{ a.applyNo }}</td>
              <td>
                {{ a.userName || '-' }}
                <span class="verify" :class="a.verifyStatus === 2 ? '' : 'warn'">
                  {{ a.verifyStatus === 2 ? '已实名' : '未实名' }}
                </span>
              </td>
              <td>¥{{ Number(a.amount).toFixed(2) }}</td>
              <td>{{ a.termMonths }} 个月 / {{ a.repayType }}</td>
              <td class="purpose">{{ a.purpose }}</td>
              <td>
                <span :class="['tag', statusClass(a.auditStatus)]">{{ statusMap[a.auditStatus] }}</span>
              </td>
              <td class="ops">
                <template v-if="a.auditStatus === 0">
                  <a href="javascript:;" @click="openAudit(a)">审核</a>
                </template>
                <span class="done" v-else>—</span>
              </td>
            </tr>
            <tr v-if="editingId === a.id">
              <td colspan="7" class="edit-cell">
                <div class="edit">
                  <div>
                    <label>核定金额（元）</label>
                    <input v-model.number="editForm.approvedAmount" type="number" min="0" step="100" />
                  </div>
                  <div class="grow">
                    <label>审核意见</label>
                    <input v-model="editForm.auditOpinion" placeholder="通过或驳回的理由" />
                  </div>
                  <button class="btn" @click="submitAudit(a, 1)">通过</button>
                  <button class="btn red" @click="submitAudit(a, 2)">驳回</button>
                  <button class="btn ghost" @click="editingId = null">取消</button>
                </div>
              </td>
            </tr>
          </template>
        </tbody>
      </table>
      <div class="empty" v-if="!list.length">没有该状态的申请</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'

const statusMap = { 0: '待审核', 1: '审核通过', 2: '审核驳回', 3: '已放款', 4: '已还清' }

const auditStatus = ref(0)
const list = ref([])
const err = ref('')
const editingId = ref(null)
const editForm = reactive({ approvedAmount: 0, auditOpinion: '' })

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

const statusClass = (s) => (s === 1 || s === 3 || s === 4 ? '' : s === 2 ? 'red' : 'gray')

async function load() {
  err.value = ''
  editingId.value = null
  try {
    list.value = await api('/finance/audit/list?auditStatus=' + auditStatus.value)
  } catch (e) {
    err.value = e.message
    list.value = []
  }
}

function openAudit(a) {
  editingId.value = a.id
  editForm.approvedAmount = a.amount
  editForm.auditOpinion = ''
}

async function submitAudit(a, result) {
  err.value = ''
  if (result === 1 && (!editForm.approvedAmount || editForm.approvedAmount <= 0)) {
    err.value = '通过时请填写核定金额'
    return
  }
  try {
    await api('/finance/' + a.id + '/audit', {
      method: 'PUT',
      body: {
        auditStatus: result,
        approvedAmount: result === 1 ? editForm.approvedAmount : 0,
        auditOpinion: editForm.auditOpinion
      }
    })
    await load()
  } catch (e) {
    err.value = e.message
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
  vertical-align: top;
}
th {
  color: #5b6472;
  font-weight: 500;
  background: #fafbfc;
}
.no {
  font-size: 12px;
  color: #8a94a6;
}
.purpose {
  max-width: 200px;
  font-size: 13px;
  color: #5b6472;
  line-height: 1.6;
}
.verify {
  display: inline-block;
  font-size: 11px;
  color: #2f7d4f;
  background: #eef7f1;
  padding: 1px 6px;
  border-radius: 8px;
  margin-left: 4px;
}
.verify.warn {
  color: #b26a00;
  background: #fff4e5;
}
.ops a {
  color: #2f7d4f;
  text-decoration: none;
}
.done {
  color: #b0b8c4;
}
.edit-cell {
  background: #fafbfc;
}
.edit {
  display: flex;
  gap: 10px;
  align-items: flex-end;
  flex-wrap: wrap;
}
.edit label {
  display: block;
  font-size: 12px;
  color: #8a94a6;
  margin-bottom: 4px;
}
.edit .grow {
  flex: 1;
  min-width: 200px;
}
.edit input {
  width: 130px;
  padding: 8px 10px;
  border: 1px solid #d0d7de;
  border-radius: 6px;
  outline: none;
  font-size: 14px;
}
.edit .grow input {
  width: 100%;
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
.btn.red {
  background: #c0392b;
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
