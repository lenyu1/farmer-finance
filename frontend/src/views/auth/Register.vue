<template>
  <div class="reg-page" :class="'theme-' + form.role.toLowerCase()">
    <!-- 整页底色随身份平滑过渡 -->
    <div class="page-tint" :style="{ backgroundColor: currentRole.soft }"></div>

    <section class="banner">
      <div :key="form.role" class="bg-art">
        <span class="base"></span>
        <span class="pattern"></span>
        <span class="glow glow-a"></span>
        <span class="glow glow-b"></span>
      </div>
      <div class="banner-inner">
        <div class="banner-top">
          <span class="brand-logo">
            <svg class="logo-mark" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                 stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M12 21v-9" />
              <path d="M12 15C8 15 5.5 12.6 5.5 8c4 0 6.5 2.4 6.5 7Z" />
              <path d="M12 12c0-4.2 2.6-6.5 6.5-6.5C18.5 9.7 15.9 12 12 12Z" />
            </svg>
            融销通
          </span>
          <span class="theme-chip">
            <i :style="{ background: currentRole.accent }"></i>
            {{ currentRole.chip }}
          </span>
        </div>

        <transition name="copy" mode="out-in">
          <div :key="form.role" class="banner-copy">
            <h1 class="banner-title">{{ currentRole.title }}</h1>
            <p class="banner-sub">{{ currentRole.sub }}</p>
          </div>
        </transition>

        <div class="role-strip">
          <span class="strip-label">身份主题</span>
          <i
            v-for="r in ROLES"
            :key="r.value"
            class="strip-dot"
            :class="{ on: form.role === r.value }"
            :style="{ background: r.accent }"
          ></i>
          <span class="strip-tip">选择下方身份，背景与文案随之切换</span>
        </div>
      </div>
    </section>

    <div class="reg-card">
      <div class="card-accent"></div>
      <div class="card-head">
        <h2 class="card-title">注册账号</h2>
        <span class="card-badge">身份可选</span>
      </div>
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
            :style="{ '--own': r.accent, '--own-soft': r.soft }"
            @click="form.role = r.value"
          >
            <span class="role-dot"></span>
            <b>{{ r.label }}</b>
            <span class="role-desc">{{ r.desc }}</span>
          </div>
        </div>

        <div class="role-tip" :style="{ borderLeftColor: currentRole.accent }">
          <span class="tip-label">当前身份</span>
          <b :style="{ color: currentRole.accent }">{{ currentRole.label }}</b>
          <span class="tip-desc">{{ currentRole.intro }}</span>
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
import { computed, reactive, ref } from 'vue'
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

/* 每种身份一套主题：横幅配色、纹理、文案、强调色都随之切换 */
const ROLES = [
  {
    value: 'FARMER', label: '农户', desc: '发布货源 · 申请融资',
    chip: '产地直供', accent: '#2D7A4F', soft: '#EDF5E3',
    title: '把地里的收成，\n卖到更远的地方',
    sub: '发布货源、在线融资，让每一季劳作都有回响',
    intro: '可发布货源、管理订单并在线申请融资'
  },
  {
    value: 'INVESTOR', label: '投资方', desc: '发布需求 · 采购下单',
    chip: '产销对接', accent: '#C8440A', soft: '#FFF1E8',
    title: '找到稳定好货源，\n把生意做得更稳',
    sub: '发布采购需求、比价下单，交易全程可追踪',
    intro: '可发布采购需求、挑选产地货源并下单'
  },
  {
    value: 'FUNDER', label: '资金方', desc: '审核融资 · 放款',
    chip: '资金扶持', accent: '#2D5D7A', soft: '#EAF2F7',
    title: '让每一笔资金，\n落到真正需要的地方',
    sub: '审核融资申请，管理放款进度与回款',
    intro: '可审核融资申请、安排放款并跟踪回款'
  },
  {
    value: 'EXPERT', label: '农业专家', desc: '发布知识 · 答疑',
    chip: '农技护航', accent: '#2D7A6A', soft: '#E8F3EF',
    title: '把多年经验，\n写成农户的收成',
    sub: '发布农技知识、接受预约，为生产答疑',
    intro: '可发布农技文章、管理预约并在线答疑'
  }
]

