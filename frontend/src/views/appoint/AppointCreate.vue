<template>
  <div class="page">
    <header class="page-hd">
      <button class="back-btn" @click="goBack">← 返回</button>
      <h1 class="page-title">预约专家</h1>
    </header>

    <div class="form-card">
      <!-- 专家摘要 -->
      <div class="expert-summary">
        <span class="expert-avatar">{{ initial(expert.name) }}</span>
        <div class="summary-main">
          <div class="summary-name">{{ expert.name }}</div>
          <div class="summary-sub">
            <span class="meta-tag">{{ expert.specialty }}</span>
            <span v-if="expert.location">{{ expert.location }}</span>
            <span v-if="expert.appointCount">· 已接 {{ expert.appointCount }} 单</span>
          </div>
        </div>
      </div>

      <!-- 表单 -->
      <div class="form-body">
        <div class="field">
          <label class="field-label">预约时间</label>
          <input v-model="form.appointTime" type="datetime-local" class="field-input" />
        </div>

        <div class="field">
          <label class="field-label">时长</label>
          <div class="duration-row">
            <span
              v-for="d in DURATIONS"
              :key="d"
              class="duration-chip"
              :class="{ active: form.duration === d }"
              @click="form.duration = d"
            >
              {{ d }} 分钟
            </span>
          </div>
        </div>

        <div class="field">
          <label class="field-label">咨询主题</label>
          <input
            v-model="form.topic"
            class="field-input"
            maxlength="100"
            placeholder="例如：小麦种植的病虫害防治"
          />
        </div>

        <div class="field">
          <label class="field-label">备注</label>
          <textarea
            v-model="form.remark"
            class="field-textarea"
            rows="3"
            maxlength="200"
            placeholder="补充说明你的具体情况（选填）"
          ></textarea>
        </div>

        <button class="submit-btn" :disabled="submitting" @click="submit">
          {{ submitting ? '提交中…' : '提交预约' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listExperts, createAppoint } from '../../api/appoint'
import { toast } from '../../utils/toast'

const route = useRoute()
const router = useRouter()

const DURATIONS = [30, 60]

const expert = ref({})
const submitting = ref(false)
const form = reactive({
  expertId: '',
  appointTime: '',
  duration: 30,
  topic: '',
  remark: ''
})

function initial(name) {
  return (name || '专').slice(0, 1)
}

function goBack() {
  router.push('/appoints')
}

async function loadExpert() {
  const id = route.query.expertId
  if (!id) {
    toast('缺少专家信息', 'error')
    router.replace('/appoints')
    return
  }
  form.expertId = id
  try {
    const data = await listExperts({ page: 1, size: 50 })
    const items = Array.isArray(data.items) ? data.items : []
    const hit = items.find((e) => e.id === id)
    if (!hit) {
      toast('专家不存在', 'error')
      router.replace('/appoints')
      return
    }
    expert.value = hit
  } catch (e) {
    toast(e.message, 'error')
    router.replace('/appoints')
  }
}

async function submit() {
  if (!form.appointTime) {
    toast('请选择预约时间', 'warn')
    return
  }
  if (submitting.value) return
  submitting.value = true
  try {
    await createAppoint({
      expertId: form.expertId,
      appointTime: form.appointTime,
      duration: form.duration,
      topic: form.topic.trim(),
      remark: form.remark.trim()
    })
    toast('预约已提交，等待专家确认', 'success')
    router.push('/appoints/my')
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    submitting.value = false
  }
}

onMounted(loadExpert)
</script>

<style scoped>
.page {
  padding-top: 22px;
}

.page-hd {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
}

.back-btn {
  flex: none;
  height: 32px;
  padding: 0 14px;
  font-size: 13px;
  color: var(--ink2);
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: all 0.16s;
}

.back-btn:hover {
  color: var(--accent);
  border-color: var(--accent);
}

.page-title {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.form-card {
  max-width: 560px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  padding: 20px 22px;
}

.expert-summary {
  display: flex;
  align-items: center;
  gap: 13px;
  padding-bottom: 16px;
  margin-bottom: 16px;
  border-bottom: 1px solid var(--border);
}

.expert-avatar {
  flex: none;
  width: 48px;
  height: 48px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: 700;
  color: #fff;
  background: var(--accent2);
  border-radius: 50%;
}

.summary-main {
  min-width: 0;
}

.summary-name {
  font-size: 16px;
  font-weight: 700;
}

.summary-sub {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 4px;
  font-size: 12px;
  color: var(--ink3);
}

.meta-tag {
  flex: none;
  padding: 1px 6px;
  font-size: 10px;
  color: var(--accent3);
  background: #EAF3EC;
  border-radius: 3px;
}

.form-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.field {
  display: flex;
  flex-direction: column;
}

.field-label {
  margin-bottom: 7px;
  font-size: 13px;
  font-weight: 700;
  color: var(--ink2);
}

.field-input {
  height: 38px;
  padding: 0 12px;
  font-size: 13px;
  color: var(--ink);
  background: #F7F4EC;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  outline: none;
}

.field-input:focus {
  background: #fff;
  border-color: var(--accent);
}

.field-textarea {
  padding: 10px 12px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--ink);
  background: #F7F4EC;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  outline: none;
  resize: none;
}

.field-textarea:focus {
  background: #fff;
  border-color: var(--accent);
}

.duration-row {
  display: flex;
  gap: 10px;
}

.duration-chip {
  padding: 7px 18px;
  font-size: 13px;
  color: var(--ink2);
  background: #F7F4EC;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: all 0.16s;
}

.duration-chip.active {
  color: var(--accent);
  background: #FFF4EF;
  border-color: var(--accent);
  font-weight: 700;
}

.submit-btn {
  height: 40px;
  margin-top: 4px;
  font-size: 14px;
  font-weight: 700;
  color: #fff;
  background: var(--accent);
  border: none;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: opacity 0.18s;
}

.submit-btn:hover {
  opacity: 0.88;
}

.submit-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
