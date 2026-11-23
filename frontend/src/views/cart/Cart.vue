<template>
  <div class="cart-page">
    <header class="page-hd">
      <div>
        <h1 class="page-title">购物车</h1>
        <p class="page-sub">
          <template v-if="loading">正在加载…</template>
          <template v-else-if="cart.kinds">
            共 {{ cart.kinds }} 种商品，合计 {{ cart.totalCount }} 件
            <template v-if="selectedCount">（已选 {{ selectedItems.length }} 种 {{ selectedCount }} 件）</template>
          </template>
          <template v-else>还没有挑选商品</template>
        </p>
      </div>
      <button class="link-btn" @click="goHall">继续挑货 →</button>
    </header>

    <div v-if="loading" class="widget">
      <p class="empty">正在加载购物车…</p>
    </div>

    <div v-else-if="error" class="widget">
      <p class="empty">{{ error }}</p>
      <button class="retry" @click="load()">重新加载</button>
    </div>

    <div v-else-if="!cart.items.length" class="widget empty-box">
      <p class="empty">购物车是空的，去货源大厅挑点当季农产品吧</p>
      <button class="btn btn-primary" @click="goHall">去逛货源大厅</button>
    </div>

    <template v-else>
      <div class="cart-body">
        <div class="cart-list">
          <!-- 勾选条：决定这一单结算哪几件 -->
          <div class="sel-bar">
            <button class="check" :class="{ on: allChecked }" role="checkbox" :aria-checked="allChecked" @click="toggleAll">
              <span class="check-mark">✓</span>
            </button>
            <span class="sel-all-text" @click="toggleAll">
              全选<template v-if="validItems.length">（{{ validItems.length }} 种可选）</template>
            </span>
            <span class="sel-info">
              已选 <b class="mono">{{ selectedItems.length }}</b> 种 ·
              <b class="mono">{{ selectedCount }}</b> 件
            </span>
            <button v-if="selectedIds.length" class="text-btn sel-clear" @click="clearSelection">取消选择</button>
          </div>

          <article
            v-for="it in cart.items"
            :key="it.id"
            class="cart-item"
            :class="{ invalid: !it.valid, picked: isPicked(it) }"
          >
            <button
              class="check item-check"
              :class="{ on: isPicked(it) }"
              role="checkbox"
              :aria-checked="isPicked(it)"
              :disabled="!it.valid"
              :title="it.valid ? '勾选后可参与结算' : (it.invalidReason || '该商品暂不可结算')"
              @click="toggleItem(it)"
            >
              <span class="check-mark">✓</span>
            </button>

            <div class="cover" :style="coverStyle(it.category)">
              <img v-if="it.cover" :src="it.cover" alt="" @error="$event.target.remove()" />
              <span v-else class="mark">{{ categoryMark(it.category) }}</span>
            </div>

            <div class="main">
              <div class="row1">
                <span class="name" @click="openProduct(it)">{{ it.name }}</span>
                <span v-if="!it.valid" class="tag bad">{{ it.invalidReason }}</span>
                <span v-else-if="it.priceChanged" class="tag warn">价格有变动</span>
              </div>
              <div class="meta">
                {{ it.farmerName || '农户' }} · {{ it.category }} · 单位 {{ it.unit }}
              </div>
              <div class="meta2">
                <span class="mono unit-price">¥{{ money(it.unitPrice) }}/{{ it.unit }}</span>
                <span v-if="it.priceChanged" class="price-now">现价 ¥{{ money(it.price) }}</span>
                <span v-else class="stock">库存 {{ it.stock }} {{ it.unit }}</span>
              </div>
            </div>

            <div class="ops">
              <div class="stepper">
                <button
                  :disabled="!it.valid || it.count <= 1 || busy === it.id"
                  @click="changeCount(it, it.count - 1)"
                >
                  −
                </button>
                <input
                  class="count mono"
                  :value="it.count"
                  :disabled="!it.valid || busy === it.id"
                  @change="onInput(it, $event)"
                />
                <button
                  :disabled="!it.valid || it.count >= it.stock || busy === it.id"
                  @click="changeCount(it, it.count + 1)"
                >
                  +
                </button>
              </div>

              <div class="subtotal mono">¥{{ money(it.subtotal) }}</div>

              <button class="del" @click="removeItem(it)">移除</button>
            </div>
          </article>
        </div>

        <aside class="summary">
          <div class="sum-title">结算信息</div>

          <div class="sum-row">
            <span class="sum-k">已选商品</span>
            <span class="sum-v mono">{{ selectedItems.length }} 种</span>
          </div>
          <div class="sum-row">
            <span class="sum-k">商品件数</span>
            <span class="sum-v mono">{{ selectedCount }} 件</span>
          </div>
          <div class="sum-row">
            <span class="sum-k">运费</span>
            <span class="sum-v muted">到货另议</span>
          </div>

          <div class="sum-line"></div>

          <div class="sum-row">
            <span class="sum-k">钱包余额</span>
            <span class="sum-v mono" :class="{ lack: walletBalance < selectedAmount }">
              ¥{{ money(walletBalance) }}
            </span>
          </div>

          <div class="sum-total">
            <span class="sum-label">合计</span>
            <span class="sum-amount mono">¥{{ money(selectedAmount) }}</span>
          </div>

          <button class="btn btn-primary checkout" :disabled="!selectedCount" @click="checkout">
            {{ selectedCount ? '去结算（' + selectedCount + ' 件）' : '请先勾选商品' }}
          </button>

          <!-- 统一按钮：下单后购物车保不保留 -->
          <div class="keep-row">
            <div class="keep-text">
              <div class="keep-k">下单后保留购物车</div>
              <div class="keep-hint">
                {{ keepCart ? '买完的商品留在购物车，方便下次再买' : '买完的商品自动移出购物车' }}
              </div>
            </div>
            <button
              class="switch"
              :class="{ on: keepCart }"
              role="switch"
              :aria-checked="keepCart"
              :aria-label="keepCart ? '下单后保留购物车：开' : '下单后保留购物车：关'"
              @click="toggleKeep"
            >
              <span class="knob"></span>
            </button>
          </div>

          <p v-if="cart.invalidCount" class="sum-note">
            {{ cart.invalidCount }} 件失效商品不计入合计
          </p>
          <button class="text-btn clear" @click="clearAll">清空购物车</button>
          <p v-if="walletBalance < selectedAmount" class="sum-tip">
            余额不足，可先
            <b class="tip-link" @click="router.push('/wallet')">去钱包充值</b>
            ；也可以先提交订单，到订单里再付款
          </p>
          <p v-else class="sum-tip">提交后按商品拆成多笔订单，在「我的订单」里付款</p>
        </aside>
      </div>
    </template>

    <!-- 结算弹窗：填收货信息，提交后按商品拆单 -->
    <div v-if="checkoutOpen" class="mask" @click.self="closeCheckout">
      <div class="dialog">
        <div class="dialog-head">
          <div>
            <h3>确认收货信息</h3>
            <p class="dialog-sub">
              结算 {{ selectedItems.length }} 种共 {{ selectedCount }} 件，会按商品拆成
              {{ selectedItems.length }} 笔订单
            </p>
          </div>
          <button class="dialog-x" @click="closeCheckout">✕</button>
        </div>

        <div class="form">
          <label class="field">
            <span class="k">收货人</span>
            <input v-model="form.receiverName" maxlength="20" placeholder="请填写收货人姓名" />
          </label>
          <label class="field">
            <span class="k">手机号</span>
            <input
              v-model="form.receiverPhone"
              maxlength="11"
              placeholder="11 位手机号，方便农户联系"
              @input="onPhoneInput"
            />
          </label>
          <label class="field">
            <span class="k">收货地址</span>
            <textarea
              v-model="form.address"
              rows="2"
              maxlength="200"
              placeholder="乡镇 / 街道 + 门牌号，写清楚方便发货"
            ></textarea>
          </label>
          <label class="field">
            <span class="k">备注</span>
            <input v-model="form.remark" maxlength="200" placeholder="选填，比如希望上午送到" />
          </label>
        </div>

        <div class="dialog-sum">
          <span>合计 {{ selectedCount }} 件</span>
          <span class="mono">¥{{ money(selectedAmount) }}</span>
        </div>

        <p class="pay-line">
          付款方式：钱包余额（提交订单后付款需输入支付密码）
          <span class="mono" :class="{ lack: walletBalance < selectedAmount }">
            （可用 ¥{{ money(walletBalance) }}）
          </span>
          <span v-if="walletBalance < selectedAmount" class="pay-warn">余额不足，可先去充值</span>
        </p>

        <p class="keep-line">
          {{ keepCart ? '下单后这 ' + selectedItems.length + ' 种商品仍保留在购物车' : '下单后这 ' + selectedItems.length + ' 种商品将从购物车移出' }}
          <b class="keep-link" @click="toggleKeep">（{{ keepCart ? '改为移出' : '改为保留' }}）</b>
        </p>

        <div class="dialog-foot">
          <button class="btn btn-ghost" @click="closeCheckout">再想想</button>
          <button class="btn btn-primary" :disabled="submitting" @click="submitOrder">
            {{ submitting ? '提交中…' : '提交订单' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { listCart, updateCartCount, removeCartItem, clearCart } from '../../api/cart'
import { createOrder } from '../../api/order'
import { getWallet } from '../../api/wallet'
import { toast } from '../../utils/toast'

const router = useRouter()

const cart = reactive({ items: [], totalCount: 0, totalAmount: 0, kinds: 0, invalidCount: 0 })

/** 钱包余额，结算栏提示用；读不到就按 0 处理，不阻塞下单 */
const walletBalance = ref(0)

async function loadWallet() {
  try {
    const data = await getWallet()
    walletBalance.value = Number(data.balance || 0)
  } catch (e) {
    walletBalance.value = 0
  }
}
const loading = ref(true)
const error = ref('')
const busy = ref('')

/** 结算弹窗 */
const checkoutOpen = ref(false)
const submitting = ref(false)
const form = reactive({ receiverName: '', receiverPhone: '', address: '', remark: '' })

/** 勾选结算：只对勾上的商品下单，其余留在购物车 */
const selectedIds = ref([])
let selectionInit = false

const validItems = computed(() => cart.items.filter((it) => it.valid))
const selectedItems = computed(() =>
  validItems.value.filter((it) => selectedIds.value.includes(it.id))
)
const selectedCount = computed(() =>
  selectedItems.value.reduce((sum, it) => sum + Number(it.count || 0), 0)
)
const selectedAmount = computed(() =>
  selectedItems.value.reduce((sum, it) => sum + Number(it.subtotal || 0), 0)
)
const allChecked = computed(
  () => validItems.value.length > 0 && selectedItems.value.length === validItems.value.length
)

/** 下单后是否保留购物车，记在本地，下次进来自动沿用 */
const KEEP_KEY = 'rxt_cart_keep'
const keepCart = ref(readKeep())

function readKeep() {
  try {
    return localStorage.getItem(KEEP_KEY) === '1'
  } catch (e) {
    return false
  }
}

function toggleKeep() {
  keepCart.value = !keepCart.value
  try {
    localStorage.setItem(KEEP_KEY, keepCart.value ? '1' : '0')
  } catch (e) {
    /* 隐私模式下写不了，按当前内存状态用 */
  }
}

function isPicked(item) {
  return selectedIds.value.includes(item.id)
}

function toggleItem(item) {
  if (!item.valid) return
  if (isPicked(item)) {
    selectedIds.value = selectedIds.value.filter((id) => id !== item.id)
  } else {
    selectedIds.value = [...selectedIds.value, item.id]
  }
}

function toggleAll() {
  if (allChecked.value) {
    selectedIds.value = []
  } else {
    selectedIds.value = validItems.value.map((it) => it.id)
  }
}

function clearSelection() {
  selectedIds.value = []
}

/** 列表刷新后同步勾选：首次默认全选，之后只保留还存在且仍有效的那些 */
function syncSelection() {
  const validIds = validItems.value.map((it) => it.id)
  selectedIds.value = selectionInit
    ? selectedIds.value.filter((id) => validIds.includes(id))
    : validIds
  selectionInit = true
}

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

async function load(silent = false) {
  if (!silent) {
    loading.value = true
  }
  error.value = ''
  try {
    const data = await listCart()
    cart.items = data.items || []
    cart.totalCount = data.totalCount || 0
    cart.totalAmount = data.totalAmount || 0
    cart.kinds = data.kinds || 0
    cart.invalidCount = data.invalidCount || 0
    syncSelection()
  } catch (e) {
    error.value = e.message || '购物车加载失败'
  } finally {
    if (!silent) {
      loading.value = false
    }
  }
}

async function changeCount(item, count) {
  if (!item.valid || busy.value) return
  if (count < 1) {
    toast('数量至少为 1', 'warn')
    return
  }
  if (count > item.stock) {
    toast('库存仅剩 ' + item.stock + ' ' + item.unit, 'warn')
    return
  }
  busy.value = item.id
  try {
    await updateCartCount(item.id, count)
    await load(true)
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    busy.value = ''
  }
}

function onInput(item, event) {
  const raw = event.target.value
  const n = parseInt(raw, 10)
  if (!n || n < 1) {
    event.target.value = item.count
    toast('请输入大于 0 的整数', 'warn')
    return
  }
  if (n === item.count) {
    event.target.value = item.count
    return
  }
  changeCount(item, Math.min(n, item.stock))
}

async function removeItem(item) {
  if (!window.confirm('确定把「' + item.name + '」移出购物车？')) return
  try {
    await removeCartItem(item.id)
    toast('已移出购物车', 'success')
    await load(true)
  } catch (e) {
    toast(e.message, 'error')
  }
}

async function clearAll() {
  if (!window.confirm('确定清空购物车？该操作不可撤销')) return
  try {
    await clearCart()
    toast('已清空购物车', 'success')
    await load(true)
  } catch (e) {
    toast(e.message, 'error')
  }
}

function openProduct(item) {
  router.push('/product/' + item.productId)
}

function goHall() {
  router.push('/')
}

function checkout() {
  if (!selectedItems.value.length) {
    toast('请先勾选要结算的商品', 'warn')
    return
  }
  // 每次打开都是空白表单，不保留上一次填写的内容
  form.receiverName = ''
  form.receiverPhone = ''
  form.address = ''
  form.remark = ''
  checkoutOpen.value = true
}

function closeCheckout() {
  checkoutOpen.value = false
}

function onPhoneInput(event) {
  const digits = event.target.value.replace(/\D/g, '').slice(0, 11)
  form.receiverPhone = digits
  event.target.value = digits
}

async function submitOrder() {
  if (submitting.value) return

  const name = form.receiverName.trim()
  if (!name) {
    toast('请填写收货人', 'warn')
    return
  }
  if (!/^\d{11}$/.test(form.receiverPhone)) {
    toast('请填写 11 位手机号', 'warn')
    return
  }
  const address = form.address.trim()
  if (address.length < 5) {
    toast('收货地址太短，请写到门牌号', 'warn')
    return
  }

  submitting.value = true
  try {
    const data = await createOrder({
      items: selectedItems.value.map((it) => ({
        productId: it.productId,
        count: it.count,
        cartId: it.id
      })),
      receiverName: name,
      receiverPhone: form.receiverPhone,
      address,
      remark: form.remark.trim(),
      // 开着「保留购物车」就告诉后端别删已下单的行
      keepCart: keepCart.value
    })

    checkoutOpen.value = false
    toast(
      '已生成 ' + data.count + ' 笔订单' + (keepCart.value ? '，商品已保留在购物车' : '') + '，去付款吧',
      'success'
    )
    if (keepCart.value) {
      await load(true)
    }
    router.push('/orders')
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  // 旧版本会把收货信息存在本地，这里把历史遗留清掉，之后也不再写入
  try {
    localStorage.removeItem('rxt_receiver')
  } catch (e) {
    /* 隐私模式下读不了本地存储，不影响页面 */
  }
  load()
  loadWallet()
})
</script>

<style scoped>
.page-hd {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  padding: 22px 0 14px;
}

.page-title {
  font-size: 20px;
  font-weight: 700;
}

.page-sub {
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink3);
}

.link-btn {
  padding: 4px 0;
  font-size: 12px;
  color: var(--accent);
  background: none;
  border: none;
  cursor: pointer;
}

.empty-box {
  text-align: center;
}

.empty-box .btn {
  margin-bottom: 6px;
}

/* 主体：左边商品列表，右边结算栏 */
.cart-body {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 288px;
  gap: 16px;
  align-items: start;
}

.cart-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
}

