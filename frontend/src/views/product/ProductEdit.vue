<template>
  <div class="page">
    <header class="page-hd">
      <div>
        <h1 class="page-title">{{ isEdit ? '编辑货源' : '发布货源' }}</h1>
        <p class="page-sub">
          {{
            isEdit
              ? '修改后会重新提交平台审核，审核期间不在货源大厅展示'
              : '填写商品信息，提交后由平台审核，通过即上架货源大厅'
          }}
        </p>
      </div>
      <button class="back-btn" @click="goBack">返回我的货源</button>
    </header>

    <div class="edit-grid">
      <!-- 左：表单 -->
      <div class="form-card">
        <div class="form-row">
          <div class="row-head">
            <label>商品名称 <i>*</i></label>
            <span class="counter">{{ form.name.length }}/30</span>
          </div>
          <input v-model="form.name" type="text" maxlength="30" placeholder="如：赣南脐橙" />
        </div>

        <div class="form-row">
          <label>品类 <i>*</i></label>
          <div class="cat-row">
            <span
              v-for="c in CATEGORIES"
              :key="c"
              class="cat-chip"
              :class="{ active: form.category === c }"
              @click="form.category = c"
            >
              {{ c }}
            </span>
          </div>
          <p class="hint">选定品类后，单价单位会按该品类的常用单位排序</p>
        </div>

        <div class="form-row">
          <label>单价与计价单位 <i>*</i></label>
          <div class="input-group">
            <span class="side">¥</span>
            <input v-model.number="form.price" type="number" min="0" step="0.01" placeholder="0.00" />
            <select v-model="form.unit" class="unit-sel">
              <option v-for="u in unitOptions" :key="u" :value="u">{{ u }}</option>
              <option :value="CUSTOM">其他</option>
            </select>
          </div>
          <div v-if="isCustomUnit" class="custom-row">
            <input v-model="form.customUnit" type="text" maxlength="4" placeholder="填写单位，如：担" />
            <span class="hint inline">最多 4 个字</span>
          </div>
          <p class="hint">买家看到的是「¥{{ priceText }}/{{ realUnit }}」，多少钱买多少{{ realUnit }}一目了然</p>
        </div>

        <div class="form-row">
          <label>库存 <i>*</i></label>
          <div class="input-group">
            <input v-model.number="form.stock" type="number" min="1" step="1" placeholder="0" />
            <span class="side fixed">{{ realUnit }}</span>
          </div>
          <p class="hint">库存单位与单价单位同一个，不用重复填写</p>
        </div>

        <div class="form-row">
          <div class="row-head">
            <label>商品图片 <i>*</i></label>
            <span class="counter">{{ images.length }}/2</span>
          </div>
          <div class="img-row">
            <div v-for="(img, i) in images" :key="img.url" class="img-slot filled">
              <img :src="img.url" :alt="'图片' + (i + 1)" />
              <span v-if="i === 0" class="cover-tag">封面</span>
              <span class="img-del" title="删除" @click="removeImage(i)">×</span>
              <span v-if="i > 0" class="img-cover-btn" @click="setCover(i)">设为封面</span>
            </div>
            <div v-if="images.length < MAX_IMAGES" class="img-slot add" @click="pickFile">
              <span class="plus">+</span>
              <span class="add-text">{{ uploading ? '上传中…' : '添加图片' }}</span>
            </div>
          </div>
          <input ref="fileInput" type="file" accept="image/jpeg,image/png" hidden @change="onFileChange" />
          <p class="hint">
            第一张为封面，第二张可展示包装或产地。选好图后会弹出裁剪框，拖动方框可决定列表里显示哪一部分。
          </p>
          <p class="hint">图片要求：800 像素以上，单张不超过 5MB，支持 jpg / png</p>
        </div>

        <div class="form-row">
          <div class="row-head">
            <label>商品描述</label>
            <span class="counter">{{ form.detail.length }}/500</span>
          </div>
          <textarea
            v-model="form.detail"
            rows="4"
            maxlength="500"
            placeholder="产地、品种、采摘时间、包装方式等"
          ></textarea>
        </div>

        <div class="form-actions">
          <button class="ghost-btn" @click="goBack">取消</button>
          <button class="primary-btn" :disabled="submitting" @click="submit">
            {{ submitting ? '提交中…' : '提交审核' }}
          </button>
        </div>
      </div>

      <!-- 右：买家视角预览 -->
      <aside class="preview-col">
        <div class="preview-title">买家在货源大厅看到的卡片</div>

        <article class="goods-card">
          <div class="goods-cover" :style="images.length ? null : coverStyle">
            <img v-if="images.length" :src="images[0].url" class="cover-img" alt="封面预览" />
            <span v-else class="goods-mark">{{ mark }}</span>
            <span class="goods-new">新上架</span>
          </div>
          <div class="goods-body">
            <div class="goods-name">{{ form.name.trim() || '商品名称' }}</div>
            <div class="goods-meta">{{ form.category || '未选品类' }} · 刚刚上架</div>
            <div class="goods-calc">{{ calc }}</div>
            <div class="goods-foot">
              <span class="goods-price mono">¥{{ priceText }}<small>/{{ realUnit }}</small></span>
              <span class="goods-stock">余 {{ form.stock || 0 }} {{ realUnit }}</span>
            </div>
          </div>
        </article>

        <ul class="rule-list">
          <li>单价和库存共用同一个单位</li>
          <li>发布后不可修改单位，只能下架重发</li>
          <li>审核通过后才会出现在货源大厅</li>
        </ul>
      </aside>
    </div>

    <ImageCropper
      :file="cropFile"
      @confirm="onCropped"
      @cancel="cropFile = null"
      @error="onCropError"
    />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ImageCropper from '../../components/ImageCropper.vue'