const currentRole = computed(() => ROLES.find((r) => r.value === form.role) || ROLES[0])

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
/* ---------- 四套身份主题 ---------- */
.reg-page,
.reg-page.theme-farmer {
  --r-bg1: #E7F1DA;
  --r-bg2: #CFE3B8;
  --r-ink: #16452A;
  --r-ink2: #4A7A5C;
  --r-accent: #2D7A4F;
  --r-line: rgba(45, 122, 79, 0.14);
  --r-glow: rgba(45, 122, 79, 0.24);
  --r-pattern: repeating-linear-gradient(104deg, transparent 0 32px, rgba(45, 122, 79, 0.13) 32px 34px);
  --r-pattern-size: auto;
}

.reg-page.theme-investor {
  --r-bg1: #FBEFD8;
  --r-bg2: #F4DDB6;
  --r-ink: #6B3410;
  --r-ink2: #9A6630;
  --r-accent: #C8440A;
  --r-line: rgba(200, 68, 10, 0.14);
  --r-glow: rgba(232, 160, 48, 0.32);
  --r-pattern: radial-gradient(rgba(200, 68, 10, 0.14) 1.2px, transparent 1.2px);
  --r-pattern-size: 22px 22px;
}

.reg-page.theme-funder {
  --r-bg1: #E2EEF3;
  --r-bg2: #C9DFEA;
  --r-ink: #1B4055;
  --r-ink2: #4C7488;
  --r-accent: #2D5D7A;
  --r-line: rgba(45, 93, 122, 0.15);
  --r-glow: rgba(45, 93, 122, 0.24);
  --r-pattern: repeating-linear-gradient(0deg, transparent 0 26px, rgba(45, 93, 122, 0.13) 26px 27px);
  --r-pattern-size: auto;
}

.reg-page.theme-expert {
  --r-bg1: #E4F0EA;
  --r-bg2: #CDE7DC;
  --r-ink: #1C5148;
  --r-ink2: #4E8578;
  --r-accent: #2D7A6A;
  --r-line: rgba(45, 122, 106, 0.15);
  --r-glow: rgba(45, 122, 106, 0.24);
  --r-pattern: repeating-linear-gradient(135deg, transparent 0 22px, rgba(45, 122, 106, 0.13) 22px 23px);
  --r-pattern-size: auto;
}

.reg-page {
  position: relative;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  background: var(--bg);
  padding-bottom: 28px;
}

.page-tint {
  position: fixed;
  inset: 0;
  z-index: 0;
  opacity: 0.5;
  pointer-events: none;
  transition: background-color 0.55s ease;
}

/* ---------- 顶部横幅 ---------- */
.banner {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 34vh;
  min-height: 232px;
  overflow: hidden;
}

.bg-art {
  position: absolute;
  inset: 0;
  animation: artIn 0.55s ease both;
}

.bg-art .base {
  position: absolute;
  inset: 0;
  background: linear-gradient(118deg, var(--r-bg1) 0%, var(--r-bg2) 100%);
}

.bg-art .pattern {
  position: absolute;
  inset: -20%;
  background-image: var(--r-pattern);
  background-size: var(--r-pattern-size);
}

.glow {
  position: absolute;
  border-radius: 50%;
}

.glow-a {
  width: 420px;
  height: 420px;
  right: -80px;
  top: -190px;
  background: radial-gradient(circle, var(--r-glow), transparent 68%);
}

.glow-b {
  width: 460px;
  height: 460px;
  left: -120px;
  bottom: -300px;
  background: radial-gradient(circle, var(--r-glow), transparent 70%);
}

.banner::after {
  content: "";
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 62px;
  background: linear-gradient(180deg, rgba(255, 253, 248, 0), rgba(255, 253, 248, 0.88));
}

.banner-inner {
  position: relative;
  z-index: 1;
  max-width: 1100px;
  height: 100%;
  margin: 0 auto;
  padding: 26px 32px 0;
  display: flex;
  flex-direction: column;
}

.banner-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.brand-logo {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 3px;
  color: var(--r-ink);
  padding-bottom: 3px;
  border-bottom: 2px solid var(--r-accent);
}

.logo-mark {
  width: 17px;
  height: 17px;
  flex: none;
}

.theme-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 12px;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.5px;
  color: var(--r-ink);
  background: rgba(255, 253, 248, 0.78);
  border: 1px solid rgba(255, 255, 255, 0.7);
  border-radius: 20px;
  transition: color 0.5s ease;
}

.theme-chip i {
  display: block;
  width: 7px;
  height: 7px;
  border-radius: 50%;
}

.banner-copy {
  margin-top: 16px;
}

