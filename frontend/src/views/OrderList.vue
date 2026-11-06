<template>
  <div class="page">
    <h2>我的订单</h2>

    <div class="tabs">
      <button :class="['tab', type === 'buy' ? 'on' : '']" @click="switchType('buy')">我买到的</button>
      <button :class="['tab', type === 'sell' ? 'on' : '']" @click="switchType('sell')">我卖出的</button>
    </div>

    <p class="err" v-if="err">{{ err }}</p>

    <div class="card">
      <table>
        <thead>
          <tr>
            <th>订单号</th>
            <th>商品</th>
            <th>数量</th>
            <th>金额</th>
            <th>{{ type === 'buy' ? '卖家' : '买家' }}</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="o in list" :key="o.id">
            <td class="no">{{ o.orderNo }}</td>
            <td>{{ o.productName }}</td>
            <td>{{ o.count }}</td>
            <td class="sum">¥{{ Number(o.totalAmount).toFixed(2) }}</td>
            <td>{{ type === 'buy' ? o.sellerName : o.buyerName }}</td>
            <td>
              <span :class="['tag', statusClass(o.orderStatus)]">{{ statusMap[o.orderStatus] }}</span>
            </td>
            <td class="ops">
              <template v-if="type === 'buy' && o.orderStatus === 0">
                <a href="javascript:;" @click="act(o, 'pay')">付款</a>
                <a href="javascript:;" class="danger" @click="act(o, 'cancel')">取消</a>
              </template>
              <template v-if="type === 'sell' && o.orderStatus === 1">
                <a href="javascript:;" @click="ship(o)">发货</a>
              </template>
              <template v-if="type === 'buy' && o.orderStatus === 2">
                <a href="javascript:;" @click="act(o, 'finish')">确认收货</a>
              </template>
              <span class="done" v-if="o.orderStatus === 3 || o.orderStatus === 4">—</span>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="empty" v-if="!list.length">{{ type === 'buy' ? '还没有买过东西' : '还没有卖出记录' }}</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'

const type = ref('buy')
const list = ref([])
const err = ref('')

const statusMap = { 0: '待付款', 1: '待发货', 2: '已发货', 3: '已完成', 4: '已取消' }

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

const statusClass = (s) => (s === 3 ? '' : s === 4 ? 'gray' : 'orange')

async function load() {
  err.value = ''
  try {
    list.value = await api('/order/list?type=' + type.value)
  } catch (e) {
    err.value = e.message
    list.value = []
  }
}

function switchType(t) {
  type.value = t
  load()
}

async function act(o, action) {
  if (action === 'cancel' && !confirm('确定取消该订单？')) return
  try {
    await api(`/order/${o.id}/${action}`, { method: 'PUT' })
    await load()
  } catch (e) {
    alert(e.message)
  }
}

async function ship(o) {
  const logisticsNo = prompt('请输入物流单号（可留空）', '')
  if (logisticsNo === null) return
  try {
    await api(`/order/${o.id}/ship`, { method: 'PUT', body: { logisticsNo } })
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
h2 {
  font-size: 20px;
  margin: 0 0 16px;
}
.tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 14px;
}
.tab {
  padding: 8px 18px;
  border: 1px solid #d0d7de;
  background: #fff;
  border-radius: 6px;
  font-size: 14px;
  cursor: pointer;
  color: #5b6472;
}
.tab.on {
  background: #2f7d4f;
  border-color: #2f7d4f;
  color: #fff;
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
.no {
  font-size: 12px;
  color: #8a94a6;
}
.sum {
  color: #c0392b;
  font-weight: 600;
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
