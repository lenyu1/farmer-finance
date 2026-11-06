<template>
  <div class="page">
    <h2>我的钱包</h2>

    <div class="card balance-card" v-if="wallet">
      <div class="balance">
        <span class="label">可用余额</span>
        <span class="num">¥{{ Number(wallet.balance || 0).toFixed(2) }}</span>
      </div>
      <div class="frozen">
        冻结金额：¥{{ Number(wallet.frozenAmount || 0).toFixed(2) }}
      </div>
      <div class="recharge">
        <input v-model.number="amount" type="number" min="1" placeholder="充值金额" />
        <button class="btn" @click="recharge">模拟充值</button>
      </div>
      <p class="err" v-if="err">{{ err }}</p>
    </div>

    <div class="card">
      <h3>收支流水</h3>
      <table>
        <thead>
          <tr>
            <th>时间</th>
            <th>类型</th>
            <th>金额</th>
            <th>交易后余额</th>
            <th>业务</th>
            <th>备注</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="b in bills" :key="b.id">
            <td class="time">{{ fmt(b.createdAt) }}</td>
            <td>
              <span :class="['tag', b.tradeType === '入账' ? '' : 'red']">{{ b.tradeType }}</span>
            </td>
            <td :class="b.tradeType === '入账' ? 'in' : 'out'">
              {{ b.tradeType === '入账' ? '+' : '-' }}{{ Number(b.amount).toFixed(2) }}
            </td>
            <td>¥{{ Number(b.balanceAfter || 0).toFixed(2) }}</td>
            <td>{{ bizMap[b.bizType] || b.bizType || '-' }}</td>
            <td class="remark">{{ b.remark || '-' }}</td>
          </tr>
        </tbody>
      </table>
      <div class="empty" v-if="!bills.length">暂无流水记录</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'

const bizMap = { ORDER: '订单', LOAN: '放款', REPAY: '还款', RECHARGE: '充值' }

const wallet = ref(null)
const bills = ref([])
const amount = ref('')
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
    wallet.value = await api('/wallet')
  } catch (e) {
    err.value = e.message
  }
  try {
    bills.value = await api('/wallet/bill')
  } catch {
    bills.value = []
  }
}

async function recharge() {
  err.value = ''
  if (!amount.value || amount.value <= 0) {
    err.value = '请输入正确的充值金额'
    return
  }
  try {
    await api('/wallet/recharge', { method: 'POST', body: { amount: amount.value } })
    amount.value = ''
    await load()
  } catch (e) {
    err.value = e.message
  }
}

onMounted(load)
</script>

<style scoped>
.page {
  max-width: 860px;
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
.balance-card {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}
.balance .label {
  font-size: 13px;
  color: #8a94a6;
  display: block;
}
.balance .num {
  font-size: 26px;
  font-weight: 700;
  color: #2f7d4f;
}
.frozen {
  font-size: 13px;
  color: #8a94a6;
}
.recharge {
  margin-left: auto;
  display: flex;
  gap: 8px;
}
.recharge input {
  width: 130px;
  padding: 8px 10px;
  border: 1px solid #d0d7de;
  border-radius: 6px;
  outline: none;
  font-size: 14px;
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
.time {
  font-size: 12px;
  color: #8a94a6;
}
.in {
  color: #2f7d4f;
  font-weight: 600;
}
.out {
  color: #c0392b;
  font-weight: 600;
}
.remark {
  font-size: 13px;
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
  width: 100%;
}
</style>
