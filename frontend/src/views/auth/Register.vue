<template>
  <div class="reg-page">
    <section class="banner">
      <div class="ridges"></div>
      <div class="banner-inner">
        <span class="brand-logo">融销通</span>
        <h1 class="banner-title">加入平台，<br />把农产品卖得更远</h1>
        <p class="banner-sub">农业融资 · 产销对接 · 技术指导</p>
      </div>
    </section>

    <div class="reg-card">
      <h2 class="card-title">注册账号</h2>
      <p class="card-sub">注册成功后自动登录，身份决定你能使用的功能</p>

      <form @submit.prevent="handleRegister">
        <label class="field-label">手机号</label>
        <input
          v-model.trim="form.phone"
          class="input-item item"
          type="tel"
          inputmode="numeric"
          maxlength="11"
          placeholder="请输入 11 位手机号"
          @input="form.phone = digitsOnly(form.phone)"
        />

        <label class="field-label">昵称<span>选填</span></label>
        <input
          v-model.trim="form.name"
          class="input-item item"
          maxlength="15"
          placeholder="不填则默认取手机号后四位"
        />

        <div class="two-col">
          <div>
            <label class="field-label">密码</label>
            <input
              v-model="form.password"
              class="input-item item"
              type="password"
              maxlength="20"
              placeholder="6-20 位"
            />
          </div>
          <div>
            <label class="field-label">确认密码</label>
            <input
              v-model="form.confirm"
              class="input-item item"
              type="password"
              maxlength="20"
              placeholder="再输一次"
            />
          </div>
        </div>

        <label class="field-label">注册身份<span>注册后不可自行修改</span></label>
        <div class="role-row">
          <div
            v-for="r in ROLES"
            :key="r.value"
            class="role-item"
            :class="{ active: form.role === r.value }"
            @click="form.role = r.value"
          >
            <b>{{ r.label }}</b>
            <span>{{ r.desc }}</span>
          </div>
        </div>
        <p class="role-note">平台共五种身份：农户、投资方、资金方、农业专家、管理员；管理员账号由平台开通，不开放自助注册</p>

        <p v-if="error" class="form-error">{{ error }}</p>

        <button class="btn btn-primary submit" type="submit" :disabled="loading">
          {{ loading ? '注册中…' : '注册并登录' }}
        </button>
      </form>

      <div class="card-foot">
        <span>已有账号？<a @click="router.push('/login')">返回登录</a></span>
        <a @click="router.push('/login')">忘记密码</a>
      </div>
    </div>

    <p class="page-foot">© 2026 融销通 · 农业融资与产销平台</p>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { register } from '../../api/user'
import { setUser } from '../../utils/auth'
import { toast } from '../../utils/toast'
import { checkPhone, checkPassword, digitsOnly } from '../../utils/validate'

const router = useRouter()

const form = reactive({
  phone: '',
  name: '',
  password: '',
  confirm: '',
  role: 'FARMER'
})

const loading = ref(false)
const error = ref('')

const ROLES = [
  { value: 'FARMER', label: '农户', desc: '发布货源 · 申请融资' },
  { value: 'INVESTOR', label: '投资方', desc: '发布需求 · 采购下单' },
  { value: 'FUNDER', label: '资金方', desc: '审核融资 · 放款' },
  { value: 'EXPERT', label: '农业专家', desc: '发布知识 · 答疑' }
]

async function handleRegister() {
  error.value = ''

  const phoneError = checkPhone(form.phone)
  if (phoneError) {
    error.value = phoneError
    return
  }
  const pwdError = checkPassword(form.password)
  if (pwdError) {
    error.value = pwdError
    return
  }
  if (form.password !== form.confirm) {
    error.value = '两次输入的密码不一致'
    return
  }
  if (!form.role) {
    error.value = '请选择注册身份'
    return
  }

  loading.value = true
  try {
    const data = await register({
      phone: form.phone,
      password: form.password,
      name: form.name,
      role: form.role
    })
    setUser(data)
    toast('注册成功，已为你自动登录', 'success')
    router.replace('/')
  } catch (e) {
    error.value = e.message || '注册失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.reg-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  background: var(--bg);
  padding-bottom: 28px;
}

.banner {
  position: relative;
  width: 100%;
  height: 30vh;
  min-height: 190px;
  background: #E7F1DA;
  overflow: hidden;
}

.ridges {
  position: absolute;
  inset: -20%;
  background: repeating-linear-gradient(
    104deg,
    transparent 0 33px,
    rgba(45, 122, 79, 0.14) 33px 34px
  );
}

.banner::after {
  content: "";
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 60px;
  background: linear-gradient(180deg, rgba(245, 242, 235, 0), var(--bg));
}

.banner-inner {
  position: relative;
  z-index: 1;
  max-width: 1100px;
  height: 100%;
  margin: 0 auto;
  padding: 34px 32px 0;
}

.brand-logo {
  display: inline-block;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 3px;
  color: #1A5C38;
  padding-bottom: 2px;
  border-bottom: 2px solid #2D7A4F;
}

.banner-title {
  margin: 16px 0 8px;
  font-size: 26px;
  line-height: 1.3;
  font-weight: 900;
  color: #16452A;
  letter-spacing: 0.5px;
}

.banner-sub {
  font-size: 12px;
  color: #4A7A5C;
  letter-spacing: 1px;
}

.reg-card {
  position: relative;
  z-index: 2;
  width: 440px;
  margin-top: -92px;
  padding: 28px 32px 22px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: 20px;
  box-shadow: var(--shadow-lg);
}

.card-title {
  font-size: 22px;
  font-weight: 700;
}

.card-sub {
  margin: 6px 0 20px;
  font-size: 12px;
  color: var(--ink3);
}

.field-label {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-bottom: 6px;
  font-size: 12px;
  font-weight: 700;
  color: var(--ink2);
}

.field-label span {
  font-size: 11px;
  font-weight: 400;
  color: var(--ink3);
}

.item {
  height: 42px;
  margin-bottom: 13px;
}

.two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.role-row {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  margin-bottom: 8px;
}

.role-note {
  margin: 0 0 16px;
  font-size: 11px;
  line-height: 1.65;
  color: var(--ink3);
}

.role-item {
  padding: 9px 8px;
  text-align: center;
  background: #F7F4EC;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: all 0.16s;
}

.role-item b {
  display: block;
  font-size: 13px;
  font-weight: 700;
}

.role-item span {
  display: block;
  margin-top: 2px;
  font-size: 10px;
  color: var(--ink3);
  white-space: nowrap;
  transform: scale(0.95);
}

.role-item:hover {
  border-color: #D9C9B6;
}

.role-item.active {
  background: #FFF4EF;
  border-color: var(--accent);
}

.role-item.active b {
  color: var(--accent);
}

.form-error {
  margin: -4px 0 10px;
  font-size: 12px;
  color: #A32D2D;
}

.submit {
  width: 100%;
  height: 44px;
}

.card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 14px;
  font-size: 12px;
  color: var(--ink3);
}

.card-foot a {
  color: var(--accent);
  cursor: pointer;
}

.page-foot {
  margin-top: 24px;
  font-size: 12px;
  color: var(--ink3);
}

@media (max-width: 860px) {
  .banner {
    height: 24vh;
    min-height: 160px;
  }

  .banner-inner {
    padding: 24px 20px 0;
  }

  .banner-title {
    font-size: 20px;
    margin: 12px 0 6px;
  }

  .reg-card {
    width: calc(100% - 32px);
    margin-top: -70px;
    padding: 24px 20px 20px;
  }
}
</style>