/* 勾选条 */
.sel-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 14px;
  background: var(--surface2);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
}

.sel-all-text {
  font-size: 12.5px;
  color: var(--ink2);
  cursor: pointer;
}

.sel-info {
  margin-left: auto;
  font-size: 12px;
  color: var(--ink3);
}

.sel-info b {
  color: var(--accent);
}

.sel-clear {
  font-size: 11.5px;
}

/* 勾选框 */
.check {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  padding: 0;
  background: var(--surface);
  border: 1.5px solid #CFC6B4;
  border-radius: 4px;
  cursor: pointer;
  transition: background 0.15s, border-color 0.15s;
}

.check-mark {
  font-size: 11px;
  line-height: 1;
  color: #fff;
  opacity: 0;
  transition: opacity 0.15s;
}

.check.on {
  background: var(--accent);
  border-color: var(--accent);
}

.check.on .check-mark {
  opacity: 1;
}

.check:hover:not(:disabled) {
  border-color: var(--accent);
}

.check:disabled {
  background: #F1EDE3;
  border-color: #DED7C7;
  cursor: not-allowed;
}

.cart-item {
  display: grid;
  grid-template-columns: 18px 76px minmax(0, 1fr) auto;
  gap: 12px;
  align-items: center;
  padding: 12px 14px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  transition: border-color 0.18s, box-shadow 0.18s;
}

