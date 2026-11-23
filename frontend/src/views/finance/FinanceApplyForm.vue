<template>
  <div class="page">
    <button class="back" @click="goBack">← 返回融资申请</button>

    <div class="widget form">
      <div class="form-title">申请融资</div>

      <label class="field">
        <span class="k">申请金额（元）<i>*</i></span>
        <input
          v-model="form.amount"
          class="input-item"
          type="number"
          min="0.01"
          step="0.01"
          placeholder="如 80000"
        />
      </label>

      <label class="field">
        <span class="k">融资期限<i>*</i></span>
        <select v-model="form.termMonths" class="input-item select">
          <option value="" disabled>请选择期限</option>
          <option :value="6">6 个月</option>
          <option :value="12">12 个月</option>
          <option :value="24">24 个月</option>
          <option :value="36">36 个月</option>
        </select>
      </label>

      <label class="field">
        <span class="k">还款方式<i>*</i></span>
        <div class="opts">
          <span
            v-for="t in repayTypes"
            :key="t"
            class="opt"
            :class="{ active: form.repayType === t }"
            @click="form.repayType = t"
          >{{ t }}</span>
        </div>
      </label>

      <label class="field">
        <span class="k">意向银行<i>*</i></span>
        <select v-model="form.bankId" class="input-item select">
          <option value="" disabled>请选择放款银行</option>
          <option v-for="b in banks" :key="b.id" :value="b.id">{{ b.bankName }}</option>
        </select>
      </label>

      <label class="field">
        <span class="k">申请用途<i>*</i></span>
        <textarea
          v-model="form.purpose"
          class="textarea"
          maxlength="200"
          placeholder="说明资金用途，如扩建大棚、购置设备等"
        ></textarea>
        <span class="count">{{ form.purpose.length }}/200</span>
      </label>

      <div class="tip">提交后需资金方审核，审核通过并放款后资金到账</div>

      <button class="btn btn-primary submit" :disabled="submitting" @click="submit">
        {{ submitting ? '提交中…' : '提交申请' }}
      </button>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { toast } from '../../utils/toast'
import { applyFinance, listBanks } from '../../api/finance'

const router = useRouter()
const repayTypes = ['等额本息', '到期还本', '按季付息']
const submitting = ref(false)
const banks = ref([])

const form = reactive({
  amount: '',
  termMonths: '',
  repayType: '',
  bankId: '',
  purpose: ''
})

onMounted(async () => {
  try {
    banks.value = (await listBanks()) || []
  } catch (e) {
    toast(e.message || '加载银行失败', 'error')
  }
})

function goBack() {
  router.push('/finance/apply')
}

async function submit() {
  if (!form.amount) return toast('请填写申请金额', 'warn')
  if (!form.termMonths) return toast('请选择融资期限', 'warn')
  if (!form.repayType) return toast('请选择还款方式', 'warn')
  if (!form.bankId) return toast('请选择意向银行', 'warn')
  if (!form.purpose.trim()) return toast('请填写申请用途', 'warn')

  submitting.value = true
  try {
    await applyFinance({
      amount: Number(form.amount),
      termMonths: Number(form.termMonths),
      repayType: form.repayType,
      bankId: form.bankId,
      purpose: form.purpose.trim()
    })
    toast('申请已提交，等待资金方审核', 'success')
    router.push('/finance/apply')
  } catch (e) {
    toast(e.message || '提交失败', 'error')
  } finally {
    submitting.value = false
  }
}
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

.select {
  cursor: pointer;
}

.opts {
  display: flex;
  gap: 8px;
}

.opt {
  flex: 1;
  text-align: center;
  padding: 11px 0;
  font-size: 13px;
  color: var(--ink2);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: all 0.16s;
}

.opt.active {
  color: var(--accent);
  background: #fff4ef;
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

.tip {
  padding: 9px 12px;
  margin-bottom: 18px;
  font-size: 12px;
  color: #c76b00;
  background: #fff3e0;
  border-radius: var(--radius-sm);
}

.submit {
  width: 100%;
}
</style>