import { toast } from '../../utils/toast'
import { CATEGORIES, unitsFor, calcText } from '../../config/unit'
import { uploadImage, deleteImage } from '../../api/upload'
import { publishProduct, getProduct, updateProduct } from '../../api/product'

const route = useRoute()
const router = useRouter()

/** 带 id 进来就是编辑，否则是新建 */
const editId = computed(() => route.params.id || '')
const isEdit = computed(() => !!editId.value)

/** 编辑时带出来的原图，离开页面不能删（删了数据库里还引用着） */
const existingUrls = new Set()
const loadingProduct = ref(false)

async function loadProduct() {
  loadingProduct.value = true
  try {
    const data = await getProduct(editId.value)
    form.name = data.name || ''
    form.category = data.category || ''
    form.price = data.price === null || data.price === undefined ? null : Number(data.price)
    form.stock = data.stock === null || data.stock === undefined ? null : Number(data.stock)
    form.detail = data.detail || ''

    const units = unitsFor(data.category)
    if (units.includes(data.unit)) {
      form.unit = data.unit
    } else {
      form.unit = CUSTOM
      form.customUnit = data.unit || ''
    }

    images.value = (data.images || []).map((url) => {
      existingUrls.add(url)
      return { url }
    })
  } catch (e) {
    toast(e.message, 'warn')
    router.push('/my-products')
  } finally {
    loadingProduct.value = false
  }
}

onMounted(() => {
  if (isEdit.value) loadProduct()
})

const CUSTOM = '__custom__'

const form = reactive({
  name: '',
  category: '',
  price: null,
  unit: '斤',
  customUnit: '',
  stock: null,
  detail: ''
})

const unitOptions = computed(() => unitsFor(form.category))
const isCustomUnit = computed(() => form.unit === CUSTOM)
const realUnit = computed(() => (isCustomUnit.value ? form.customUnit.trim() || '单位' : form.unit))

const priceText = computed(() => {
  const p = Number(form.price)
  return p > 0 ? p.toFixed(2) : '0.00'
})

const calc = computed(() => calcText(form.price, realUnit.value) || '填好单价后自动换算')

/* ---------------- 商品图片：最多 2 张，第 1 张为封面 ---------------- */
const MAX_IMAGES = 2
const MAX_IMAGE_SIZE = 5 * 1024 * 1024

const images = ref([])
const uploading = ref(false)
const fileInput = ref(null)
/** 等待裁剪的原始文件，非空时弹出裁剪框 */
const cropFile = ref(null)

function pickFile() {
  if (uploading.value || cropFile.value || images.value.length >= MAX_IMAGES) return
  if (fileInput.value) fileInput.value.click()
}

