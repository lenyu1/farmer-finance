<template>
  <Teleport to="body">
    <div v-if="file" class="crop-mask" @click.self="cancel">
      <div class="crop-panel">
        <header class="panel-hd">
          <div>
            <h3>调整商品图片</h3>
            <p>拖动方框选择要展示的部分，方框外的内容会被裁掉</p>
          </div>
          <span class="src-info">{{ srcInfo }}</span>
        </header>

        <div class="ratio-row">
          <span class="ratio-label">比例</span>
          <button
            v-for="r in RATIOS"
            :key="r.key"
            class="ratio-btn"
            :class="{ active: ratioKey === r.key }"
            @click="ratioKey = r.key"
          >
            {{ r.label }}<small>{{ r.desc }}</small>
          </button>
        </div>

        <div class="crop-stage" :style="{ width: STAGE_W + 'px', height: STAGE_H + 'px' }">
          <img
            ref="imgRef"
            :src="previewUrl"
            class="stage-img"
            :style="imgStyle"
            alt="待裁剪图片"
            draggable="false"
            @load="onImgLoad"
          />
          <div v-if="!ready" class="stage-loading">正在读取图片…</div>
          <div
            v-else
            class="crop-box"
            :style="boxStyle"
            @pointerdown="startDrag"
          >
            <span class="grid v1"></span>
            <span class="grid v2"></span>
            <span class="grid h1"></span>
            <span class="grid h2"></span>
          </div>
        </div>

        <div class="zoom-row">
          <span class="zoom-label">裁剪范围</span>
          <input v-model.number="zoom" type="range" min="25" max="100" step="1" />
          <span class="zoom-val mono">{{ zoom }}%</span>
        </div>

        <footer class="panel-ft">
          <span class="out-info">
            输出 <b class="mono">{{ outSize }}</b> 像素 · JPEG
          </span>
          <div class="panel-btns">
            <button class="ghost-btn" @click="cancel">取消</button>
            <button class="primary-btn" :disabled="busy || !ready" @click="confirm">
              {{ busy ? '处理中…' : '确认裁剪' }}
            </button>
          </div>
        </footer>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RATIOS, clamp, containRect, cropToFile, fitBox, outSizeFor, toSourceRect } from '../utils/crop'

const props = defineProps({
  file: { type: Object, default: null }
})

const emit = defineEmits(['confirm', 'cancel', 'error'])

/* ---------------- 画布尺寸：窗口变窄时整体缩小，保持 3:2 ---------------- */
const STAGE_W = ref(480)
const STAGE_H = ref(320)

/* ---------------- 状态 ---------------- */
const ratioKey = ref('4:3')
const zoom = ref(100)
const srcW = ref(0)
const srcH = ref(0)
const previewUrl = ref('')
const busy = ref(false)

/** 图片在画布里的实际显示区域（contain 之后），scale 为 原图px → 画布px */
const disp = ref({ left: 0, top: 0, w: 0, h: 0, scale: 1 })
/** 选框位置，单位是画布坐标 */
const box = ref({ x: 0, y: 0, w: 0, h: 0 })

const ready = computed(() => srcW.value > 0 && disp.value.w > 0)
const ratio = computed(() => (RATIOS.find((r) => r.key === ratioKey.value) || RATIOS[0]).value)

const imgStyle = computed(() => ({
  left: disp.value.left + 'px',
  top: disp.value.top + 'px',
  width: disp.value.w + 'px',
  height: disp.value.h + 'px'
}))

const boxStyle = computed(() => ({
  left: box.value.x + 'px',
  top: box.value.y + 'px',
  width: box.value.w + 'px',
  height: box.value.h + 'px'
}))

const srcInfo = computed(() =>
  srcW.value ? '原图 ' + srcW.value + ' × ' + srcH.value : ''
)

const outSize = computed(() => {
  const d = disp.value
  if (!d.scale) return '—'
  const s = outSizeFor(toSourceRect(d, box.value))
  return s.w + ' × ' + s.h
})