.cart-item.picked {
  border-color: #E3B79C;
}

.cart-item:hover {
  border-color: #C9C0AC;
}

.cart-item.invalid {
  background: #FAF7F0;
  opacity: 0.78;
}

.cover {
  position: relative;
  width: 76px;
  height: 76px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-sm);
  overflow: hidden;
}

.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.mark {
  font-size: 26px;
  font-weight: 700;
  opacity: 0.35;
}

.main {
  min-width: 0;
}

.row1 {
  display: flex;
  align-items: center;
  gap: 8px;
}

.name {
  font-size: 14px;
  font-weight: 700;
  cursor: pointer;
}

.name:hover {
  color: var(--accent);
}

.tag {
  padding: 1px 7px;
  font-size: 10px;
  border-radius: 3px;
  white-space: nowrap;
}

.tag.bad {
  color: var(--ink3);
  background: #ECE7DA;
}

.tag.warn {
  color: var(--accent);
  background: #FFF1EA;
}

.meta {
  margin-top: 4px;
  font-size: 11px;
  color: var(--ink3);
}

.meta2 {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 6px;
  font-size: 12px;
}

.unit-price {
  color: var(--ink2);
}

.price-now {
  color: var(--accent);
}

.stock {
  color: var(--ink3);
}

/* 操作区 */
.ops {
  display: flex;
  align-items: center;
  gap: 16px;
}

