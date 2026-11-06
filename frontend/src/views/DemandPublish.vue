<template>
  <div class="page">
    <p class="back"><router-link to="/demands">← 采购需求</router-link></p>
    <h2>发布采购需求</h2>

    <div class="card">
      <label>需求标题</label>
      <input v-model="form.title" placeholder="如：长期采购砂糖橘 5000 斤" />

      <div class="two">
        <div>
          <label>品类</label>
          <select v-model="form.category">
            <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
          </select>
        </div>
        <div>
          <label>需求数量（斤）</label>
          <input v-model.number="form.quantity" type="number" min="1" />
        </div>
      </div>

      <div class="two">
        <div>
          <label>期望单价（元/斤）</label>
          <input v-model.number="form.expectPrice" type="number" min="0" step="0.01" />
        </div>
        <div>
          <label>期望交付日期</label>
          <input v-model="form.deadline" type="date" />
        </div>
      </div>

      <label>需求说明</label>
      <textarea v-model="form.content" rows="4" placeholder="规格、品质要求、交货地点等"></textarea>

      <p class="err" v-if="err">{{ err }}</p>
      <button class="btn" :disabled="loading" @click="submit">提交需求</button>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const categories = ['粮食', '蔬菜', '水果', '禽畜', '水产', '其他']
const err = ref('')
const loading = ref(false)
const form = reactive({
  title: '',
  category: '水果',
  quantity: '',
  expectPrice: '',
  deadline: '',
  content: ''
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

async function submit() {
  err.value = ''
  if (!form.title || !form.content) {
    err.value = '标题和需求说明不能为空'
    return
  }
  if (!form.quantity || form.quantity < 1) {
    err.value = '请填写需求数量'
    return
  }
  loading.value = true
  try {
    await api('/demand', { method: 'POST', body: form })
    alert('需求已发布')
    router.push('/demands')
  } catch (e) {
    err.value = e.message
  } finally {
    loading.value = false
  }
}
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
.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.err {
  color: #c0392b;
  font-size: 13px;
}
</style>
