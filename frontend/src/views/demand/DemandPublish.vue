<template>
  <div class="page">
    <button class="back" @click="goBack">← 返回需求大厅</button>

    <div class="widget form">
      <div class="form-title">{{ editId ? '修改需求' : '发布需求' }}</div>
      <p v-if="editId" class="edit-tip">修改后会重新提交平台审核，审核期间不在需求大厅展示</p>

      <label class="field">
        <span class="k">需求标题 <i>*</i></span>
        <input v-model="form.title" class="input-item" maxlength="100" placeholder="如：求购砂糖橘 5000 斤" />
      </label>

      <label class="field">
        <span class="k">品类 <i>*</i></span>
        <div class="cats">
          <span
            v-for="cat in cats"
            :key="cat"
            class="cat"
            :class="{ active: form.category === cat }"
            @click="form.category = cat"
          >{{ cat }}</span>
        </div>
      </label>

      <div class="row">
        <label class="field">
          <span class="k">需求数量 <i>*</i></span>
          <div class="qty-wrap">
            <input v-model="form.quantity" class="input-item" type="number" min="0.01" step="0.01" placeholder="如 5000" />
            <select v-model="form.unit" class="unit-select">
              <option value="" disabled>单位</option>
              <option v-for="u in units" :key="u" :value="u">{{ u }}</option>
            </select>
          </div>
        </label>
        <label class="field">
          <span class="k">期望单价（元）</span>
          <input v-model="form.expectPrice" class="input-item" type="number" min="0.01" step="0.01" placeholder="可接受最高价，选填" />
        </label>
      </div>

      <label class="field">
        <span class="k">交付日期</span>
        <input v-model="form.deadline" class="input-item" type="date" />
      </label>

      <label class="field">
        <span class="k">需求说明 <i>*</i></span>
        <textarea v-model="form.content" class="textarea" maxlength="500" placeholder="品质、规格、交付方式等详细要求"></textarea>
        <span class="count">{{ form.content.length }}/500</span>
      </label>

      <button class="btn btn-primary submit" :disabled="submitting" @click="submit">
        {{ submitting ? (editId ? '提交中…' : '发布中…') : (editId ? '重新提交审核' : '发布需求') }}
      </button>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { toast } from '../../utils/toast'
import { publishDemand, updateDemand, getDemand } from '../../api/demand'
import { unitsFor } from '../../config/unit'

const router = useRouter()
const route = useRoute()
const cats = ['粮食', '蔬菜', '水果', '禽畜', '水产']
const submitting = ref(false)

const editId = ref(route.params.id || '')

const form = reactive({
  title: '',
  category: '',
  quantity: '',
  unit: '',
  expectPrice: '',
  deadline: '',
  content: ''
})

const units = computed(() => unitsFor(form.category))

function goBack() {
  router.push('/demands')
}

async function loadForEdit() {
  if (!editId.value) return
  try {
    const d = await getDemand(editId.value)
    form.title = d.title || ''
    form.category = d.category || ''
    form.quantity = d.quantity != null ? String(d.quantity) : ''
    form.unit = d.unit || ''
    form.expectPrice = d.expectPrice != null ? String(d.expectPrice) : ''
    form.deadline = d.deadline || ''
    form.content = d.content || ''
  } catch (e) {
    toast(e.message || '加载失败', 'error')
    router.replace('/demands')
  }
}

async function submit() {
  if (!form.title.trim()) return toast('请填写需求标题', 'warn')
  if (!form.category) return toast('请选择品类', 'warn')
  if (!form.quantity) return toast('请填写需求数量', 'warn')
  if (!form.unit) return toast('请选择数量单位', 'warn')
  if (!form.content.trim()) return toast('请填写需求说明', 'warn')

  const payload = {
    title: form.title.trim(),
    category: form.category,
    quantity: Number(form.quantity),
    unit: form.unit,
    expectPrice: form.expectPrice ? Number(form.expectPrice) : undefined,
    deadline: form.deadline || undefined,
    content: form.content.trim()
  }

  submitting.value = true
  try {
    if (editId.value) {
      await updateDemand(editId.value, payload)
      toast('需求已重新提交审核', 'success')
    } else {
      await publishDemand(payload)
      toast('需求已提交，等待平台审核', 'success')
    }
    router.push('/demands')
  } catch (e) {
    toast(e.message || (editId.value ? '提交失败' : '发布失败'), 'error')
  } finally {
    submitting.value = false
  }
}

onMounted(loadForEdit)
</script>

<style scoped>
.page {
  padding-top: 22px;
}

.back {
  margin-bottom: 14px;
  font-size: 13px;
  color: var(--ink2);
  background: transparent;
  border: none;
  cursor: pointer;
}

.back:hover {
  color: var(--accent);
}

.form {
  max-width: 560px;
  margin: 0 auto;
  padding: 24px 28px;
}

.form-title {
  margin-bottom: 20px;
  font-size: 16px;
  font-weight: 700;
}

.edit-tip {
  margin: -12px 0 18px;
  padding: 8px 12px;
  font-size: 12px;
  color: #c76b00;
  background: #fff3e0;
  border-radius: var(--radius-sm);
}

.field {
  display: block;
  margin-bottom: 18px;
}

.k {
  display: block;
  margin-bottom: 7px;
  font-size: 13px;
  color: var(--ink2);
}

.k i {
  color: var(--accent);
  font-style: normal;
}

.row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.qty-wrap {
  display: flex;
  gap: 8px;
}

.qty-wrap .input-item {
  flex: 1;
}

.unit-select {
  width: 76px;
  height: 46px;
  padding: 0 8px;
  font-size: 14px;
  color: var(--ink);
  background: #f3f0e9;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  outline: none;
  cursor: pointer;
}

.unit-select:focus {
  background: var(--surface);
  border-color: var(--accent);
}

.cats {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.cat {
  padding: 6px 16px;
  font-size: 13px;
  color: var(--ink2);
  border-radius: 16px;
  cursor: pointer;
  border: 1.5px solid var(--border);
}

.cat.active {
  color: #fff;
  background: var(--accent);
  border-color: var(--accent);
  font-weight: 700;
}

.textarea {
  width: 100%;
  min-height: 120px;
  padding: 12px 15px;
  font-size: 14px;
  line-height: 1.7;
  color: var(--ink);
  background: #f3f0e9;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  outline: none;
  resize: vertical;
  transition: border-color 0.18s, background 0.18s;
}

.textarea:focus {
  background: var(--surface);
  border-color: var(--accent);
}

.count {
  display: block;
  margin-top: 4px;
  text-align: right;
  font-size: 11px;
  color: var(--ink3);
}

.submit {
  width: 100%;
  margin-top: 6px;
}
</style>