.stepper {
  display: flex;
  align-items: center;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  overflow: hidden;
}

.stepper button {
  width: 28px;
  height: 30px;
  font-size: 14px;
  color: var(--ink2);
  background: var(--surface2);
  border: none;
  cursor: pointer;
  transition: background 0.16s;
}

.stepper button:hover:not(:disabled) {
  background: #E4DFD2;
  color: var(--accent);
}

.stepper button:disabled {
  color: #C4BDAE;
  cursor: not-allowed;
}

.count {
  width: 48px;
  height: 30px;
  font-size: 13px;
  text-align: center;
  background: var(--surface);
  border: none;
  border-left: 1px solid var(--border);
  border-right: 1px solid var(--border);
  color: var(--ink);
}

.count:disabled {
  color: var(--ink3);
}

.subtotal {
  min-width: 82px;
  font-size: 15px;
  font-weight: 700;
  text-align: right;
  color: var(--accent);
}

.del {
  padding: 4px 0;
  font-size: 12px;
  color: var(--ink3);
  background: none;
  border: none;
  cursor: pointer;
}

.del:hover {
  color: var(--accent);
}

/* 右侧结算栏 */
.summary {
  position: sticky;
  top: 72px;
  padding: 16px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow);
}

.sum-title {
  padding-bottom: 10px;
  margin-bottom: 4px;
  font-size: 14px;
  font-weight: 700;
  border-bottom: 1px solid var(--border);
}

