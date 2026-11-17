<template>
  <div class="detail">
    <button class="back" @click="goBack">← 返回货源大厅</button>

    <div v-if="loading" class="widget">
      <p class="empty">正在加载商品…</p>
    </div>

    <div v-else-if="error" class="widget">
      <p class="empty">{{ error }}</p>
      <button class="retry" @click="load">重新加载</button>
    </div>

    <template v-else-if="product">
      <div class="detail-grid">
        <!-- 左：图片 -->
        <section class="widget media">
          <div class="media-main" :style="coverStyle">
            <img v-if="activeImg" :src="activeImg" alt="" @error="activeImg = ''" />
            <span v-else class="media-mark">{{ categoryMark }}</span>
          </div>
          <div v-if="images.length > 1" class="media-thumbs">
            <button
              v-for="img in images"
              :key="img"
              class="thumb"
              :class="{ on: activeImg === img }"
              @click="activeImg = img"
            >
              <img :src="img" alt="" />
            </button>
          </div>
        </section>

        <!-- 右：信息 -->
        <section class="info">
          <div class="info-hd">
            <span class="chip">{{ product.category }}</span>
            <span v-if="product.stock > 0" class="stock">
              库存 {{ product.stock }} {{ product.unit }}
            </span>
            <span v-else class="stock out">暂时缺货</span>
          </div>

          <h1 class="name">{{ product.name }}</h1>

          <div class="price-row">
            <span class="price mono">¥{{ Number(product.price).toFixed(2) }}</span>
            <span class="unit">/ {{ product.unit }}</span>
            <span class="calc">{{ calcText(product.price, product.unit) }}</span>
          </div>

          <div class="farmer-card">
            <div class="avatar">{{ farmerInitial }}</div>
            <div class="farmer-main">
              <div class="farmer-name">
                {{ product.farmerName }}
                <span v-if="product.farmerId" class="farmer-link" @click="goFarmer">主页 ›</span>
              </div>
              <div class="farmer-sub">发布农户 · {{ product.farmerPhone || '未留电话' }}</div>
            </div>
            <span class="farmer-tag">平台认证</span>
          </div>

          <ul class="meta-list">
            <li>
              <span class="k">浏览次数</span>
              <span class="v mono">{{ product.viewCount || 0 }} 次</span>
            </li>
            <li>
              <span class="k">当前状态</span>
              <span class="v">{{ product.statusText }}</span>
            </li>
          </ul>

          <div class="buy-row">
            <span class="buy-label">采购数量</span>
            <div class="stepper">
              <button :disabled="qty <= 1" @click="qty = Math.max(1, qty - 1)">−</button>
              <input class="qty mono" :value="qty" @change="onQty($event)" />
              <button
                :disabled="product.stock <= 0 || qty >= product.stock"
                @click="qty = Math.min(product.stock, qty + 1)"
              >
                +
              </button>
            </div>
            <span class="buy-unit">
              {{ qty }} {{ product.unit }} 约 ¥{{ (Number(product.price) * qty).toFixed(2) }}
            </span>
          </div>

          <div class="actions">
            <button
              class="btn btn-primary"
              :disabled="product.stock <= 0 || adding"
              @click="addToCart"
            >
              {{ adding ? '加入中…' : '加入购物车' }}
            </button>
            <button v-if="canContact" class="btn btn-chat" @click="contactFarmer">
              联系农户
            </button>
            <button v-else class="btn btn-ghost" disabled>自己发布的货源</button>
          </div>
          <p class="tip">
            同一商品重复加入会在购物车中累加数量 ·
            <span class="link" @click="router.push('/cart')">去购物车结算</span>
          </p>
        </section>
      </div>

      <section class="widget desc">
        <div class="widget-title">商品描述</div>
        <p v-if="product.detail" class="desc-text">{{ product.detail }}</p>
        <p v-else class="empty">农户暂未填写商品描述</p>
      </section>

      <CommentPanel :target-id="product.id" />
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getProduct } from '../../api/product'
import { addToCart as addCartItem } from '../../api/cart'
import CommentPanel from '../../components/CommentPanel.vue'
import { calcText } from '../../config/unit'
import { getUser } from '../../utils/auth'
import { openChat } from '../../utils/chat'
import { toast } from '../../utils/toast'

const route = useRoute()
const router = useRouter()

