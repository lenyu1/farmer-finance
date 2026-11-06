<template>
  <div class="page">
    <h2>融资服务</h2>

    <div class="card">
      <h3>提交融资申请</h3>
      <p class="hint">需先完成实名认证（个人中心 → 实名认证），否则申请会被驳回。</p>

      <label>申请原因</label>
      <textarea v-model="form.purpose" rows="3" placeholder="如：扩大柑橘种植面积，购买苗木与肥料"></textarea>

      <div class="two">
        <div>
          <label>申请金额（元）</label>
          <input v-model.number="form.amount" type="number" min="1000" step="100" />
        </div>
        <div>
          <label>融资期限（月）</label>
          <select v-model.number="form.termMonths">
            <option :value="3">3 个月</option>
            <option :value="6">6 个月</option>
            <option :value="12">12 个月</option>
            <option :value="24">24 个月</option>
          </select>
        </div>
      </div>

      <label>还款方式</label>
      <select v-model="form.repayType">
        <option value="等额本息">等额本息</option>
        <option value="到期还本">到期还本</option>
        <option value="按季付息">按季付息</option>
      </select>

      <label>融资材料（文件路径或说明）</label>
      <input v-model="form.materials" placeholder="如：/upload/land-contract.pdf" />

      <p class="err" v-if="err">{{ err }}</p>
      <p class="ok" v-if="ok">{{ ok }}</p>
      <button class="btn" :disabled="loading" @click="submit">提交申请</button>
    </div>

    <div class="card">
      <h3>我的融资申请</h3>
      <table>
        <thead>
          <tr>
            <th>申请单号</th>
            <th>金额</th>
            <th>期限</th>
            <th>核定金额</th>
            <th>状态</th>
            <th>审核意见</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="a in list" :key="a.id">
            <td class="no">{{ a.applyNo }}</td>
            <td>¥{{ Number(a.amount).toFixed(2) }}</td>
            <td>{{ a.termMonths }} 个月</td>
            <td>{{ a.approvedAmount ? '¥' + Number(a.approvedAmount).toFixed(2) : '-' }}</td>
            <td>
              <span :class="['tag', statusClass(a.auditStatus)]">{{ statusMap[a.auditStatus] }}</span>
            </td>
            <td class="opinion">{{ a.auditOpinion || '-' }}</td>
          </tr>
        </tbody>
      </table>
      <div class="empty" v-if="!list.length">还没有提交过申请</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'

const statusMap = { 0: '待审核', 1: '审核通过', 2: '审核驳回', 3: '已放款', 4: '已还清' }

const list = ref([])
const err = ref('')
const ok = ref('')
const loading = ref(false)
const form = reactive({ purpose: '', amount: '', termMonths: 6, repayType: '等额本息', materials: '' })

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

const statusClass = (s) => (s === 1 || s === 3 || s === 4 ? '' : s === 2 ? 'red' : 'gray')

async function load() {
  try {
    list.value = await api('/finance/my')
  } catch {
    list.value = []
  }
}

async function submit() {
  err.value = ''
  ok.value = ''
  if (!form.purpose) {
    err.value = '请填写申请原因'
    return
  }
  if (!form.amount || form.amount < 1000) {
    err.value = '申请金额不能低于 1000 元'
    return
  }
  loading.value = true
  try {
    await api('/finance/apply', { method: 'POST', body: form })
    ok.value = '申请已提交，等待审核'
    form.purpose = ''
    form.amount = ''
    await load()
  } catch (e) {
    err.value = e.message
  } finally {
    loading.value = false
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
h2 {
  font-size: 20px;
  margin: 0 0 16px;
}
h3 {
  font-size: 15px;
  margin: 0 0 12px;
}
.card {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.08);
  margin-bottom: 16px;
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
  margin-bottom: 12px;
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
.opinion {
  font-size: 13px;
  color: #8a94a6;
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
.tag.red {
  background: #fdecea;
  color: #c0392b;
}
.hint {
  font-size: 13px;
  color: #8a94a6;
  margin: 0 0 12px;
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
.ok {
  color: #2f7d4f;
  font-size: 13px;
}
</style>