.sum-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 8px 0;
  font-size: 12px;
}

.sum-k {
  color: var(--ink3);
}

.sum-v {
  color: var(--ink2);
}

.sum-v.muted {
  color: #A9A191;
}

.sum-line {
  height: 1px;
  margin: 8px 0 12px;
  background: var(--border);
}

.sum-total {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
}

.sum-label {
  font-size: 12px;
  color: var(--ink3);
}

.sum-amount {
  font-size: 24px;
  font-weight: 700;
  color: var(--accent);
}

.checkout {
  width: 100%;
  height: 42px;
  margin-top: 12px;
}

/* 下单后是否保留购物车 */
.keep-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  margin-top: 10px;
  background: var(--surface2);
  border-radius: var(--radius-sm);
}

.keep-text {
  flex: 1;
  min-width: 0;
}

.keep-k {
  font-size: 12px;
  font-weight: 700;
  color: var(--ink2);
}

.keep-hint {
  margin-top: 2px;
  font-size: 10.5px;
  line-height: 1.5;
  color: var(--ink3);
}

.switch {
  position: relative;
  flex: none;
  width: 38px;
  height: 21px;
  padding: 0;
  background: #D8D2C9;
  border: none;
  border-radius: 11px;
  cursor: pointer;
  transition: background 0.2s;
}