.banner-title {
  font-size: 26px;
  line-height: 1.34;
  font-weight: 900;
  letter-spacing: 0.5px;
  white-space: pre-line;
  color: var(--r-ink);
}

.banner-sub {
  margin-top: 7px;
  font-size: 12px;
  letter-spacing: 0.5px;
  color: var(--r-ink2);
}

.role-strip {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-top: auto;
  margin-bottom: 14px;
  font-size: 11px;
  color: var(--r-ink2);
}

.strip-label {
  font-weight: 700;
  color: var(--r-ink);
}

.strip-dot {
  display: block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  opacity: 0.45;
  transition: transform 0.25s, opacity 0.25s, box-shadow 0.25s;
}

.strip-dot.on {
  opacity: 1;
  transform: scale(1.35);
  box-shadow: 0 0 0 3px rgba(255, 255, 255, 0.7);
}

.strip-tip {
  margin-left: 6px;
  opacity: 0.85;
}

/* 文案切换动画 */
.copy-enter-active,
.copy-leave-active {
  transition: opacity 0.22s ease, transform 0.22s ease;
}

.copy-enter-from {
  opacity: 0;
  transform: translateY(8px);
}

.copy-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

@keyframes artIn {
  from { opacity: 0; }
  to { opacity: 1; }
}

/* ---------- 注册卡片 ---------- */
.reg-card {
  position: relative;
  z-index: 2;
  width: 460px;
  margin-top: -84px;
  padding: 28px 32px 22px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: 20px;
  box-shadow: 0 18px 48px rgba(26, 23, 18, 0.14);
  overflow: hidden;
}

.card-accent {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  background: linear-gradient(90deg, var(--r-accent), var(--accent2));
  transition: background 0.5s ease;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.card-badge {
  flex: none;
  padding: 3px 10px;
  font-size: 11px;
  color: var(--r-accent);
  background: var(--surface2);
  border-radius: 20px;
  transition: color 0.5s ease;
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

.reg-card .input-item:focus {
  border-color: var(--r-accent);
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
  margin-bottom: 10px;
}

.role-item {
  position: relative;
  padding: 9px 8px 8px;
  text-align: center;
  background: #F7F4EC;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: border-color 0.22s, background 0.22s, box-shadow 0.22s;
}

.role-dot {
  display: inline-block;
  width: 7px;
  height: 7px;
  margin-right: 5px;
  border-radius: 50%;
  background: var(--own);
  vertical-align: middle;
  opacity: 0.55;
  transition: opacity 0.22s, transform 0.22s;
}

.role-item b {
  display: inline;
  font-size: 13px;
  font-weight: 700;
  vertical-align: middle;
}

.role-desc {
  display: block;
  margin-top: 3px;
  font-size: 10px;
  color: var(--ink3);
  white-space: nowrap;
  transform: scale(0.95);
}

.role-item:hover {
  border-color: var(--own);
}

.role-item.active {
  background: var(--own-soft);
  border-color: var(--own);
  box-shadow: 0 0 0 2px rgba(255, 255, 255, 0.8) inset;
}

.role-item.active b {
  color: var(--own);
}

.role-item.active .role-dot {
  opacity: 1;
  transform: scale(1.25);
}

.role-tip {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 7px;
  padding: 8px 12px;
  margin-bottom: 8px;
  background: var(--surface2);
  border-left: 3px solid var(--r-accent);
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
  font-size: 11px;
  color: var(--ink2);
}

.tip-label {
  font-size: 10px;
  color: var(--ink3);
}

.role-tip b {
  font-size: 12px;
}

.tip-desc {
  color: var(--ink3);
}

.role-note {
  margin: 0 0 16px;
  font-size: 11px;
  line-height: 1.65;
  color: var(--ink3);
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

.reg-card .submit {
  background: var(--r-accent);
  transition: background 0.5s ease, opacity 0.18s;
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
  position: relative;
  z-index: 1;
  margin-top: 24px;
  font-size: 12px;
  color: var(--ink3);
}

@media (max-width: 860px) {
  .banner {
    height: 26vh;
    min-height: 176px;
  }

  .banner-inner {
    padding: 20px 20px 0;
  }

  .banner-title {
    font-size: 19px;
  }

  .banner-sub,
  .role-strip {
    display: none;
  }

  .reg-card {
    width: calc(100% - 32px);
    margin-top: -62px;
    padding: 24px 20px 20px;
  }
}
</style>