const product = ref(null)
const images = ref([])
const activeImg = ref('')
const loading = ref(true)
const error = ref('')
const qty = ref(1)
const adding = ref(false)

const CAT_STYLE = {
  粮食: { bg: 'linear-gradient(135deg,#F4EBD7,#E3D3AC)', ink: '#8A6A2F', mark: '粮' },
  蔬菜: { bg: 'linear-gradient(135deg,#E8F1E3,#CDE3C3)', ink: '#2D7A4F', mark: '蔬' },
  水果: { bg: 'linear-gradient(135deg,#FCE9DC,#F5CFB4)', ink: '#B8590C', mark: '果' },
  禽畜: { bg: 'linear-gradient(135deg,#F8EBDD,#EAD2BB)', ink: '#95602C', mark: '禽' },
  水产: { bg: 'linear-gradient(135deg,#E5EFF5,#C7DDE9)', ink: '#2D5D7A', mark: '水' }
}

const theme = computed(() => CAT_STYLE[product.value?.category] || CAT_STYLE['蔬菜'])
const coverStyle = computed(() => ({ background: theme.value.bg, color: theme.value.ink }))
const categoryMark = computed(() => theme.value.mark)
const farmerInitial = computed(() => (product.value?.farmerName || '农').slice(0, 1))

/** 自己发布的货源不显示「联系农户」 */
const canContact = computed(() => {
  const me = getUser()
  if (!me || !product.value) return false
  return !!product.value.farmerId && product.value.farmerId !== me.id
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await getProduct(route.params.id)
    if (!data) {
      throw new Error('商品不存在或已删除')
    }
    product.value = data
    images.value = Array.isArray(data.images) ? data.images : []
    activeImg.value = images.value[0] || ''
  } catch (e) {
    product.value = null
    error.value = e.message || '商品加载失败'
  } finally {
    loading.value = false
  }
}

function goBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push('/')
  }
}

function onQty(event) {
  const n = parseInt(event.target.value, 10)
  const max = product.value ? product.value.stock : 1
  if (!n || n < 1) {
    qty.value = 1
    toast('采购数量至少为 1', 'warn')
  } else if (n > max) {
    qty.value = max
    toast('库存仅剩 ' + max + ' ' + product.value.unit, 'warn')
  } else {
    qty.value = n
  }
  event.target.value = qty.value
}

async function addToCart() {
  if (!product.value || adding.value) return
  adding.value = true
  try {
    await addCartItem(product.value.id, qty.value)
    toast('已加入购物车', 'success')
    qty.value = 1
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    adding.value = false
  }
}

/**
 * 联系农户：打开右下角悬浮聊天窗，并把当前商品作为咨询上下文带过去，
 * 这样农户一进来就知道买家在问哪件货
 */
function goFarmer() {
  if (!product.value || !product.value.farmerId) return
  router.push('/u/' + product.value.farmerId)
}

function contactFarmer() {
  const me = getUser()
  if (!me) {
    toast('请先登录再联系农户', 'warn')
    router.push('/login')
    return
  }
  if (!product.value || !product.value.farmerId) return
  openChat(
    { id: product.value.farmerId, name: product.value.farmerName, roleText: '农户' },
    {
      id: product.value.id,
      name: product.value.name,
      price: product.value.price,
      unit: product.value.unit
    }
  )
}

onMounted(load)
</script>

<style scoped>
.detail {
  padding-top: 22px;
}

.back {
  padding: 6px 0;
  font-size: 13px;
  color: var(--ink2);
  background: none;
  border: none;
  cursor: pointer;
  transition: color 0.16s;
}

.back:hover {
  color: var(--accent);
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
  margin-top: 12px;
  align-items: start;
}

/* 图片 */
.media-main {
  position: relative;
  height: 320px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-sm);
  overflow: hidden;
}

.media-main img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.media-mark {
  font-size: 84px;
  font-weight: 700;
  opacity: 0.3;
  user-select: none;
}

.media-thumbs {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}