/** 选好图先不传，交给裁剪弹窗决定显示哪一部分 */
function onFileChange(e) {
  const file = e.target.files && e.target.files[0]
  e.target.value = ''
  if (!file) return

  if (images.value.length >= MAX_IMAGES) {
    toast('最多上传 ' + MAX_IMAGES + ' 张图片', 'warn')
    return
  }
  if (!/^image\/(jpeg|png)$/.test(file.type)) {
    toast('只支持 jpg、png 格式的图片', 'warn')
    return
  }
  if (file.size > MAX_IMAGE_SIZE) {
    toast('图片不能超过 5MB，请先压缩或换一张', 'warn')
    return
  }

  cropFile.value = file
}

function onCropError(msg) {
  toast(msg, 'warn')
}

/** 裁剪完成，拿到裁剪后的 jpg 再上传 */
async function onCropped(file) {
  cropFile.value = null
  uploading.value = true
  try {
    const data = await uploadImage(file)
    images.value.push({ url: data.url, size: data.size })
    toast(images.value.length === 1 ? '封面已上传' : '附图已上传', 'success')
  } catch (err) {
    toast(err.message, 'warn')
  } finally {
    uploading.value = false
  }
}

function removeImage(index) {
  const img = images.value[index]
  if (!img) return
  images.value.splice(index, 1)
  // 编辑时带出来的原图先不删文件：保存时后端会按新列表清理，中途退出也不会丢图
  if (!existingUrls.has(img.url)) {
    deleteImage(img.url)
  }
}

function setCover(index) {
  if (index <= 0) return
  const first = images.value[0]
  images.value[0] = images.value[index]
  images.value[index] = first
  toast('已设为封面', 'success')
}

const CAT_STYLE = {
  粮食: { bg: 'linear-gradient(135deg,#F4EBD7,#E3D3AC)', ink: '#8A6A2F', mark: '粮' },
  蔬菜: { bg: 'linear-gradient(135deg,#E8F1E3,#CDE3C3)', ink: '#2D7A4F', mark: '蔬' },
  水果: { bg: 'linear-gradient(135deg,#FCE9DC,#F5CFB4)', ink: '#B8590C', mark: '果' },
  禽畜: { bg: 'linear-gradient(135deg,#F8EBDD,#EAD2BB)', ink: '#95602C', mark: '禽' },
  水产: { bg: 'linear-gradient(135deg,#E5EFF5,#C7DDE9)', ink: '#2D5D7A', mark: '水' }
}

const current = computed(() => CAT_STYLE[form.category] || { bg: '#F2EEE4', ink: '#8A8578', mark: '货' })
const coverStyle = computed(() => ({ background: current.value.bg, color: current.value.ink }))
const mark = computed(() => current.value.mark)

function goBack() {
  router.push('/my-products')
}

function validate() {
  const name = form.name.trim()
  if (name.length < 2) return '商品名称至少 2 个字'
  if (name.length > 30) return '商品名称不超过 30 个字'
  if (!form.category) return '请选择商品品类'

  const price = Number(form.price)
  if (!price || price <= 0) return '请填写大于 0 的单价'
  if (price > 999999) return '单价超出范围'

  if (isCustomUnit.value) {
    const u = form.customUnit.trim()
    if (!u) return '请填写自定义单位'
    if (u.length > 4) return '自定义单位最多 4 个字'
  }

  const stock = Number(form.stock)
  if (!Number.isInteger(stock) || stock < 1) return '库存需为大于 0 的整数'

  if (images.value.length < 1) return '请至少上传 1 张商品图片'
  if (images.value.length > MAX_IMAGES) return '最多上传 2 张图片'
  if (cropFile.value) return '请先完成裁剪或取消'
  if (uploading.value) return '图片还在上传中，请稍候'

  if (form.detail.length > 500) return '商品描述不超过 500 字'
  return ''
}

const submitting = ref(false)
/** 提交成功后图片已入库，离开页面时不再清理 */
let submitted = false

