<template>
  <div class="page">
    <h2>购物车</h2>

    <div class="card">
      <div class="addr">
        <label>收货地址</label>
        <input v-model="address" placeholder="结算前请填写收货地址" />
      </div>

      <table>
        <thead>
          <tr>
            <th>商品</th>
            <th>单价</th>
            <th>数量</th>
            <th>小计</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="c in list" :key="c.id">
            <td>
              <router-link :to="'/products/' + c.productId">{{ c.productName }}</router-link>
            </td>
            <td>¥{{ Number(c.price).toFixed(2) }}</td>
            <td>
              <input
                class="num"
                type="number"
                min="1"
                :max="c.stock"
                :value="c.count"
                @change="changeCount(c, $event)"
              />
              <span class="stock">库存 {{ c.stock }}</span>
            </td>
            <td class="sum">¥{{ (Number(c.price) * c.count).toFixed(2) }}</td>
            <td class="ops">
              <a href="javascript:;" @click="checkout(c)">结算</a>
              <a href="javascript:;" class="danger" @click="remove(c)">删除</a>
            </td>
          </tr>
        </tbody>
      </table>

      <div class="empty" v-if="!list.length">购物车是空的，去<a href="javascript:;" @click="goShop">货源大厅</a>看看吧</div>

      <p class="err" v-if="err">{{ err }}</p>
      <div class="total" v-if="list.length">合计：<b>¥{{ total }}</b></div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const list = ref([])
const address = ref('')
const err = ref('')

const total = computed(() => list.value.reduce((s, c) => s + Number(c.price) * c.count, 0).toFixed(2))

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

async function load() {
  err.value = ''
  try {
    list.value = await api('/cart/list')
  } catch (e) {
    err.value = e.message
  }
}

async function changeCount(c, ev) {
  const v = Number(ev.target.value)
  if (!v || v < 1) {
    ev.target.value = c.count
    return
  }
  if (v > c.stock) {
    alert('不能超过库存')
    ev.target.value = c.count
    return
  }
  try {
    await api('/cart/' + c.id, { method: 'PUT', body: { count: v } })
    c.count = v
  } catch (e) {
    alert(e.message)
  }
}

async function remove(c) {
  try {
    await api('/cart/' + c.id, { method: 'DELETE' })
    await load()
  } catch (e) {
    alert(e.message)
  }
}

async function checkout(c) {
  err.value = ''
  if (!address.value) {
    err.value = '请先填写收货地址'
    return
  }
  try {
    await api('/order', {
      method: 'POST',
      body: { productId: c.productId, count: c.count, address: address.value, remark: '' }
    })
    await api('/cart/' + c.id, { method: 'DELETE' })
    alert('下单成功')
    router.push('/orders')
  } catch (e) {
    err.value = e.message
  }
}

function goShop() {
  router.push('/products')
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
.card {
  background: #fff;
  border-radius: 8px;
  padding: 8px 16px 16px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.08);
}
.addr {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 0;
  border-bottom: 1px solid #eef1f4;
}
.addr label {
  font-size: 13px;
  color: #5b6472;
  flex-shrink: 0;
}
.addr input {
  flex: 1;
  padding: 8px 10px;
  border: 1px solid #d0d7de;
  border-radius: 6px;
  outline: none;
  font-size: 14px;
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
.num {
  width: 70px;
  padding: 6px 8px;
  border: 1px solid #d0d7de;
  border-radius: 6px;
  outline: none;
}
.stock {
  font-size: 12px;
  color: #b0b8c4;
  margin-left: 8px;
}
.sum {
  color: #c0392b;
  font-weight: 600;
}
.ops a {
  margin-right: 10px;
}
.ops .danger {
  color: #c0392b;
}
.total {
  text-align: right;
  padding-top: 12px;
  font-size: 14px;
  color: #5b6472;
}
.total b {
  color: #c0392b;
  font-size: 18px;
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