.switch.on {
  background: var(--accent);
}

.knob {
  position: absolute;
  top: 3px;
  left: 3px;
  width: 15px;
  height: 15px;
  background: #fff;
  border-radius: 50%;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.2);
  transition: transform 0.2s;
}

.switch.on .knob {
  transform: translateX(17px);
}

.keep-line {
  margin-top: 8px;
  font-size: 11.5px;
  color: var(--ink3);
}

.keep-link {
  margin-left: 6px;
  color: var(--accent);
  cursor: pointer;
}

.keep-link:hover {
  text-decoration: underline;
}

.sum-note {
  margin-top: 10px;
  font-size: 11px;
  line-height: 1.5;
  color: var(--accent);
}

.text-btn {
  padding: 0;
  font-size: 12px;
  color: var(--ink3);
  background: none;
  border: none;
  cursor: pointer;
}

.text-btn:hover {
  color: var(--accent);
}

.clear {
  display: block;
  margin: 12px auto 0;
}

.sum-tip {
  margin-top: 10px;
  padding-top: 10px;
  font-size: 11px;
  line-height: 1.6;
  color: var(--ink3);
  border-top: 1px dashed var(--border);
}

.tip-link {
  color: var(--accent);
  cursor: pointer;
}

.tip-link:hover {
  text-decoration: underline;
}

.lack {
  color: #A32D2D !important;
}

.pay-line {
  margin-top: 10px;
  font-size: 12px;
  color: var(--ink2);
}

.pay-warn {
  margin-left: 6px;
  color: #A32D2D;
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

@media (max-width: 880px) {
  .cart-body {
    grid-template-columns: 1fr;
  }

  .summary {
    position: static;
  }
}

@media (max-width: 720px) {
  .cart-item {
    grid-template-columns: 18px 64px minmax(0, 1fr);
  }

  .cover {
    width: 64px;
    height: 64px;
  }

  .ops {
    grid-column: 2 / -1;
    justify-content: space-between;
  }

  .sel-bar {
    flex-wrap: wrap;
    row-gap: 6px;
  }

  .sel-info {
    margin-left: 0;
  }
}

/* 结算弹窗 */
.mask {
  position: fixed;
  inset: 0;
  z-index: 60;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: rgba(26, 23, 18, 0.45);
}

.dialog {
  width: 100%;
  max-width: 460px;
  max-height: 88vh;
  overflow-y: auto;
  padding: 22px;
  background: var(--surface);
  border-radius: 14px;
  box-shadow: var(--shadow-lg);
}

.dialog-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.dialog h3 {
  font-size: 16px;
  font-weight: 700;
}

.dialog-sub {
  margin-top: 5px;
  font-size: 11.5px;
  color: var(--ink3);
}

.dialog-x {
  width: 24px;
  height: 24px;
  font-size: 12px;
  color: var(--ink3);
  background: transparent;
  border: none;
  border-radius: 5px;
  cursor: pointer;
}

.dialog-x:hover {
  color: var(--accent);
  background: #FFF4EF;
}

.form {
  display: flex;
  flex-direction: column;
  gap: 11px;
  margin-top: 16px;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.field .k {
  font-size: 11.5px;
  color: var(--ink3);
}

.field input,
.field textarea {
  padding: 8px 10px;
  font-size: 12.5px;
  background: #F7F4ED;
  border: 1.5px solid transparent;
  border-radius: var(--radius-sm);
  outline: none;
  resize: none;
}

.field input:focus,
.field textarea:focus {
  background: #fff;
  border-color: var(--accent);
}

.dialog-sum {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  margin-top: 14px;
  font-size: 12px;
  color: var(--ink2);
  background: #FBF8F1;
  border-radius: var(--radius-sm);
}

.dialog-sum .mono {
  font-size: 15px;
  font-weight: 700;
  color: var(--accent);
}

.dialog-foot {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 16px;
}
</style>
