<template>
  <div class="profile-page">
    <div v-if="loading" class="widget loading-box">
      <span class="spinner"></span>
      正在打开主页…
    </div>

    <!-- 管理员主页对外不可见：不区分「不存在」与「无权限」，统一一句话 -->
    <section v-else-if="closed" class="closed">
      <div class="lock" aria-hidden="true"><i></i></div>
      <h2>该用户未开放个人主页</h2>
      <p>为保护账号隐私，管理员的个人主页不对外展示。</p>
      <div class="closed-actions">
        <button class="btn btn-ghost btn-sm" @click="goBack">返回上一页</button>
        <button class="btn btn-primary btn-sm" @click="router.push('/')">回到首页</button>
      </div>
    </section>

    <section v-else-if="notFound" class="closed">
      <div class="lock blank" aria-hidden="true"><i></i></div>
      <h2>用户不存在</h2>
      <p>链接里的用户可能已经注销，或者地址没有复制完整。</p>
      <div class="closed-actions">
        <button class="btn btn-ghost btn-sm" @click="goBack">返回上一页</button>
        <button class="btn btn-primary btn-sm" @click="router.push('/')">回到首页</button>
      </div>
    </section>

    <p v-else-if="error" class="err">{{ error }}</p>

    <template v-else-if="profile">
      <!-- 名片 -->
      <section class="hero widget">
        <div class="avatar" :class="'r-' + profile.role">{{ profile.avatar }}</div>

        <div class="hero-main">
          <div class="name-row">
            <h1 class="hero-name">{{ profile.name }}</h1>
            <span class="role-chip">{{ roleText }}</span>
            <span v-if="profile.privateAccount" class="chip chip-private">仅自己可见</span>
            <span v-else-if="isSelf" class="chip chip-self">这是你的主页</span>
          </div>

          <p class="hero-intro" :class="{ dim: !profile.intro }">
            {{ profile.intro || '这位用户还没有填写简介' }}
          </p>

          <div class="hero-meta">
            <span class="meta-item">{{ profile.location || '未填写地区' }}</span>
            <span class="sep">·</span>
            <span class="meta-item">加入 {{ profile.joinedDays }} 天</span>
            <span class="sep">·</span>
            <span class="meta-item mono">{{ phoneText }}</span>
            <span v-if="!phoneVisible" class="meta-tip">已打码</span>
          </div>
        </div>

        <div class="hero-actions">
          <template v-if="canManage && !profile.privateAccount">
            <button class="btn btn-ghost btn-sm" @click="previewAsVisitor = true">他人视角</button>
            <button class="btn btn-primary btn-sm" @click="openEdit">编辑资料</button>
          </template>
          <template v-else-if="canManage">
            <button class="btn btn-primary btn-sm" @click="openEdit">编辑资料</button>
          </template>
          <template v-else-if="isSelf">
            <button class="btn btn-primary btn-sm" @click="previewAsVisitor = false">回到我的主页</button>
          </template>
          <template v-else>
            <button class="btn btn-primary btn-sm" @click="contact">联系 TA</button>
          </template>
        </div>
      </section>

      <p v-if="isSelf && previewAsVisitor" class="tip-bar">
        正在以他人视角预览：编辑入口与主页管理已隐藏，手机号按访客规则打码
      </p>
      <p v-if="profile.privateAccount" class="tip-bar warn">
        这个账号是平台管理员，主页只对你自己可见；其他人打开会看到「未开放个人主页」
      </p>

      <!-- 四个数字 -->
      <div class="stat-row" :class="{ two: profile.stats.length <= 2 }">
        <div v-for="s in profile.stats" :key="s.key" class="stat">
          <div class="stat-k">{{ s.label }}</div>
          <div class="stat-v mono">
            {{ fmtValue(s) }}<span v-if="s.unit" class="unit">{{ s.unit }}</span>
          </div>
        </div>
      </div>

      <div class="body-grid">
        <!-- 农户看货源，其他身份只看总体数据 -->
        <section class="widget panel">
          <div class="widget-title">
            <span>{{ isFarmer ? '在售商品' : profile.privateAccount ? '账号信息' : '业务概览' }}</span>
            <small v-if="isFarmer && profile.products.length" class="plain">
              最近上架 {{ profile.products.length }} 种
            </small>
          </div>

          <template v-if="isFarmer">
            <div v-if="!profile.products.length" class="empty-box">
              <p class="empty-t">目前没有在售的货源</p>
              <p class="empty-s">货源审核通过后会出现在这里</p>
              <button
                v-if="canManage"
                class="btn btn-ghost btn-sm"
                @click="router.push('/my-products/new')"
              >
                去发布货源
              </button>
            </div>

            <div v-else class="goods-grid">
              <article
                v-for="p in profile.products"
                :key="p.id"
                class="goods"
                @click="router.push('/product/' + p.id)"
              >
                <div class="goods-cover" :style="coverStyle(p.category)">
                  <img v-if="p.cover" :src="p.cover" alt="" @error="$event.target.remove()" />
                  <span v-else class="goods-mark">{{ categoryMark(p.category) }}</span>
                </div>
                <div class="goods-main">
                  <div class="goods-name">{{ p.name }}</div>
                  <div class="goods-sub">{{ p.category }} · 库存 {{ p.stock }} {{ p.unit }}</div>
                </div>
                <div class="goods-price mono">
                  ¥{{ money(p.price) }}<span class="per">/{{ p.unit }}</span>
                </div>
              </article>
            </div>
          </template>

          <template v-else-if="profile.privateAccount">
            <p class="ov-note">管理员账号不参与平台交易，没有公开的业务数据。</p>
            <div class="ov-list">
              <div class="ov-row"><span>平台身份</span><b>平台管理员</b></div>
              <div class="ov-row"><span>加入时间</span><b class="mono">{{ profile.joinedAt || '—' }}</b></div>
              <div class="ov-row"><span>在平台时长</span><b class="mono">{{ profile.joinedDays }} 天</b></div>
              <div class="ov-row"><span>主页可见性</span><b>仅自己可见</b></div>
            </div>
          </template>

          <template v-else>
            <p class="ov-note">平台只公开总体数据，不展示具体业务明细。</p>
            <div class="ov-list">
              <div class="ov-row"><span>平台身份</span><b>{{ roleText }}</b></div>
              <div class="ov-row"><span>加入时间</span><b class="mono">{{ profile.joinedAt || '—' }}</b></div>
              <div class="ov-row"><span>在平台时长</span><b class="mono">{{ profile.joinedDays }} 天</b></div>
              <div class="ov-row"><span>在售货源</span><b>非农户身份，无货源</b></div>
            </div>
          </template>
        </section>

        <!-- 评价 -->
        <section class="widget panel">
          <div class="widget-title">
            <span>收到的评价</span>
            <small v-if="profile.review.count" class="plain">{{ profile.review.count }} 条</small>
          </div>

          <div v-if="!profile.review.count" class="empty-box">
            <p class="empty-t">还没有收到评价</p>
            <p class="empty-s">买家确认收货后可以对商品做出评价</p>
          </div>

          <template v-else>
            <div class="score-head">
              <div class="score-num mono">{{ Number(profile.review.avgScore).toFixed(1) }}</div>
              <div class="score-side">
                <div class="stars">
                  <span
                    v-for="n in 5"
                    :key="n"
                    class="star"
                    :class="{ on: n <= Math.round(profile.review.avgScore) }"
                  >★</span>
                </div>
                <div class="score-sub">
                  满分 5 分 · 共 {{ profile.review.count }} 条商品评价
                </div>
              </div>
            </div>

            <ul class="review-list">
              <li v-for="r in profile.review.items" :key="r.id" class="review">
                <div class="rv-top">
                  <span
                    class="rv-user"
                    :class="{ linkable: r.userRole !== 'ADMIN' }"
                    @click="goUser(r)"
                  >{{ r.userName }}</span>
                  <span class="rv-role">{{ roleName(r.userRole) }}</span>
                  <span class="rv-score mono">{{ r.score }} 分</span>
                  <span class="rv-time mono">{{ formatDate(r.createdAt) }}</span>
                </div>
                <p class="rv-text">{{ r.content }}</p>
                <div class="rv-goods" @click="router.push('/product/' + r.productId)">
                  {{ r.productName }} ›
                </div>
              </li>
            </ul>
          </template>
        </section>
      </div>

      <!-- 管理区只有本人能看到，预览时同样隐藏 -->
      <section v-if="canManage" class="manage">
        <div class="manage-title">主页管理</div>
        <div class="manage-grid">
          <button class="m-item" @click="openEdit">
            <b>编辑资料</b>
            <span>昵称、简介、所在地区</span>
          </button>
          <button class="m-item" @click="router.push('/wallet')">
            <b>我的钱包</b>
            <span>余额与收支流水</span>
          </button>
          <button
            class="m-item"
            @click="router.push(profile.role === 'ADMIN' ? '/admin/products' : '/orders')"
          >
            <b>{{ profile.role === 'ADMIN' ? '商品审核' : '我的订单' }}</b>
            <span>{{ profile.role === 'ADMIN' ? '货源审核与上下架' : '买入与卖出的交易' }}</span>
          </button>
          <button class="m-item" @click="router.push('/messages')">
            <b>消息</b>
            <span>与买家、卖家的会话</span>
          </button>
        </div>
        <p class="manage-note">
          <template v-if="profile.privateAccount">
            管理员主页只对你自己可见，其他账号打开会看到「未开放个人主页」；手机号同样不会外露。
          </template>
          <template v-else>
            主页对所有人可见；手机号只有你自己能看到完整值，访客看到的是中间四位打码的号码。
          </template>
        </p>
      </section>
    </template>

    <!-- 编辑资料 -->
    <div v-if="editOpen" class="mask" @click.self="closeEdit">
      <div class="dialog">
        <div class="dlg-title">编辑资料</div>
        <p class="dlg-sub">下面这些内容会展示在个人主页上，访客可见</p>

        <label class="field">
          <span class="f-label">昵称 <i class="req">*</i></span>
          <input v-model="form.name" maxlength="15" placeholder="建议用真实姓名或店铺名" />
          <span class="f-count">{{ form.name.length }}/15</span>
        </label>

        <label class="field">
          <span class="f-label">所在地区</span>
          <input v-model="form.location" maxlength="50" placeholder="如：浙江杭州" />
          <span class="f-count">{{ form.location.length }}/50</span>
        </label>

        <label class="field">
          <span class="f-label">一句话简介</span>
          <textarea
            v-model="form.intro"
            rows="3"
            maxlength="120"
            placeholder="介绍主营品类、经营年限、合作方式"
          ></textarea>
          <span class="f-count">{{ form.intro.length }}/120</span>
        </label>

        <p class="dlg-tip">手机号与身份由平台维护，不支持自行修改。</p>

        <div class="dlg-foot">
          <button class="btn btn-ghost btn-sm" @click="closeEdit">取消</button>
          <button class="btn btn-primary btn-sm" :disabled="saving" @click="saveEdit">
            {{ saving ? '保存中…' : '保存' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getProfile, getMyProfile, updateProfile } from '../../api/user'
import { getUser, setUser, roleName } from '../../utils/auth'
import { openChat } from '../../utils/chat'
import { toast } from '../../utils/toast'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const error = ref('')
const closed = ref(false)
const notFound = ref(false)
const profile = ref(null)
const previewAsVisitor = ref(false)

const editOpen = ref(false)
const saving = ref(false)
const form = ref({ name: '', intro: '', location: '' })

/** 本人 = 后端返回 isSelf；管理区还要排除「他人视角」预览 */
const isSelf = computed(() => !!(profile.value && profile.value.isSelf))
const canManage = computed(() => isSelf.value && !previewAsVisitor.value)
const isFarmer = computed(() => profile.value && profile.value.role === 'FARMER')
const roleText = computed(() => roleName(profile.value && profile.value.role))

/**
 * 后端只给本人完整手机号，预览时要再打一次码；
 * 访客拿到的本来就是打码值，这里统一处理不会重复打码。
 */
const phoneVisible = computed(() => canManage.value)
const phoneText = computed(() => {
  if (!profile.value) return ''
  const phone = String(profile.value.phone || '')
  return canManage.value ? phone : maskPhone(phone)
})

const CAT_STYLE = {
  粮食: { bg: 'linear-gradient(135deg,#F4EBD7,#E3D3AC)', ink: '#8A6A2F', mark: '粮' },
  蔬菜: { bg: 'linear-gradient(135deg,#E8F1E3,#CDE3C3)', ink: '#2D7A4F', mark: '蔬' },
  水果: { bg: 'linear-gradient(135deg,#FCE9DC,#F5CFB4)', ink: '#B8590C', mark: '果' },
  禽畜: { bg: 'linear-gradient(135deg,#F8EBDD,#EAD2BB)', ink: '#95602C', mark: '禽' },
  水产: { bg: 'linear-gradient(135deg,#E5EFF5,#C7DDE9)', ink: '#2D5D7A', mark: '水' }
}

function themeOf(category) {
  return CAT_STYLE[category] || CAT_STYLE['蔬菜']
}

function coverStyle(category) {
  const t = themeOf(category)
  return { background: t.bg, color: t.ink }
}

function categoryMark(category) {
  return themeOf(category).mark
}

function money(v) {
  return Number(v || 0).toFixed(2)
}

function fmtValue(stat) {
  if (stat.unit === '元') return money(stat.value)
  if (stat.unit === '分') return Number(stat.value || 0).toFixed(1)
  return stat.value
}

function maskPhone(phone) {
  if (!phone || phone.length < 7) return ''
  // 已经是打码值（139****0202）就不再处理
  if (phone.includes('*')) return phone
  return phone.slice(0, 3) + '****' + phone.slice(-4)
}

function formatDate(raw) {
  if (!raw) return ''
  return String(raw).replace('T', ' ').slice(0, 10)
}

function goBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push('/')
  }
}