/* ---------------- 文件变化时重置 ---------------- */
watch(
  () => props.file,
  (f) => {
    if (previewUrl.value) {
      URL.revokeObjectURL(previewUrl.value)
      previewUrl.value = ''
    }
    srcW.value = 0
    srcH.value = 0
    ratioKey.value = '4:3'
    zoom.value = 100
    busy.value = false
    if (f) previewUrl.value = URL.createObjectURL(f)
  },
  { immediate: true }
)

/* ---------------- 尺寸计算 ---------------- */
function boxCenter() {
  if (!box.value.w) {
    return { x: disp.value.left + disp.value.w / 2, y: disp.value.top + disp.value.h / 2 }
  }
  return { x: box.value.x + box.value.w / 2, y: box.value.y + box.value.h / 2 }
}

function applyZoom(center) {
  const d = disp.value
  if (!d.w) return
  box.value = fitBox(d, ratio.value, zoom.value, center)
}

/** 按画布尺寸把图片按 contain 摆进去，再重算选框 */
function relayout() {
  if (!srcW.value || !srcH.value) return
  disp.value = containRect(srcW.value, srcH.value, STAGE_W.value, STAGE_H.value)
  applyZoom({ x: disp.value.left + disp.value.w / 2, y: disp.value.top + disp.value.h / 2 })
}

function onImgLoad(e) {
  srcW.value = e.target.naturalWidth || 0
  srcH.value = e.target.naturalHeight || 0
  relayout()
}

watch(ratioKey, () => applyZoom(boxCenter()))
watch(zoom, () => applyZoom(boxCenter()))

/* ---------------- 拖动选框 ---------------- */
let drag = null

function startDrag(e) {
  if (busy.value) return
  e.preventDefault()
  drag = { sx: e.clientX, sy: e.clientY, ox: box.value.x, oy: box.value.y }
  window.addEventListener('pointermove', onDrag)
  window.addEventListener('pointerup', endDrag)
}

function onDrag(e) {
  if (!drag) return
  const d = disp.value
  const x = clamp(drag.ox + (e.clientX - drag.sx), d.left, d.left + d.w - box.value.w)
  const y = clamp(drag.oy + (e.clientY - drag.sy), d.top, d.top + d.h - box.value.h)
  box.value = { ...box.value, x, y }
}

function endDrag() {
  drag = null
  window.removeEventListener('pointermove', onDrag)
  window.removeEventListener('pointerup', endDrag)
}

/* ---------------- 确认 / 取消 ---------------- */
async function confirm() {
  if (!props.file || busy.value) return
  busy.value = true
  try {
    const rect = toSourceRect(disp.value, box.value)
    const out = await cropToFile(props.file, rect, { maxWidth: 800 })
    emit('confirm', out)
  } catch (err) {
    emit('error', err.message || '裁剪失败，请重试')
  } finally {
    busy.value = false
  }
}

function cancel() {
  if (busy.value) return
  emit('cancel')
}

/* ---------------- 窗口尺寸 ---------------- */
function fitStage() {
  const w = clamp(window.innerWidth - 96, 280, 480)
  STAGE_W.value = Math.round(w)
  STAGE_H.value = Math.round(w * 2 / 3)
  relayout()
}

onMounted(() => {
  fitStage()
  window.addEventListener('resize', fitStage)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', fitStage)
  window.removeEventListener('pointermove', onDrag)
  window.removeEventListener('pointerup', endDrag)
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
})
</script>

<style scoped>
.crop-mask {
  position: fixed;
  inset: 0;
  z-index: 2000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
  background: rgba(30, 26, 20, 0.55);
}