.thumb {
  width: 64px;
  height: 64px;
  padding: 0;
  overflow: hidden;
  background: var(--surface2);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.thumb.on {
  border-color: var(--accent);
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* 右侧信息 */
.info {
  padding: 4px 2px;
}

.info-hd {
  display: flex;
  align-items: center;
  gap: 8px;
}

.chip {
  padding: 2px 9px;
  font-size: 11px;
  color: var(--accent3);
  background: #EAF3EC;
  border-radius: 3px;
}

.stock {
  font-size: 12px;
  color: var(--ink3);
}

.stock.out {
  color: var(--accent);
}

.name {
  margin-top: 10px;
  font-size: 24px;
  font-weight: 700;
  line-height: 1.35;
}

.price-row {
  display: flex;
  align-items: baseline;
  gap: 6px;
  flex-wrap: wrap;
  margin-top: 14px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border);
}

.price {
  font-size: 30px;
  font-weight: 700;
  color: var(--accent);
}

.unit {
  font-size: 13px;
  color: var(--ink3);
}

.calc {
  margin-left: 6px;
  font-size: 12px;
  color: var(--accent2);
}

.farmer-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 12px;
  margin-top: 14px;
  background: #FFF8F3;
  border: 1px solid #F3DCCB;
  border-radius: var(--radius-sm);
}

.avatar {
  flex: none;
  width: 34px;
  height: 34px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
  color: #fff;
  background: var(--accent2);
  border-radius: 50%;
}

.farmer-main {
  min-width: 0;
}

.farmer-name {
  font-size: 13px;
  font-weight: 700;
}

.farmer-link {
  margin-left: 6px;
  font-size: 11px;
  font-weight: 400;
  color: var(--accent);
  cursor: pointer;
}

.farmer-link:hover {
  text-decoration: underline;
}

.farmer-sub {
  margin-top: 2px;
  font-size: 11px;
  color: var(--ink3);
}

.farmer-tag {
  margin-left: auto;
  padding: 2px 8px;
  font-size: 10px;
  color: var(--accent3);
  background: #EAF3EC;
  border-radius: 3px;
  white-space: nowrap;
}

.meta-list {
  list-style: none;
  margin-top: 16px;
}

.meta-list li {
  display: flex;
  gap: 12px;
  padding: 7px 0;
  font-size: 12px;
  border-bottom: 1px dashed var(--border);
}

.meta-list li:last-child {
  border-bottom: none;
}

.meta-list .k {
  flex: none;
  width: 64px;
  color: var(--ink3);
}

.meta-list .v {
  color: var(--ink2);
  word-break: break-all;
}

.buy-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 16px;
}

.buy-label {
  font-size: 12px;
  color: var(--ink3);
}

.stepper {
  display: flex;
  align-items: center;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  overflow: hidden;
}

.stepper button {
  width: 30px;
  height: 32px;
  font-size: 14px;
  color: var(--ink2);
  background: var(--surface2);
  border: none;
  cursor: pointer;
}

.stepper button:hover:not(:disabled) {
  background: #E4DFD2;
  color: var(--accent);
}

.stepper button:disabled {
  color: #C4BDAE;
  cursor: not-allowed;
}

.qty {
  width: 54px;
  height: 32px;
  font-size: 13px;
  text-align: center;
  color: var(--ink);
  background: var(--surface);
  border: none;
  border-left: 1px solid var(--border);
  border-right: 1px solid var(--border);
}

.buy-unit {
  font-size: 12px;
  color: var(--accent2);
}

.actions {
  display: flex;
  gap: 10px;
  margin-top: 18px;
}

.actions .btn {
  flex: 1;
}

/* 联系农户：描边按钮，不和「加入购物车」抢视觉重心 */
.btn-chat {
  background: #FFF4EF;
  border: 1.5px solid var(--accent);
  color: var(--accent);
}

.btn-chat:hover {
  background: var(--accent);
  color: #fff;
}

.link {
  color: var(--accent);
  cursor: pointer;
}

.link:hover {
  text-decoration: underline;
}

.tip {
  margin-top: 10px;
  font-size: 11px;
  color: var(--ink3);
}

/* 描述 */
.desc {
  margin-top: 18px;
}

.desc-text {
  margin-top: 10px;
  font-size: 13px;
  line-height: 1.9;
  color: var(--ink2);
  white-space: pre-wrap;
}

.retry {
  display: block;
  padding: 7px 18px;
  margin: 0 auto 2px;
  font-size: 12px;
  color: var(--accent);
  background: #FFF4EF;
  border: 1px solid #F3D6C7;
  border-radius: var(--radius-sm);
  cursor: pointer;
}

@media (max-width: 900px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }

  .media-main {
    height: 240px;
  }

  .name {
    font-size: 20px;
  }
}
</style>