async function load() {
  loading.value = true
  error.value = ''
  closed.value = false
  notFound.value = false
  previewAsVisitor.value = false

  const id = route.params.id
  try {
    const data = id ? await getProfile(id) : await getMyProfile()
    profile.value = data
  } catch (e) {
    if (e.code === 403) {
      closed.value = true
    } else if (e.code === 404) {
      notFound.value = true
    } else {
      error.value = e.message || '主页加载失败'
    }
    profile.value = null
  } finally {
    loading.value = false
  }
}

function contact() {
  if (!profile.value) return
  openChat({
    id: profile.value.id,
    name: profile.value.name,
    roleText: roleText.value
  })
}

/** 评价里的评论人：管理员不生成跳转，避免暴露入口 */
function goUser(review) {
  if (!review || !review.userId) return
  if (review.userRole === 'ADMIN') return
  router.push('/u/' + review.userId)
}

function openEdit() {
  form.value = {
    name: profile.value.name || '',
    intro: profile.value.intro || '',
    location: profile.value.location || ''
  }
  editOpen.value = true
}

function closeEdit() {
  if (saving.value) return
  editOpen.value = false
}

async function saveEdit() {
  const name = form.value.name.trim()
  const intro = form.value.intro.trim()
  const location = form.value.location.trim()

  if (!name) {
    toast('昵称不能为空', 'warn')
    return
  }
  if (name.length > 15) {
    toast('昵称不能超过 15 个字', 'warn')
    return
  }
  if (intro.length > 120) {
    toast('简介不能超过 120 个字', 'warn')
    return
  }
  if (location.length > 50) {
    toast('所在地区不能超过 50 个字', 'warn')
    return
  }

  saving.value = true
  try {
    await updateProfile({ name, intro, location })

    // 同步本地登录态，导航栏昵称立刻跟着变
    const me = getUser()
    if (me && me.id === profile.value.id) {
      setUser({ ...me, name })
    }

    editOpen.value = false
    toast('资料已更新', 'success')
    await load()
  } catch (e) {
    toast(e.message || '保存失败，请稍后再试', 'warn')
  } finally {
    saving.value = false
  }
}

