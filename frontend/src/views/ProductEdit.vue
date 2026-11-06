<template>
  <div class="page">
    <p class="back"><router-link to="/my-products">← 我的货源</router-link></p>
    <h2>{{ isEdit ? '编辑货源' : '发布货源' }}</h2>

    <div class="card">
      <label>商品名称</label>
      <input v-model="form.productName" placeholder="如：砂糖橘" />

      <label>商品品类</label>
      <select v-model="form.category">
        <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
      </select>

      <div class="two">
        <div>
          <label>销售单价（元/斤）</label>
          <input v-model.number="form.price" type="number" min="0.01" step="0.01" />
        </div>
        <div>
          <label>库存数量（斤）</label>
          <input v-model.number="form.stock" type="number" min="0" />
        </div>
      </div>

      <label>产地</label>
      <input v-model="form.origin" placeholder="如：广西桂林" />

      <label>商品图片地址（多张用英文逗号分隔）</label>
      <input v-model="form.imageUrl" placeholder="/upload/xxx.jpg" />

      <label>商品描述</label>
      <textarea v-model="form.productDetail" rows="4" placeholder="规格、保质期、种植方式等"></textarea>

      <p class="hint">提交后进入待审核状态，管理员审核通过后才会在货源大厅展示。</p>
      <p class="err" v-if="err">{{ err }}</p>

      <button class="btn" :disabled="loading" @click="submit">{{ isEdit ? '保存修改' : '提交发布' }}</button>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const id = route.params.id
const isEdit = !!id

const categories = ['粮食', '蔬菜', '水果', '禽畜', '水产', '其他']
const err = ref('')
const loading = ref(false)
const form = reactive({
  productName: '',
  category: '水果',
  price: '',
  stock: '',
  origin: '',
  imageUrl: '',
  productDetail: ''
})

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
  try {
    const p = await api('/product/' + id)
    Object.assign(form, {
      productName: p.productName,
      category: p.category,
      price: p.price,
      stock: p.stock,
      origin: p.origin,
      imageUrl: p.imageUrl,
      productDetail: p.productDetail
    })
  } catch (e) {
    err.value = e.message
  }
}

async function submit() {
  err.value = ''
  if (!form.productName || !form.category) {
    err.value = '请填写商品名称和品类'
    return
  }
  if (!form.price || form.price <= 0) {
    err.value = '单价必须大于 0'
    return
  }
  if (form.stock === '' || form.stock < 0) {
    err.value = '请填写库存'
    return
  }
  loading.value = true
  try {
    if (isEdit) {
      await api('/product/' + id, { method: 'PUT', body: form })
    } else {
      await api('/product', { method: 'POST', body: form })
    }
    alert('提交成功')
    router.push('/my-products')
  } catch (e) {
    err.value = e.message
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  if (isEdit) load()
})
</script>

<style scoped>
.page {
  max-width: 640px;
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
h2 {
  font-size: 20px;
  margin: 0 0 16px;
}
.card {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.08);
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
  margin-bottom: 14px;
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
  width: 100%;
  padding: 10px;
  background: #2f7d4f;
  color: #fff;
  border: none;
  border-radius: 6px;
  font-size: 15px;
  cursor: pointer;
}
.btn:hover {
  background: #256b42;
}
.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.hint {
  font-size: 13px;
  color: #8a94a6;
  margin: 0 0 8px;
}
.err {
  color: #c0392b;
  font-size: 13px;
}
</style>
