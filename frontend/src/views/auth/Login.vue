<template>
  <div class="login-page">
    <section class="field">
      <div class="bg-art">
        <span class="glow glow-warm"></span>
        <span class="glow glow-green"></span>
        <span class="ridges"></span>
        <span class="grain"></span>
        <span class="orb orb-1"></span>
        <span class="orb orb-2"></span>
        <span class="orb orb-3"></span>
        <span class="orb orb-4"></span>
        <span class="orb orb-5"></span>
        <span class="orb orb-6"></span>
        <span class="paddy-bed"></span>
        <span class="rice-stalk stalk-1"></span>
        <span class="rice-stalk stalk-2"></span>
        <span class="rice-stalk stalk-3"></span>
        <span class="farmer-figure"></span>
        <span class="fall-seed seed-1"></span>
        <span class="fall-seed seed-2"></span>
        <span class="fall-seed seed-3"></span>
        <span class="fall-seed seed-4"></span>
        <span class="bird bird-1"></span>
        <span class="bird bird-2"></span>
      </div>
      <div class="field-inner">
        <div class="brand">
          <span class="brand-logo">
            <svg class="logo-mark" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                 stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M12 21v-9" />
              <path d="M12 15C8 15 5.5 12.6 5.5 8c4 0 6.5 2.4 6.5 7Z" />
              <path d="M12 12c0-4.2 2.6-6.5 6.5-6.5C18.5 9.7 15.9 12 12 12Z" />
            </svg>
            融销通
          </span>
          <h1 class="brand-title">让每一亩地，<br />都能融到资</h1>
          <p class="brand-sub">农业融资 · 产销对接 · 技术指导</p>
        </div>

        <div class="highlights">
          <div v-for="h in HIGHLIGHTS" :key="h.title" class="highlight">
            <span class="hl-mark" :style="{ background: h.color }"></span>
            <div class="hl-text">
              <b>{{ h.title }}</b>
              <span>{{ h.desc }}</span>
            </div>
          </div>
          <div class="role-hint">
            <span class="role-dots">
              <i v-for="c in ROLE_COLORS" :key="c" :style="{ background: c }"></i>
            </span>
            五类角色，一站协同
          </div>
        </div>
      </div>
    </section>

    <div class="auth-card">
      <div class="card-accent"></div>
      <div class="card-head">
        <h2 class="card-title">欢迎回来</h2>
        <span class="card-badge">安全登录</span>
      </div>
      <p class="card-sub">使用注册手机号登录，身份由账号自动识别</p>

      <form @submit.prevent="handleLogin">
        <label class="field-label" for="login-phone">手机号</label>
        <input
          id="login-phone"
          v-model.trim="form.phone"
          class="input-item"
          type="tel"
          inputmode="numeric"
          maxlength="11"
          placeholder="请输入 11 位手机号"
          @input="form.phone = digitsOnly(form.phone)"
        />
        <label class="field-label" for="login-pwd">密码</label>
        <input
          id="login-pwd"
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
        <span>还没有账号？<a @click="router.push('/register')">免费注册</a></span>
        <a @click="onForgot">忘记密码</a>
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
import { checkPhone, digitsOnly } from '../../utils/validate'

const router = useRouter()
const route = useRoute()

const form = reactive({ phone: '', password: '' })
const loading = ref(false)
const error = ref('')

/* 平台能力说明：不写死无法核对的统计数字 */
const HIGHLIGHTS = [
  { title: '产地直供', desc: '货源大厅 · 供需精准匹配', color: '#2D7A4F' },
  { title: '融资对接', desc: '在线申请 · 资金方审核放款', color: '#C8440A' },
  { title: '农技答疑', desc: '专家知识 · 预约咨询', color: '#2D5D7A' }
]
/* 与注册页、身份占比图同一套角色色板 */
const ROLE_COLORS = ['#2D7A4F', '#C8440A', '#2D5D7A', '#2D7A6A', '#8A6A2F']

