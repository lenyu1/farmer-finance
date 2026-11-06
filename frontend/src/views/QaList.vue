<template>
  <div class="page">
    <h2>在线问答</h2>

    <div class="card" v-if="isFarmer">
      <h3>我要提问</h3>
      <textarea v-model="question" rows="3" placeholder="把遇到的问题写清楚，例如：柑橘叶片发黄是什么原因？"></textarea>
      <button class="btn" @click="ask">提交提问</button>
    </div>

    <div class="tabs">
      <button :class="['tab', tab === 'all' ? 'on' : '']" @click="switchTab('all')">全部问答</button>
      <button :class="['tab', tab === 'pending' ? 'on' : '']" @click="switchTab('pending')">待答复</button>
      <button :class="['tab', tab === 'mine' ? 'on' : '']" @click="switchTab('mine')">我的提问</button>
    </div>

    <p class="err" v-if="err">{{ err }}</p>

    <div class="card">
      <div class="qa" v-for="q in list" :key="q.id">
        <div class="q-head">
          <span class="tag" :class="q.status === 1 ? '' : 'gray'">{{ statusMap[q.status] }}</span>
          <span class="who">{{ q.userName || '农户' }}</span>
          <span class="time">{{ fmt(q.createdAt) }}</span>
        </div>
        <p class="q-body">{{ q.question }}</p>

        <div class="answer" v-if="q.answer">
          <b>专家答复</b>
          <p>{{ q.answer }}</p>
          <span class="time">{{ q.expertName || '专家' }} · {{ fmt(q.answeredAt) }}</span>
        </div>

        <div class="reply" v-if="canAnswer && q.status === 0">
          <textarea v-model="q._answer" rows="2" placeholder="写下答复内容"></textarea>
          <button class="btn small" @click="answer(q)">提交答复</button>
        </div>
      </div>
      <div class="empty" v-if="!list.length">暂无问答记录</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'

const statusMap = { 0: '待答复', 1: '已答复', 2: '已关闭' }

const question = ref('')
const list = ref([])
const tab = ref('all')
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
const role = computed(() => {
  const u = currentUser()
  return u ? u.role : ''
})
const isFarmer = computed(() => role.value === 'FARMER')
const canAnswer = computed(() => ['PARTNER', 'ADMIN'].includes(role.value))

async function load() {
  err.value = ''
  try {
    const data = await api('/qa/list?tab=' + tab.value)
    list.value = data.map((q) => ({ ...q, _answer: '' }))
  } catch (e) {
    err.value = e.message
    list.value = []
  }
}

function switchTab(t) {
  tab.value = t
  load()
}

async function ask() {
  err.value = ''
  if (!question.value.trim()) {
    err.value = '提问内容不能为空'
    return
  }
  try {
    await api('/qa', { method: 'POST', body: { question: question.value } })
    question.value = ''
    alert('提问已提交，等待专家答复')
    await load()
  } catch (e) {
    err.value = e.message
  }
}

async function answer(q) {
  if (!q._answer || !q._answer.trim()) {
    alert('请填写答复内容')
    return
  }
  try {
    await api('/qa/' + q.id + '/answer', { method: 'PUT', body: { answer: q._answer } })
    await load()
  } catch (e) {
    alert(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.page {
  max-width: 820px;
  margin: 0 auto;
  padding: 24px 16px 40px;
}
h2 {
  font-size: 20px;
  margin: 0 0 16px;
}
h3 {
  font-size: 15px;
  margin: 0 0 10px;
}
.card {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.08);
  margin-bottom: 16px;
}
textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 10px;
  border: 1px solid #d0d7de;
  border-radius: 6px;
  outline: none;
  font-size: 14px;
  font-family: inherit;
  margin-bottom: 8px;
  resize: vertical;
}
textarea:focus {
  border-color: #2f7d4f;
}
.tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 14px;
}
.tab {
  padding: 8px 16px;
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
.btn {
  background: #2f7d4f;
  color: #fff;
  border: none;
  padding: 8px 18px;
  border-radius: 6px;
  font-size: 14px;
  cursor: pointer;
}
.btn.small {
  padding: 6px 14px;
  font-size: 13px;
}
.qa {
  padding: 14px 0;
  border-bottom: 1px solid #f2f4f7;
}
.qa:last-child {
  border-bottom: none;
}
.q-head {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: #8a94a6;
}
.who {
  color: #22303f;
}
.time {
  margin-left: auto;
  color: #b0b8c4;
}
.q-body {
  margin: 8px 0 0;
  font-size: 15px;
  color: #22303f;
  line-height: 1.7;
}
.answer {
  margin-top: 10px;
  padding: 12px;
  background: #f6faf7;
  border-left: 3px solid #2f7d4f;
  border-radius: 4px;
}
.answer b {
  font-size: 13px;
  color: #2f7d4f;
}
.answer p {
  margin: 6px 0;
  font-size: 14px;
  color: #5b6472;
  line-height: 1.7;
}
.answer .time {
  font-size: 12px;
}
.reply {
  margin-top: 10px;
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
