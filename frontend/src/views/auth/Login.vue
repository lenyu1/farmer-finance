<template>
  <div class="login-page">
    <section class="field">
      <div class="ridges"></div>
      <div class="field-inner">
        <div class="brand">
          <span class="brand-logo">融销通</span>
          <h1 class="brand-title">让每一亩地，<br />都能融到资</h1>
          <p class="brand-sub">农业融资 · 产销对接 · 技术指导</p>
        </div>
        <div class="stats">
          <div class="stat">
            <b class="mono">130</b>
            <span>家合作机构</span>
          </div>
          <div class="stat">
            <b class="mono">2,480</b>
            <span>认证农户</span>
          </div>
          <div class="stat">
            <b class="mono">1.2亿</b>
            <span>累计撮合</span>
          </div>
        </div>
      </div>
    </section>

    <div class="auth-card">
      <h2 class="card-title">登录</h2>
      <p class="card-sub">使用注册手机号登录，身份由账号自动识别</p>

      <form @submit.prevent="handleLogin">
        <input
          v-model.trim="form.phone"
          class="input-item"
          type="tel"
          maxlength="11"
          placeholder="请输入手机号"
        />
        <input
          v-model.trim="form.password"
          class="input-item"
          type="password"
          placeholder="请输入密码"
        />
        <p v-if="error" class="form-error">{{ error }}</p>
        <button class="btn btn-primary submit" type="submit" :disabled="loading">
          {{ loading ? '登录中…' : '登录' }}
        </button>
      </form>

      <div class="card-foot">
        <span>还没有账号？<a @click="router.push('/register')">注册</a></span>
        <a>忘记密码</a>
      </div>

      <div class="demo">
        <span class="demo-toggle" @click="demoOpen = !demoOpen">后端接口就绪前，先用演示账号查看首页</span>
        <div v-if="demoOpen" class="demo-list">
          <button
            v-for="item in demoRoles"
            :key="item.role"
            class="demo-btn"
            @click="enterDemo(item)"
          >
            {{ item.label }}
          </button>
        </div>
      </div>
    </div>

    <p class="page-foot">© 2026 融销通 · 农业融资与产销平台</p>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { login } from '../../api/user'
import { setUser } from '../../utils/auth'
import { toast } from '../../utils/toast'

const router = useRouter()
const route = useRoute()

const form = reactive({ phone: '', password: '' })
const loading = ref(false)
const error = ref('')
const demoOpen = ref(false)

const demoRoles = [
  { role: 'FARMER', label: '农户', name: '李建国' },
  { role: 'INVESTOR', label: '投资方', name: '陈明' },
  { role: 'FUNDER', label: '资金方', name: '农信信贷' },
  { role: 'EXPERT', label: '农业专家', name: '王技术' },
  { role: 'ADMIN', label: '管理员', name: '平台管理' }
]

async function handleLogin() {
  error.value = ''
  if (!/^1\d{10}$/.test(form.phone)) {
    error.value = '请输入 11 位手机号'
    return
  }
  if (!form.password) {
    error.value = '请输入密码'
    return
  }

  loading.value = true
  try {
    const data = await login({ phone: form.phone, password: form.password })
    setUser(data)
    toast('登录成功', 'success')
    router.replace(route.query.redirect || '/')
  } catch (e) {
    error.value = e.message || '登录失败'
  } finally {
    loading.value = false
  }
}

function enterDemo(item) {
  setUser({
    id: 'demo-' + item.role.toLowerCase(),
    phone: '13800000000',
    name: item.name,
    role: item.role
  })
  toast('已进入' + item.label + '演示视角', 'success')
  router.replace('/')
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  background: var(--bg);
  padding-bottom: 28px;
}

.field {
  position: relative;
  width: 100%;
  height: 42vh;
  min-height: 250px;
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

.field::after {
  content: "";
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 70px;
  background: linear-gradient(180deg, rgba(245, 242, 235, 0), var(--bg));
}

.field-inner {
  position: relative;
  z-index: 1;
  max-width: 1100px;
  height: 100%;
  margin: 0 auto;
  padding: 38px 32px 0;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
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

.brand-title {
  margin: 18px 0 10px;
  font-size: 30px;
  line-height: 1.3;
  font-weight: 900;
  color: #16452A;
  letter-spacing: 0.5px;
}

.brand-sub {
  font-size: 13px;
  color: #4A7A5C;
  letter-spacing: 1px;
}

.stats {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-top: 14px;
  text-align: right;
}

.stat b {
  display: block;
  font-size: 24px;
  font-weight: 700;
  color: #16452A;
}

.stat span {
  font-size: 12px;
  color: #5E8A6C;
}

.auth-card {
  position: relative;
  z-index: 2;
  width: 400px;
  margin-top: -112px;
  padding: 30px 34px 24px;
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
  margin: 6px 0 22px;
  font-size: 12px;
  color: var(--ink3);
}

.input-item {
  margin-bottom: 12px;
}

.form-error {
  margin: -2px 0 10px;
  font-size: 12px;
  color: #A32D2D;
}

.submit {
  width: 100%;
  margin-top: 2px;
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

.demo {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px dashed var(--border);
  text-align: center;
}

.demo-toggle {
  font-size: 12px;
  color: var(--ink3);
  cursor: pointer;
}

.demo-toggle:hover {
  color: var(--accent);
}

.demo-list {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 6px;
  margin-top: 10px;
}

.demo-btn {
  padding: 7px 0;
  font-size: 12px;
  color: var(--ink2);
  background: var(--bg);
  border: 1.5px solid var(--border);
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.18s;
}

.demo-btn:hover {
  color: var(--accent);
  border-color: var(--accent);
  background: #FFF4EF;
}

.page-foot {
  margin-top: 26px;
  font-size: 12px;
  color: var(--ink3);
}

@media (max-width: 860px) {
  .field {
    height: 34vh;
    min-height: 210px;
  }

  .field-inner {
    padding: 26px 20px 0;
  }

  .brand-title {
    font-size: 22px;
    margin: 12px 0 8px;
  }

  .stats {
    display: none;
  }

  .auth-card {
    width: calc(100% - 32px);
    margin-top: -84px;
    padding: 24px 22px 20px;
  }
}
</style>
