<template>
  <div class="page">
    <p class="back"><router-link to="/knowledge">← 知识列表</router-link></p>
    <h2>{{ isEdit ? '编辑文章' : '发布知识' }}</h2>

    <div class="card">
      <label>标题</label>
      <input v-model="form.title" placeholder="如：砂糖橘冬季防冻要点" />

      <label>分类</label>
      <select v-model="form.category">
        <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
      </select>

      <label>封面图片地址（选填）</label>
      <input v-model="form.coverUrl" placeholder="/upload/xxx.jpg" />

      <label>正文</label>
      <textarea v-model="form.content" rows="14" placeholder="正文内容，支持换行"></textarea>

      <label>发布状态</label>
      <select v-model.number="form.status">
        <option :value="0">草稿</option>
        <option :value="1">已发布</option>
      </select>

      <p class="err" v-if="err">{{ err }}</p>
      <button class="btn" :disabled="loading" @click="submit">保存</button>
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

const categories = ['种植技术', '养殖技术', '政策解读', '市场行情', '其他']
const err = ref('')
const loading = ref(false)
const form = reactive({ title: '', category: '种植技术', coverUrl: '', content: '', status: 1 })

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
    const k = await api('/knowledge/' + id)
    Object.assign(form, {
      title: k.title,
      category: k.category,
      coverUrl: k.coverUrl,
      content: k.content,
      status: k.status
    })
  } catch (e) {
    err.value = e.message
  }
}

async function submit() {
  err.value = ''
  if (!form.title || !form.content) {
    err.value = '标题和正文不能为空'
    return
  }
  loading.value = true
  try {
    if (isEdit) {
      await api('/knowledge/' + id, { method: 'PUT', body: form })
    } else {
      await api('/knowledge', { method: 'POST', body: form })
    }
    alert('保存成功')
    router.push('/knowledge')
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
  max-width: 760px;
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