async function submit() {
  if (submitting.value) return
  const err = validate()
  if (err) {
    toast(err, 'warn')
    return
  }

  submitting.value = true
  try {
    const payload = {
      name: form.name.trim(),
      category: form.category,
      price: Number(form.price),
      unit: realUnit.value,
      stock: Number(form.stock),
      detail: form.detail.trim(),
      images: images.value.map((i) => i.url)
    }
    if (isEdit.value) {
      await updateProduct(editId.value, payload)
      submitted = true
      toast('修改已提交，等待平台重新审核', 'success')
    } else {
      await publishProduct(payload)
      submitted = true
      toast('已提交，等待平台审核', 'success')
    }
    router.push('/my-products')
  } catch (e) {
    toast(e.message, 'warn')
  } finally {
    submitting.value = false
  }
}

/**
 * 离开页面时顺手清理已上传但没提交的图片
 * 这些图还没入库，不清理会一直留在磁盘上
 */
onBeforeUnmount(() => {
  if (submitted) return
  // 只清理本次新上传、还没入库的图；编辑时带出来的原图不能动
  images.value.forEach((img) => {
    if (!existingUrls.has(img.url)) deleteImage(img.url)
  })
})
</script>

<style scoped>
.page-hd {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  padding: 26px 0 0;
}

.page-title {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.page-sub {
  margin-top: 7px;
  font-size: 13px;
  color: var(--ink2);
}

.back-btn {
  flex: none;
  padding: 9px 16px;
  font-size: 13px;
  color: var(--ink2);
  background: transparent;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: all 0.16s;
}

.back-btn:hover {
  border-color: var(--accent);
  color: var(--accent);
}

.edit-grid {
  display: grid;
  grid-template-columns: 1fr 320px;
  gap: 20px;
  margin-top: 22px;
  align-items: start;
}

.form-card {
  padding: 22px 24px 18px;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
}

.form-row {
  margin-bottom: 20px;
}

.row-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

label {
  display: block;
  margin-bottom: 7px;
  font-size: 13px;
  font-weight: 700;
}

label i {
  font-style: normal;
  color: var(--accent);
}

.counter {
  font-size: 11px;
  color: var(--ink3);
}

input[type='text'],
input[type='number'],
textarea {
  width: 100%;
  padding: 9px 11px;
  font-family: inherit;
  font-size: 13px;
  color: var(--ink);
  background: #FDFBF6;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  outline: none;
  transition: border-color 0.16s;
}

input[type='text']:focus,
input[type='number']:focus,
textarea:focus {
  border-color: var(--accent);
}

textarea {
  resize: vertical;
  line-height: 1.6;
}

.cat-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.cat-chip {
  padding: 5px 14px;
  font-size: 13px;
  color: var(--ink2);
  background: #FDFBF6;
  border: 1.5px solid var(--border);
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.16s;
}

.cat-chip:hover {
  border-color: var(--accent);
  color: var(--accent);
}

.cat-chip.active {
  font-weight: 700;
  color: #fff;
  background: var(--accent);
  border-color: var(--accent);
}

/* 图片上传：两个卡位，第一个是封面 */
.img-row {
  display: flex;
  gap: 12px;
}

.img-slot {
  position: relative;
  width: 132px;
  height: 132px;
  border-radius: var(--radius-sm);
  overflow: hidden;
}

.img-slot.filled {
  background: #F7F4EC;
  border: 1.5px solid var(--border);
}

.img-slot img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.img-slot.add {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 5px;
  background: #FDFBF6;
  border: 1.5px dashed var(--border);
  cursor: pointer;
  transition: border-color 0.16s;
}

.img-slot.add:hover {
  border-color: var(--accent);
}

.plus {
  font-size: 22px;
  line-height: 1;
  color: var(--ink3);
}

.add-text {
  font-size: 11px;
  color: var(--ink3);
}

.img-slot.add:hover .plus,
.img-slot.add:hover .add-text {
  color: var(--accent);
}

.cover-tag {
  position: absolute;
  top: 6px;
  left: 6px;
  padding: 1px 7px;
  font-size: 10px;
  font-weight: 700;
  color: #fff;
  background: var(--accent);
  border-radius: 3px;
}

.img-del {
  position: absolute;
  top: 6px;
  right: 6px;
  width: 18px;
  height: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  line-height: 1;
  color: #fff;
  background: rgba(0, 0, 0, 0.45);
  border-radius: 50%;
  cursor: pointer;
}

.img-del:hover {
  background: rgba(0, 0, 0, 0.7);
}

.img-cover-btn {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 5px 0;
  font-size: 11px;
  text-align: center;
  color: #fff;
  background: rgba(0, 0, 0, 0.45);
  opacity: 0;
  cursor: pointer;
  transition: opacity 0.16s;
}

.img-slot.filled:hover .img-cover-btn {
  opacity: 1;
}

.cover-img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.input-group {
  display: flex;
  align-items: stretch;
}

.input-group input {
  border-radius: 0;
  border-left: none;
  border-right: none;
}

.input-group .side {
  flex: none;
  display: flex;
  align-items: center;
  padding: 0 11px;
  font-size: 13px;
  color: var(--ink2);
  background: #F7F4EC;
  border: 1.5px solid var(--border);
  border-right: none;
  border-radius: var(--radius-sm) 0 0 var(--radius-sm);
}

.input-group .side.fixed {
  border-right: 1.5px solid var(--border);
  border-left: none;
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
  min-width: 54px;
  justify-content: center;
}

.unit-sel {
  flex: none;
  padding: 0 8px;
  font-family: inherit;
  font-size: 13px;
  color: var(--ink);
  background: #F7F4EC;
  border: 1.5px solid var(--border);
  border-left: none;
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
  outline: none;
  cursor: pointer;
}

.unit-sel:focus {
  border-color: var(--accent);
}

.custom-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 8px;
}

