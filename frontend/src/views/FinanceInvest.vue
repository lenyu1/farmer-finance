<template>
  <div class="page">
    <h2>待认投项目</h2>
    <p class="hint">这里只显示已通过审核、尚未放款的融资申请。认投后系统生成放款记录并计入钱包流水。</p>

    <p class="err" v-if="err">{{ err }}</p>

    <div class="card">
      <div class="item" v-for="a in list" :key="a.id">
        <div class="i-head">
          <b>{{ a.applyNo }}</b>
          <span class="tag">已过审</span>
          <span class="amount">核定 ¥{{ Number(a.approvedAmount || a.amount).toFixed(2) }}</span>
        </div>
        <div class="meta">
          <span>申请人：{{ a.userName || '-' }}</span>
          <span>期限：{{ a.termMonths }} 个月</span>
          <span>还款方式：{{ a.repayType }}</span>
          <span>申请时间：{{ fmt(a.createdAt) }}</span>
        </div>
        <p class="purpose">{{ a.purpose }}</p>
        <div class="ops">
          <button class="btn" @click="invest(a)">我要认投</button>
        </div>
      </div>
      <div class="empty" v-if="!list.length">暂无可认投项目</div>
    </div>

    <h2>我的认投记录</h2>
    <div class="card">
      <table>
        <thead>
          <tr>
            <th>申请单号</th>
            <th>放款金额</th>
            <th>放款时间</th>
            <th>已还金额</th>
            <th>还款状态</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="r in records" :key="r.id">
            <td class="no">{{ r.applyNo }}</td>
            <td>¥{{ Number(r.amount).toFixed(2) }}</td>
            <td>{{ fmt(r.lendTime) }}</td>
            <td>¥{{ Number(r.repayAmount || 0).toFixed(2) }}</td>
            <td>
              <span :class="['tag', r.repayStatus === 2 ? '' : 'gray']">{{ repayMap[r.repayStatus] }}</span>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="empty" v-if="!records.length">还没有认投记录</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'

const repayMap = { 0: '未还款', 1: '部分还款', 2: '已还清', 3: '已逾期' }

const list = ref([])
const records = ref([])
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
    list.value = await api('/finance/invest/list')
  } catch (e) {
    err.value = e.message
    list.value = []
  }
  try {
    records.value = await api('/finance/my/investments')
  } catch {
    records.value = []
  }
}

async function invest(a) {
  const input = prompt('请输入认投金额（元）', String(a.approvedAmount || a.amount))
  if (input === null) return
  const amount = Number(input)
  if (!amount || amount <= 0) {
    alert('认投金额必须大于 0')
    return
  }
  try {
    await api('/finance/' + a.id + '/invest', { method: 'POST', body: { amount } })
    alert('认投成功')
    await load()
  } catch (e) {
    alert(e.message)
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
h2 {
  font-size: 20px;
  margin: 0 0 12px;
}
.hint {
  font-size: 13px;
  color: #8a94a6;
  margin: 0 0 14px;
}
.card {
  background: #fff;
  border-radius: 8px;
  padding: 14px 16px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.08);
  margin-bottom: 20px;
}
.item {
  padding: 14px 0;
  border-bottom: 1px solid #f2f4f7;
}
.item:last-child {
  border-bottom: none;
}
.i-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.i-head b {
  font-size: 15px;
  color: #22303f;
}
.amount {
  margin-left: auto;
  color: #c0392b;
  font-weight: 600;
}
.meta {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
  font-size: 12px;
  color: #8a94a6;
  margin-top: 8px;
}
.purpose {
  margin: 8px 0 10px;
  font-size: 14px;
  color: #5b6472;
  line-height: 1.7;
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
.no {
  font-size: 12px;
  color: #8a94a6;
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