async function handleLogin() {
  error.value = ''
  const phoneError = checkPhone(form.phone)
  if (phoneError) {
    error.value = phoneError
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

function onForgot() {
  toast('请联系平台管理员核验身份后重置密码，或直接注册新账号', 'info', 3600)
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

/* ---------- 顶部品牌横幅 ---------- */
.field {
  position: relative;
  width: 100%;
  height: 42vh;
  min-height: 250px;
  background: linear-gradient(118deg, #E7F1DA 0%, #DCEACB 52%, #F2E4C8 100%);
  overflow: hidden;
}

.bg-art {
  position: absolute;
  inset: 0;
}

.glow {
  position: absolute;
  border-radius: 50%;
}

.glow-warm {
  width: 440px;
  height: 440px;
  right: -70px;
  top: -190px;
  background: radial-gradient(circle, rgba(232, 160, 48, 0.32), rgba(232, 160, 48, 0) 68%);
}

.glow-green {
  width: 540px;
  height: 540px;
  left: -140px;
  bottom: -330px;
  background: radial-gradient(circle, rgba(45, 122, 79, 0.26), rgba(45, 122, 79, 0) 70%);
}

.ridges {
  position: absolute;
  inset: -20%;
  background: repeating-linear-gradient(
    104deg,
    transparent 0 33px,
    rgba(45, 122, 79, 0.12) 33px 34px
  );
}

.grain {
  position: absolute;
  inset: 0;
  background-image: radial-gradient(rgba(22, 69, 42, 0.10) 1px, transparent 1px);
  background-size: 24px 24px;
  opacity: 0.5;
}

.field::after {
  content: "";
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 72px;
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
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 3px;
  color: #1A5C38;
  padding-bottom: 3px;
  border-bottom: 2px solid #2D7A4F;
}

.logo-mark {
  width: 17px;
  height: 17px;
  flex: none;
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

/* 右侧能力卡 */
.highlights {
  display: flex;
  flex-direction: column;
  gap: 9px;
  padding-top: 6px;
  min-width: 236px;
}

.highlight {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 9px 14px;
  background: rgba(255, 253, 248, 0.76);
  border: 1px solid rgba(45, 122, 79, 0.16);
  border-radius: 10px;
}

.hl-mark {
  flex: none;
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.hl-text b {
  display: block;
  font-size: 13px;
  color: #16452A;
}

.hl-text span {
  display: block;
  margin-top: 2px;
  font-size: 11px;
  color: #5E8A6C;
}

.role-hint {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 2px 0;
  font-size: 11px;
  color: #4A7A5C;
}

.role-dots {
  display: inline-flex;
  gap: 4px;
}

.role-dots i {
  display: block;
  width: 7px;
  height: 7px;
  border-radius: 50%;
}

/* ---------- 登录卡片 ---------- */
.auth-card {
  position: relative;
  z-index: 2;
  width: 420px;
  margin-top: -112px;
  padding: 32px 34px 24px;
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
  background: linear-gradient(90deg, #2D7A4F, #C8440A 45%, #E8A030 72%, #2D5D7A);
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.card-title {
  font-size: 22px;
  font-weight: 700;
}

.card-badge {
  flex: none;
  padding: 3px 10px;
  font-size: 11px;
  color: #2D7A4F;
  background: #EDF5E3;
  border-radius: 20px;
}

.card-sub {
  margin: 6px 0 20px;
  font-size: 12px;
  color: var(--ink3);
}

.field-label {
  display: block;
  margin: 0 0 6px;
  font-size: 12px;
  font-weight: 700;
  color: var(--ink2);
}

.auth-card .input-item {
  margin-bottom: 14px;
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
  margin-top: 16px;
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

  .highlights {
    display: none;
  }

  .auth-card {
    width: calc(100% - 32px);
    margin-top: -84px;
    padding: 26px 22px 20px;
  }
}

/* ==========================================================================
   动效层：入场依次浮现 + 背景呼吸 + 彩带流光
   只用 transform / opacity / background-position，不改变布局与交互。
   ========================================================================== */

/* 背景光晕：缓慢呼吸漂移，营造呼吸感 */
.glow-warm {
  animation: float-warm 13s ease-in-out infinite;
}

.glow-green {
  animation: float-green 15s ease-in-out infinite;
}

/* 斜纹山脊：按 34px 周期平移，无缝循环 */
.ridges {
  animation: ridge-drift 30s linear infinite;
}

/* 网格点：24px 周期内轻微漂浮 */
.grain {
  animation: grain-drift 20s ease-in-out infinite alternate;
}

/* 入场：品牌区依次上浮 */
.brand-logo {
  animation: rise-in 0.7s var(--ease) both;
}

.brand-title {
  animation: rise-in 0.75s 0.1s var(--ease) both;
}

.brand-sub {
  animation: rise-in 0.8s 0.2s var(--ease) both;
}

/* 入场：能力卡逐条滑入 */
.highlight:nth-child(1) {
  animation: slide-in 0.7s 0.32s var(--ease) both;
}

.highlight:nth-child(2) {
  animation: slide-in 0.7s 0.42s var(--ease) both;
}

.highlight:nth-child(3) {
  animation: slide-in 0.7s 0.52s var(--ease) both;
}

.role-hint {
  animation: rise-in 0.7s 0.62s var(--ease) both;
}

/* 角色色点：依次轻微脉动 */
.role-dots i {
  animation: dot-pulse 2.6s ease-in-out infinite;
}

.role-dots i:nth-child(1) { animation-delay: 0s; }
.role-dots i:nth-child(2) { animation-delay: 0.18s; }
.role-dots i:nth-child(3) { animation-delay: 0.36s; }
.role-dots i:nth-child(4) { animation-delay: 0.54s; }
.role-dots i:nth-child(5) { animation-delay: 0.72s; }

/* 登录卡片：从下方柔和浮入 */
.auth-card {
  animation: card-in 0.85s 0.16s var(--ease) both;
}

.page-foot {
  animation: fade-in 1s 0.9s var(--ease) both;
}

/* 顶部彩带：一道高光缓慢扫过 */
.card-accent {
  overflow: hidden;
}

.card-accent::after {
  content: "";
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.8), transparent);
  transform: translateX(-100%);
  animation: accent-sweep 4s 1.1s ease-in-out infinite;
}

/* Logo 叶片：极轻微摇曳，增加自然感 */
.logo-mark {
  transform-origin: 50% 90%;
  animation: leaf-sway 7s ease-in-out infinite;
}


@keyframes ridge-drift {
  from { transform: translateX(0); }
  to { transform: translateX(34px); }
}

@keyframes grain-drift {
  from { transform: translate(0, 0); }
  to { transform: translate(12px, 12px); }
}

@keyframes rise-in {
  from { opacity: 0; transform: translateY(14px); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes slide-in {
  from { opacity: 0; transform: translateX(20px); }
  to { opacity: 1; transform: translateX(0); }
}

@keyframes card-in {
  from { opacity: 0; transform: translateY(28px) scale(0.985); }
  to { opacity: 1; transform: translateY(0) scale(1); }
}

@keyframes fade-in {
  from { opacity: 0; }
  to { opacity: 1; }
}

@keyframes dot-pulse {
  0%, 100% { opacity: 0.55; transform: scale(1); }
  50% { opacity: 1; transform: scale(1.3); }
}

@keyframes accent-sweep {
  0%, 55% { transform: translateX(-100%); }
  85%, 100% { transform: translateX(100%); }
}

@keyframes leaf-sway {
  0%, 100% { transform: rotate(0deg); }
  50% { transform: rotate(-7deg); }
}

/* ==========================================================================
   常驻动画层：页面停留时持续运行的细节动效
   ========================================================================== */

/* 漂浮光点：彩色、带光晕，明显可见地上下浮动 */
.orb {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}

.orb-1 {
  width: 14px; height: 14px; left: 12%; top: 58%;
  background: rgba(45, 122, 79, 0.38);
  box-shadow: 0 0 0 6px rgba(45, 122, 79, 0.1), 0 0 18px rgba(45, 122, 79, 0.35);
  animation: orb-float 6s ease-in-out infinite;
}

.orb-2 {
  width: 10px; height: 10px; left: 30%; top: 30%;
  background: rgba(200, 68, 10, 0.32);
  box-shadow: 0 0 0 5px rgba(200, 68, 10, 0.09), 0 0 16px rgba(200, 68, 10, 0.3);
  animation: orb-float 7.5s 0.9s ease-in-out infinite;
}

.orb-3 {
  width: 18px; height: 18px; left: 48%; top: 66%;
  background: rgba(232, 160, 48, 0.34);
  box-shadow: 0 0 0 7px rgba(232, 160, 48, 0.1), 0 0 22px rgba(232, 160, 48, 0.4);
  animation: orb-float 8s 1.8s ease-in-out infinite;
}

.orb-4 {
  width: 12px; height: 12px; left: 66%; top: 38%;
  background: rgba(45, 93, 122, 0.32);
  box-shadow: 0 0 0 6px rgba(45, 93, 122, 0.09), 0 0 18px rgba(45, 93, 122, 0.32);
  animation: orb-float 6.8s 0.4s ease-in-out infinite;
}

.orb-5 {
  width: 9px; height: 9px; left: 82%; top: 60%;
  background: rgba(45, 122, 106, 0.36);
  box-shadow: 0 0 0 5px rgba(45, 122, 106, 0.1), 0 0 16px rgba(45, 122, 106, 0.34);
  animation: orb-float 7.2s 2.4s ease-in-out infinite;
}

.orb-6 {
  width: 16px; height: 16px; left: 92%; top: 28%;
  background: rgba(200, 68, 10, 0.26);
  box-shadow: 0 0 0 7px rgba(200, 68, 10, 0.08), 0 0 20px rgba(200, 68, 10, 0.3);
  animation: orb-float 8.5s 1.2s ease-in-out infinite;
}

@keyframes orb-float {
  0%, 100% { transform: translateY(0) scale(1); }
  50% { transform: translateY(-34px) scale(1.18); }
}

/* 稻田：横幅底部随风吹拂的稻浪剪影 */
.paddy-bed {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 74px;
  pointer-events: none;
  background:
    url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='160' height='74' viewBox='0 0 160 74'%3E%3Cg fill='none' stroke='%232D7A4F' stroke-opacity='0.32' stroke-width='1.6' stroke-linecap='round'%3E%3Cpath d='M20 74 Q18 44 22 22'/%3E%3Cpath d='M22 30 q-9 -6 -12 -14 M22 38 q9 -6 12 -14 M22 46 q-9 -6 -12 -14'/%3E%3Cpath d='M62 74 Q60 40 64 16'/%3E%3Cpath d='M64 26 q-9 -6 -12 -14 M64 34 q9 -6 12 -14 M64 42 q-9 -6 -12 -14'/%3E%3Cpath d='M106 74 Q104 44 108 22'/%3E%3Cpath d='M108 30 q-9 -6 -12 -14 M108 38 q9 -6 12 -14 M108 46 q-9 -6 -12 -14'/%3E%3Cpath d='M148 74 Q146 40 150 16'/%3E%3Cpath d='M150 26 q-9 -6 -12 -14 M150 34 q9 -6 12 -14 M150 42 q-9 -6 -12 -14'/%3E%3C/g%3E%3C/svg%3E")
      repeat-x bottom center / 160px 74px;
  opacity: 0.55;
  animation: paddy-sway 5s ease-in-out infinite;
}

@keyframes paddy-sway {
  0%, 100% { transform: translateX(0) skewX(0deg); }
  50% { transform: translateX(-9px) skewX(-1.2deg); }
}

/* 稻穗：三株高低错落，随风摇曳 */
.rice-stalk {
  position: absolute;
  bottom: 18px;
  width: 34px;
  height: 96px;
  pointer-events: none;
  transform-origin: 50% 100%;
  background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='34' height='96' viewBox='0 0 34 96'%3E%3Cg fill='none' stroke='%232D7A4F' stroke-opacity='0.68' stroke-width='2' stroke-linecap='round'%3E%3Cpath d='M17 96 Q15 52 19 14'/%3E%3Cpath d='M19 24 q-11 -5 -14 -16 M19 33 q11 -5 14 -16 M19 43 q-11 -5 -14 -16 M19 53 q11 -5 14 -16'/%3E%3Cg fill='%23C8A03C' fill-opacity='0.72' stroke='none'%3E%3Cellipse cx='6' cy='9' rx='2.6' ry='5' transform='rotate(-32 6 9)'/%3E%3Cellipse cx='32' cy='17' rx='2.6' ry='5' transform='rotate(32 32 17)'/%3E%3Cellipse cx='6' cy='27' rx='2.6' ry='5' transform='rotate(-32 6 27)'/%3E%3Cellipse cx='32' cy='37' rx='2.6' ry='5' transform='rotate(32 32 37)'/%3E%3C/g%3E%3C/g%3E%3C/svg%3E")
      no-repeat center bottom / contain;
}

.stalk-1 {
  left: 3%;
  height: 78px;
  opacity: 0.75;
  animation: stalk-sway 4.2s ease-in-out infinite;
}

.stalk-2 {
  left: 24%;
  height: 104px;
  opacity: 0.85;
  animation: stalk-sway 5.1s 0.7s ease-in-out infinite;
}

.stalk-3 {
  left: 30%;
  height: 88px;
  opacity: 0.7;
  animation: stalk-sway 4.7s 1.4s ease-in-out infinite;
}

@keyframes stalk-sway {
  0%, 100% { transform: rotate(-7deg); }
  50% { transform: rotate(8deg); }
}

/* 农人剪影：戴斗笠弯腰插秧，身体随劳作轻轻起伏 */
.farmer-figure {
  position: absolute;
  left: 17%;
  bottom: 6px;
  width: 58px;
  height: 76px;
  z-index: 1;
  pointer-events: none;
  opacity: 0.85;
  transform-origin: 50% 100%;
  background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='58' height='88' viewBox='0 0 58 88'%3E%3Cg fill='%232D7A4F' fill-opacity='0.82'%3E%3Cellipse cx='29' cy='20' rx='25' ry='7'/%3E%3Cpath d='M11 20 Q29 2 47 20 Z'/%3E%3Ccircle cx='29' cy='27' r='5'/%3E%3Cpath d='M22 33 Q29 30 36 33 L34 52 Q29 56 24 52 Z'/%3E%3Cpath d='M24 52 L19 78 L25 78 L29 55 Z'/%3E%3Cpath d='M34 52 L39 78 L33 78 L29 55 Z'/%3E%3Cpath d='M24 38 Q14 44 9 54 L13 58 Q20 48 27 44 Z'/%3E%3Cpath d='M34 38 Q44 42 49 52 L45 56 Q38 48 31 44 Z'/%3E%3C/g%3E%3C/svg%3E")
      no-repeat center bottom / contain;
  animation: farmer-work 3.6s ease-in-out infinite;
}

@keyframes farmer-work {
  0%, 100% { transform: rotate(-3deg) translateY(0); }
  50% { transform: rotate(4deg) translateY(4px); }
}

/* 飘落的谷粒：金黄，缓缓下落 */
.fall-seed {
  position: absolute;
  width: 6px;
  height: 10px;
  border-radius: 50% 50% 45% 45%;
  background: rgba(200, 160, 60, 0.75);
  box-shadow: 0 0 8px rgba(200, 160, 60, 0.5);
  pointer-events: none;
  opacity: 0;
  animation: seed-fall 6s linear infinite;
}

.seed-1 { left: 18%; top: -12px; animation-delay: 0s; }
.seed-2 { left: 36%; top: -12px; animation-delay: 1.8s; }
.seed-3 { left: 62%; top: -12px; animation-delay: 3.2s; }
.seed-4 { left: 78%; top: -12px; animation-delay: 4.6s; }

@keyframes seed-fall {
  0% { transform: translateY(0) rotate(0deg); opacity: 0; }
  12% { opacity: 0.85; }
  88% { opacity: 0.7; }
  100% { transform: translateY(240px) rotate(220deg); opacity: 0; }
}

/* 飞鸟：掠过横幅的剪影 */
.bird {
  position: absolute;
  width: 26px;
  height: 14px;
  pointer-events: none;
  background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='26' height='14' viewBox='0 0 26 14'%3E%3Cpath d='M1 8 Q7 1 13 7 Q19 1 25 8' fill='none' stroke='%232D7A4F' stroke-opacity='0.6' stroke-width='1.8' stroke-linecap='round'/%3E%3C/svg%3E")
      no-repeat center / contain;
}

.bird-1 {
  top: 22%;
  left: -40px;
  animation: bird-fly 11s linear infinite;
}

.bird-2 {
  top: 34%;
  left: -40px;
  transform: scale(0.75);
  animation: bird-fly 14s 5s linear infinite;
}

@keyframes bird-fly {
  0% { transform: translateX(0) translateY(0); opacity: 0; }
  8% { opacity: 0.7; }
  50% { transform: translateX(50vw) translateY(-16px); opacity: 0.7; }
  92% { opacity: 0.7; }
  100% { transform: translateX(105vw) translateY(8px); opacity: 0; }
}

/* 能力卡圆点：呼吸扩散环，三张卡不同相位 */
.hl-mark {
  animation: mark-breathe 3.4s ease-in-out infinite;
}

.highlight:nth-child(2) .hl-mark {
  animation-delay: 0.45s;
}

.highlight:nth-child(3) .hl-mark {
  animation-delay: 0.9s;
}

@keyframes mark-breathe {
  0%, 100% { box-shadow: 0 0 0 0 rgba(45, 122, 79, 0.32); }
  50% { box-shadow: 0 0 0 6px rgba(45, 122, 79, 0); }
}

/* 安全徽章：柔和脉冲 */
.card-badge {
  animation: badge-glow 4.2s ease-in-out infinite;
}

@keyframes badge-glow {
  0%, 100% { box-shadow: 0 0 0 0 rgba(45, 122, 79, 0.42); }
  50% { box-shadow: 0 0 0 11px rgba(45, 122, 79, 0); }
}

/* 光晕呼吸幅度加大，肉眼可辨 */
@keyframes float-warm {
  0%, 100% { transform: translate(0, 0) scale(1); }
  50% { transform: translate(-40px, 26px) scale(1.16); }
}

@keyframes float-green {
  0%, 100% { transform: translate(0, 0) scale(1); }
  50% { transform: translate(38px, -28px) scale(1.14); }
}

/* 登录卡片：背景光泽缓慢扫过（在背景层，不遮挡内容） */
.auth-card {
  background-image: linear-gradient(105deg, transparent 30%, rgba(255, 255, 255, 0.55) 50%, transparent 70%);
  background-size: 250% 100%;
  animation:
    card-in 0.85s 0.16s var(--ease) both,
    card-sheen 10s 2.2s ease-in-out infinite;
}

@keyframes card-sheen {
  0%, 62% { background-position: 100% 0; }
  100% { background-position: 0% 0; }
}

/* 品牌标题：极淡流光，仅在支持文字背景裁剪时启用 */
@supports ((-webkit-background-clip: text) or (background-clip: text)) {
  .brand-title {
    background-image: linear-gradient(
      100deg,
      #16452A 0%,
      #16452A 38%,
      #5C8A6C 50%,
      #16452A 62%,
      #16452A 100%
    );
    background-size: 260% 100%;
    -webkit-background-clip: text;
    background-clip: text;
    -webkit-text-fill-color: transparent;
    animation:
      rise-in 0.75s 0.1s var(--ease) both,
      title-shine 9s 1.6s linear infinite;
  }
}

@keyframes title-shine {
  from { background-position: 100% 0; }
  to { background-position: 0% 0; }
}

/* 尊重系统「减少动态效果」设置 */
@media (prefers-reduced-motion: reduce) {
  .login-page *,
  .login-page *::before,
  .login-page *::after {
    animation-duration: 0.01ms !important;
    animation-iteration-count: 1 !important;
    transition-duration: 0.01ms !important;
  }
}
</style>