.custom-row input {
  max-width: 160px;
}

.hint {
  margin-top: 6px;
  font-size: 11px;
  line-height: 1.6;
  color: var(--ink3);
}

.hint.inline {
  margin-top: 0;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 4px;
}

.ghost-btn {
  padding: 9px 18px;
  font-size: 13px;
  color: var(--ink2);
  background: transparent;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  cursor: pointer;
}

.ghost-btn:hover {
  border-color: var(--accent);
  color: var(--accent);
}

.primary-btn {
  padding: 9px 22px;
  font-size: 13px;
  font-weight: 700;
  color: #fff;
  background: var(--accent);
  border: none;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: opacity 0.18s;
}

.primary-btn:hover {
  opacity: 0.88;
}

.primary-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

/* 右侧预览 */
.preview-col {
  position: sticky;
  top: 76px;
}

.preview-title {
  margin-bottom: 10px;
  font-size: 12px;
  font-weight: 700;
  color: var(--ink3);
}

.goods-card {
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: var(--radius);
  overflow: hidden;
}

.goods-cover {
  position: relative;
  height: 112px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.goods-mark {
  font-size: 38px;
  font-weight: 700;
  opacity: 0.35;
  user-select: none;
}

.goods-new {
  position: absolute;
  top: 9px;
  left: 9px;
  padding: 1px 7px;
  font-size: 10px;
  font-weight: 700;
  color: var(--accent);
  background: rgba(255, 253, 248, 0.92);
  border-radius: 3px;
}

.goods-body {
  padding: 11px 12px 13px;
}

.goods-name {
  font-size: 14px;
  font-weight: 700;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.goods-meta {
  margin-top: 3px;
  font-size: 11px;
  color: var(--ink3);
}

.goods-calc {
  margin-top: 5px;
  font-size: 11px;
  color: var(--accent2);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.goods-foot {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: 9px;
}

.goods-price {
  font-size: 16px;
  font-weight: 700;
  color: var(--accent);
}

.goods-price small {
  margin-left: 1px;
  font-size: 10px;
  font-weight: 400;
  color: var(--ink3);
}

.goods-stock {
  font-size: 11px;
  color: var(--ink3);
}

.rule-list {
  margin-top: 14px;
  padding: 0;
  list-style: none;
}

.rule-list li {
  position: relative;
  padding-left: 13px;
  margin-bottom: 8px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--ink2);
}

.rule-list li::before {
  content: '';
  position: absolute;
  left: 0;
  top: 7px;
  width: 4px;
  height: 4px;
  background: var(--accent2);
  border-radius: 50%;
}

@media (max-width: 1000px) {
  .edit-grid {
    grid-template-columns: 1fr;
  }

  .preview-col {
    position: static;
  }

  .page-hd {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