.crop-panel {
  max-width: 100%;
  padding: 18px 20px 16px;
  background: var(--surface, #FFFDF8);
  border: 1.5px solid var(--border, #E3DDCE);
  border-radius: var(--radius, 12px);
  box-shadow: 0 18px 48px rgba(0, 0, 0, 0.22);
}

.panel-hd {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 12px;
}

.panel-hd h3 {
  font-size: 15px;
  font-weight: 700;
}

.panel-hd p {
  margin-top: 5px;
  font-size: 11px;
  line-height: 1.6;
  color: var(--ink3, #8A8578);
}

.src-info {
  flex: none;
  font-size: 11px;
  color: var(--ink3, #8A8578);
}

.ratio-row {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 10px;
}

.ratio-label {
  margin-right: 2px;
  font-size: 11px;
  color: var(--ink3, #8A8578);
}

.ratio-btn {
  display: flex;
  align-items: baseline;
  gap: 3px;
  padding: 4px 10px;
  font-family: inherit;
  font-size: 12px;
  color: var(--ink2, #5C574C);
  background: #FDFBF6;
  border: 1.5px solid var(--border, #E3DDCE);
  border-radius: 14px;
  cursor: pointer;
  transition: all 0.16s;
}

.ratio-btn small {
  font-size: 10px;
  color: var(--ink3, #8A8578);
}

.ratio-btn:hover {
  border-color: var(--accent, #C8440A);
  color: var(--accent, #C8440A);
}

.ratio-btn.active {
  font-weight: 700;
  color: #fff;
  background: var(--accent, #C8440A);
  border-color: var(--accent, #C8440A);
}

.ratio-btn.active small {
  color: rgba(255, 255, 255, 0.82);
}

.crop-stage {
  position: relative;
  overflow: hidden;
  background: #211D17;
  border-radius: 8px;
  user-select: none;
  touch-action: none;
}

.stage-img {
  position: absolute;
  display: block;
  pointer-events: none;
  -webkit-user-drag: none;
}

.stage-loading {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.7);
}

.crop-box {
  position: absolute;
  box-sizing: border-box;
  border: 2px solid #fff;
  box-shadow: 0 0 0 9999px rgba(0, 0, 0, 0.56);
  cursor: move;
  touch-action: none;
}

.crop-box .grid {
  position: absolute;
  background: rgba(255, 255, 255, 0.32);
}

.crop-box .v1,
.crop-box .v2 {
  top: 0;
  bottom: 0;
  width: 1px;
}

.crop-box .v1 {
  left: 33.33%;
}

.crop-box .v2 {
  left: 66.66%;
}

.crop-box .h1,
.crop-box .h2 {
  left: 0;
  right: 0;
  height: 1px;
}

.crop-box .h1 {
  top: 33.33%;
}

.crop-box .h2 {
  top: 66.66%;
}

.zoom-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 12px;
}

.zoom-label {
  flex: none;
  font-size: 11px;
  color: var(--ink3, #8A8578);
}

.zoom-row input[type='range'] {
  flex: 1;
  height: 3px;
  background: var(--border, #E3DDCE);
  border-radius: 2px;
  outline: none;
  appearance: none;
  cursor: pointer;
}

.zoom-row input[type='range']::-webkit-slider-thumb {
  width: 14px;
  height: 14px;
  background: var(--accent, #C8440A);
  border-radius: 50%;
  appearance: none;
  cursor: pointer;
}

.zoom-val {
  flex: none;
  width: 38px;
  font-size: 11px;
  text-align: right;
  color: var(--ink2, #5C574C);
}

.panel-ft {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 14px;
}

.out-info {
  font-size: 11px;
  color: var(--ink3, #8A8578);
}

.out-info b {
  font-weight: 700;
  color: var(--ink2, #5C574C);
}

.panel-btns {
  display: flex;
  gap: 8px;
}

.ghost-btn {
  padding: 7px 15px;
  font-family: inherit;
  font-size: 12px;
  color: var(--ink2, #5C574C);
  background: transparent;
  border: 1.5px solid var(--border, #E3DDCE);
  border-radius: var(--radius-sm, 8px);
  cursor: pointer;
}

.ghost-btn:hover {
  border-color: var(--accent, #C8440A);
  color: var(--accent, #C8440A);
}

.primary-btn {
  padding: 7px 18px;
  font-family: inherit;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
  background: var(--accent, #C8440A);
  border: none;
  border-radius: var(--radius-sm, 8px);
  cursor: pointer;
  transition: opacity 0.18s;
}

.primary-btn:hover {
  opacity: 0.88;
}

.primary-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.mono {
  font-variant-numeric: tabular-nums;
}
</style>
