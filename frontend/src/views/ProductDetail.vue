<template>
  <div class="page">
    <p class="back"><router-link to="/products">← 返回货源大厅</router-link></p>

    <div class="card" v-if="product">
      <div class="top">
        <div class="cover">
          <img v-if="product.imageUrl" :src="firstImage(product.imageUrl)" alt="" />
          <span v-else>暂无图片</span>
        </div>
        <div class="detail">
          <h2>{{ product.productName }}</h2>
          <div class="price">¥{{ Number(product.price).toFixed(2) }} <span>/斤</span></div>
          <div class="line"><span>品类</span>{{ product.category }}</div>
          <div class="line"><span>产地</span>{{ product.origin || '-' }}</div>
          <div class="line"><span>库存</span>{{ product.stock }} 斤</div>
          <div class="line"><span>上架时间</span>{{ fmt(product.listedAt) }}</div>
          <div class="line"><span>商品描述</span>{{ product.productDetail || '-' }}</div>

          <div class="buy" v-if="canBuy">
            <label>购买数量</label>
            <input v-model.number="count" type="number" min="1" :max="product.stock" />
            <button class="btn ghost" @click="addCart">加入购物车</button>
            <button class="btn" @click="showBuy = !showBuy">立即购买</button>
          </div>

          <div class="buy-form" v-if="showBuy">
            <input v-model="address" placeholder="请输入收货地址" />
            <input v-model="remark" placeholder="订单备注（选填）" />
            <button class="btn" :disabled="submitting" @click="buy">提交订单</button>
          </div>

          <p class="err" v-if="err">{{ err }}</p>
        </div>
      </div>
    </div>

    <div class="card">
      <h3>商品评价</h3>
      <div class="comment" v-for="c in comments" :key="c.id">
        <div class="c-head">
          <b>{{ c.userName || '用户' }}</b>
          <span class="stars">{{ '★'.repeat(Number(c.score) || 0) }}</span>
          <span class="time">{{ fmt(c.createdAt) }}</span>
        </div>
        <p class="c-body">{{ c.content }}</p>
      </div>
      <div class="empty" v-if="!comments.length">暂无评价</div>

      <div class="write" v-if="loggedIn">
        <textarea v-model="content" rows="3" placeholder="说说这批货怎么样..."></textarea>
        <div class="write-bottom">
          <select v-model.number="score">
            <option :value="5">5 分</option>
            <option :value="4">4 分</option>
            <option :value="3">3 分</option>
            <option :value="2">2 分</option>
            <option :value="1">1 分</option>
          </select>
          <button class="btn" @click="postComment">发表评价</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const id = route.params.id

const product = ref(null)
const comments = ref([])
const count = ref(1)
const address = ref('')
const remark = ref('')
const content = ref('')
const score = ref(5)
const err = ref('')
const showBuy = ref(false)
const submitting = ref(false)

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
const firstImage = (url) => String(url).split(',')[0]

const loggedIn = computed(() => !!currentUser())
const canBuy = computed(() => {
  const u = currentUser()
  return u && ['FARMER', 'INVESTOR', 'PARTNER'].includes(u.role) && product.value && product.value.stock > 0
})

async function load() {
  try {
    product.value = await api('/product/' + id)
  } catch (e) {
    err.value = e.message
  }
  try {
    comments.value = await api(`/comment/list?targetType=PRODUCT&targetId=${id}`)
  } catch {
    comments.value = []
  }
}

async function addCart() {
  err.value = ''
  try {
    await api('/cart', { method: 'POST', body: { productId: id, count: count.value } })
    alert('已加入购物车')
  } catch (e) {
    err.value = e.message
  }
}

async function buy() {
  err.value = ''
  if (!address.value) {
    err.value = '请填写收货地址'
    return
  }
  submitting.value = true
  try {
    await api('/order', {
      method: 'POST',
      body: { productId: id, count: count.value, address: address.value, remark: remark.value }
    })
    alert('下单成功')
    router.push('/orders')
  } catch (e) {
    err.value = e.message
  } finally {
    submitting.value = false
  }
}

async function postComment() {
  err.value = ''
  if (!content.value.trim()) {
    err.value = '评价内容不能为空'
    return
  }
  try {
    await api('/comment', {
      method: 'POST',
      body: { targetType: 'PRODUCT', targetId: id, content: content.value, score: score.value }
    })
    content.value = ''
    await load()
  } catch (e) {
    err.value = e.message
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
.back {
  font-size: 13px;
  margin: 0 0 12px;
}
.back a {
  color: #2f7d4f;
  text-decoration: none;
}
.card {
  background: #fff;
  border-radius: 8px;
  padding: 18px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.08);
  margin-bottom: 16px;
}
.top {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
}
.cover {
  width: 280px;
  height: 220px;
  background: #f2f4f7;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #b0b8c4;
  font-size: 13px;
  overflow: hidden;
}
.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.detail {
  flex: 1;
  min-width: 280px;
}
.detail h2 {
  margin: 0 0 10px;
  font-size: 20px;
}
.price {
  color: #c0392b;
  font-size: 22px;
  font-weight: 700;
  margin-bottom: 12px;
}
.price span {
  font-size: 13px;
  font-weight: 400;
  color: #8a94a6;
}
.line {
  display: flex;
  font-size: 14px;
  padding: 6px 0;
  color: #22303f;
}
.line span {
  width: 80px;
  color: #8a94a6;
  flex-shrink: 0;
}
.buy {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-top: 16px;
  flex-wrap: wrap;
}
.buy label {
  font-size: 13px;
  color: #5b6472;
}
.buy input {
  width: 90px;
  padding: 8px 10px;
  border: 1px solid #d0d7de;
  border-radius: 6px;
  outline: none;
}
.buy-form {
  display: flex;
  gap: 10px;
  margin-top: 12px;
  flex-wrap: wrap;
}
.buy-form input {
  flex: 1;
  min-width: 180px;
  padding: 8px 10px;
  border: 1px solid #d0d7de;
  border-radius: 6px;
  outline: none;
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
.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
h3 {
  margin: 0 0 12px;
  font-size: 15px;
}
.comment {
  padding: 10px 0;
  border-bottom: 1px dashed #eef1f4;
}
.c-head {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #22303f;
}
.stars {
  color: #f0a020;
  font-size: 12px;
}
.time {
  margin-left: auto;
  color: #b0b8c4;
  font-size: 12px;
}
.c-body {
  margin: 6px 0 0;
  font-size: 14px;
  color: #5b6472;
  line-height: 1.6;
}
.write {
  margin-top: 14px;
}
.write textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 10px;
  border: 1px solid #d0d7de;
  border-radius: 6px;
  outline: none;
  font-size: 14px;
  font-family: inherit;
}
.write-bottom {
  display: flex;
  justify-content: space-between;
  margin-top: 8px;
}
.write-bottom select {
  padding: 8px 10px;
  border: 1px solid #d0d7de;
  border-radius: 6px;
  outline: none;
}
.empty {
  padding: 20px;
  text-align: center;
  color: #8a94a6;
  font-size: 13px;
}
.err {
  color: #c0392b;
  font-size: 13px;
}
</style>