watch(() => route.params.id, load)
onMounted(load)
</script>

<style scoped>
.profile-page {
  max-width: 1120px;
  margin: 0 auto;
}

.loading-box {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: var(--ink2);
}

.spinner {
  width: 14px;
  height: 14px;
  border: 2px solid var(--border);
  border-top-color: var(--accent);
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.err {
  padding: 14px 16px;
  font-size: 13px;
  color: var(--accent);
  background: #FBEDE6;
  border: 1.5px solid #F3D6C7;
  border-radius: var(--radius);
}

/* ---------- 未开放 / 不存在 ---------- */

.closed {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 64px 24px 72px;
  text-align: center;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.closed h2 {
  margin-top: 18px;
  font-size: 17px;
  font-weight: 700;
  color: var(--ink);
}

.closed p {
  max-width: 340px;
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--ink3);
}

.closed-actions {
  display: flex;
  gap: 10px;
  margin-top: 22px;
}

/* 用 CSS 画一把锁，不引图标库 */
.lock {
  position: relative;
  width: 46px;
  height: 46px;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  background: var(--surface2);
  border-radius: 50%;
}

.lock i {
  position: relative;
  display: block;
  width: 20px;
  height: 15px;
  margin-bottom: 13px;
  background: var(--ink3);
  border-radius: 3px;
}

.lock i::before {
  content: '';
  position: absolute;
  left: 50%;
  bottom: 100%;
  width: 12px;
  height: 10px;
  margin-left: -6px;
  border: 2px solid var(--ink3);
  border-bottom: none;
  border-radius: 8px 8px 0 0;
}

.lock.blank i {
  background: var(--border);
}

.lock.blank i::before {
  border-color: var(--border);
}

/* ---------- 名片 ---------- */

.hero {
  display: flex;
  align-items: flex-start;
  gap: 18px;
  padding: 22px 24px;
}

.avatar {
  flex: none;
  width: 66px;
  height: 66px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
  font-weight: 700;
  color: #fff;
  background: var(--accent2);
  border-radius: 50%;
}

.avatar.r-FARMER {
  background: linear-gradient(135deg, #E8A030, #C8440A);
}

.avatar.r-INVESTOR {
  background: linear-gradient(135deg, #4A83B8, #2D5D7A);
}

.avatar.r-FUNDER {
  background: linear-gradient(135deg, #4E9A72, #2D7A4F);
}

.avatar.r-EXPERT {
  background: linear-gradient(135deg, #8C7BB8, #5B4A85);
}

.avatar.r-ADMIN {
  background: linear-gradient(135deg, #8A8478, #5C574E);
}

.hero-main {
  flex: 1;
  min-width: 0;
}

.name-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.hero-name {
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 0.4px;
  color: var(--ink);
}

.role-chip {
  padding: 1px 8px;
  font-size: 11px;
  color: #fff;
  background: var(--accent2);
  border-radius: 3px;
}

.chip {
  padding: 1px 8px;
  font-size: 11px;
  border-radius: 3px;
}

.chip-self {
  color: var(--accent3);
  background: #E7F1E9;
}

.chip-private {
  color: var(--ink2);
  background: var(--surface2);
}

.hero-intro {
  margin-top: 9px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--ink2);
}

.hero-intro.dim {
  color: var(--ink3);
}

.hero-meta {
  display: flex;
  align-items: center;
  gap: 7px;
  flex-wrap: wrap;
  margin-top: 8px;
  font-size: 12px;
  color: var(--ink3);
}

.sep {
  color: var(--border);
}

.meta-tip {
  padding: 0 5px;
  font-size: 10px;
  color: var(--ink3);
  background: var(--surface2);
  border-radius: 3px;
}

.hero-actions {
  flex: none;
  display: flex;
  gap: 8px;
  padding-top: 4px;
}

.btn-sm {
  height: 34px;
  padding: 0 14px;
  font-size: 13px;
}

/* ---------- 提示条 ---------- */

.tip-bar {
  margin-top: 10px;
  padding: 9px 14px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--accent3);
  background: #EDF4EE;
  border: 1px solid #CFE3D3;
  border-radius: var(--radius-sm);
}

.tip-bar.warn {
  color: #8A6A2F;
  background: #FBF3E4;
  border-color: #EEDDBB;
}

/* ---------- 四个数字 ---------- */

.stat-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  margin: 12px 0;
}

.stat-row.two {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.stat {
  padding: 14px 16px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.stat-k {
  font-size: 11px;
  color: var(--ink3);
}

.stat-v {
  margin-top: 6px;
  font-size: 20px;
  font-weight: 700;
  color: var(--ink);
}

.stat-v .unit {
  margin-left: 2px;
  font-size: 11px;
  font-weight: 400;
  color: var(--ink3);
}

/* ---------- 两栏 ---------- */

.body-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(0, 1fr);
  gap: 12px;
}

.panel .widget-title {
  margin-bottom: 12px;
}

.widget-title .plain {
  cursor: default;
  color: var(--ink3);
}

.widget-title .plain:hover {
  text-decoration: none;
}

/* 货源 */

.goods-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.goods {
  display: grid;
  grid-template-columns: 48px minmax(0, 1fr) auto;
  gap: 10px;
  align-items: center;
  padding: 9px 10px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: border-color 0.18s;
}

.goods:hover {
  border-color: #C9C0AC;
}

.goods-cover {
  width: 48px;
  height: 48px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  border-radius: 6px;
}

.goods-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.goods-mark {
  font-size: 18px;
  font-weight: 700;
}

.goods-main {
  min-width: 0;
}

.goods-name {
  font-size: 13px;
  font-weight: 700;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.goods-sub {
  margin-top: 3px;
  font-size: 11px;
  color: var(--ink3);
}

.goods-price {
  font-size: 13px;
  font-weight: 700;
  color: var(--accent);
  white-space: nowrap;
}

.goods-price .per {
  font-size: 10px;
  font-weight: 400;
  color: var(--ink3);
}

/* 业务概览 */

.ov-note {
  margin-bottom: 10px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--ink3);
}

.ov-list {
  border-top: 1px dashed var(--border);
}

.ov-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 0;
  font-size: 12px;
  color: var(--ink3);
  border-bottom: 1px dashed var(--border);
}

.ov-row:last-child {
  border-bottom: none;
}

.ov-row b {
  font-weight: 400;
  color: var(--ink2);
}

/* 空状态 */

.empty-box {
  padding: 26px 12px;
  text-align: center;
  background: #FAF7F0;
  border: 1px dashed var(--border);
  border-radius: var(--radius-sm);
}

.empty-t {
  font-size: 13px;
  color: var(--ink2);
}

.empty-s {
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink3);
}

.empty-box .btn {
  margin-top: 12px;
}

/* 评价 */

.score-head {
  display: flex;
  align-items: center;
  gap: 14px;
  padding-bottom: 12px;
  border-bottom: 1px dashed var(--border);
}

.score-num {
  font-size: 32px;
  font-weight: 700;
  line-height: 1;
  color: var(--accent);
}

.stars {
  display: flex;
  gap: 2px;
}

.star {
  font-size: 13px;
  color: var(--border);
}

.star.on {
  color: var(--accent2);
}

.score-sub {
  margin-top: 4px;
  font-size: 11px;
  color: var(--ink3);
}

.review-list {
  list-style: none;
}

.review {
  padding: 12px 0;
  border-bottom: 1px dashed var(--border);
}

.review:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.rv-top {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 11px;
  color: var(--ink3);
}

.rv-user {
  font-size: 12px;
  font-weight: 700;
  color: var(--ink2);
}

.rv-user.linkable {
  cursor: pointer;
}

.rv-user.linkable:hover {
  color: var(--accent);
}

.rv-role {
  padding: 0 4px;
  font-size: 10px;
  color: var(--ink3);
  background: var(--surface2);
  border-radius: 3px;
}

.rv-score {
  color: var(--accent2);
}

.rv-time {
  margin-left: auto;
}

.rv-text {
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--ink2);
}

.rv-goods {
  display: inline-block;
  margin-top: 6px;
  font-size: 11px;
  color: var(--ink3);
  cursor: pointer;
}

.rv-goods:hover {
  color: var(--accent);
}

/* ---------- 主页管理 ---------- */

.manage {
  margin-top: 12px;
  padding: 18px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.manage-title {
  margin-bottom: 12px;
  font-size: 13px;
  font-weight: 700;
}

.manage-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.m-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  text-align: left;
  background: #FAF7F0;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: border-color 0.18s, background 0.18s;
}

.m-item:hover {
  background: var(--surface);
  border-color: var(--border);
}

.m-item b {
  font-size: 13px;
  font-weight: 700;
  color: var(--ink);
}

.m-item span {
  font-size: 11px;
  color: var(--ink3);
}

.manage-note {
  margin-top: 12px;
  font-size: 11px;
  line-height: 1.7;
  color: var(--ink3);
}

/* ---------- 编辑弹窗 ---------- */

.mask {
  position: fixed;
  inset: 0;
  z-index: 60;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background: rgba(26, 23, 18, 0.42);
}

.dialog {
  width: 100%;
  max-width: 420px;
  padding: 22px;
  background: var(--surface);
  border-radius: var(--radius);
  box-shadow: var(--shadow-lg);
}

.dlg-title {
  font-size: 16px;
  font-weight: 700;
}

.dlg-sub {
  margin-top: 6px;
  font-size: 12px;
  color: var(--ink3);
}

.field {
  position: relative;
  display: block;
  margin-top: 14px;
}

.f-label {
  display: block;
  margin-bottom: 6px;
  font-size: 12px;
  color: var(--ink2);
}

.req {
  color: var(--accent);
  font-style: normal;
}

.field input,
.field textarea {
  width: 100%;
  padding: 9px 11px;
  font-size: 13px;
  font-family: inherit;
  color: var(--ink);
  background: #FCFAF5;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  outline: none;
  resize: none;
}

.field input:focus,
.field textarea:focus {
  border-color: var(--accent2);
}

.f-count {
  position: absolute;
  right: 10px;
  bottom: 8px;
  font-size: 10px;
  color: var(--ink3);
  pointer-events: none;
}

.dlg-tip {
  margin-top: 14px;
  font-size: 11px;
  color: var(--ink3);
}

.dlg-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 18px;
}

/* ---------- 响应式 ---------- */

@media (max-width: 900px) {
  .body-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .stat-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .manage-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .hero {
    flex-wrap: wrap;
    padding: 18px;
  }

  .avatar {
    width: 54px;
    height: 54px;
    font-size: 22px;
  }

  .hero-actions {
    width: 100%;
    padding-top: 0;
  }

  .hero-actions .btn {
    flex: 1;
  }

  .goods-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .hero-name {
    font-size: 18px;
  }
}
</style>
