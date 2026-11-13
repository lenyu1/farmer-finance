/**
 * 图片裁剪工具（纯浏览器端 canvas 实现，不依赖后端）
 *
 * 流程：解码原图 → 按选框坐标裁切 → 缩放到最长边 800px → 输出 JPEG 的 File 对象，
 * 再交给 /api/upload/image 上传。后端不需要知道"裁剪"这件事。
 */

/** 可选裁剪比例，默认第一个 */
export const RATIOS = [
  { key: '4:3', label: '4:3', desc: '横图', value: 4 / 3 },
  { key: '1:1', label: '1:1', desc: '方形', value: 1 },
  { key: '16:9', label: '16:9', desc: '宽幅', value: 16 / 9 }
]

/** 输出图片的最长边，800px 足够列表卡片和详情页清晰 */
export const OUTPUT_WIDTH = 800

/** 裁剪区域在原图上的最小像素宽度，低于此值放大后会糊 */
const MIN_CROP_WIDTH = 240

const MAX_FILE_SIZE = 5 * 1024 * 1024

export function clamp(value, min, max) {
  if (max < min) return min
  return Math.min(Math.max(value, min), max)
}

/**
 * 把原图按 contain 方式摆进画布，返回显示区域和缩放比
 * scale 表示「原图 1px 对应画布多少 px」
 */
export function containRect(srcW, srcH, viewW, viewH) {
  const scale = Math.min(viewW / srcW, viewH / srcH)
  const w = srcW * scale
  const h = srcH * scale
  return { scale, w, h, left: (viewW - w) / 2, top: (viewH - h) / 2 }
}

/**
 * 在图片显示区域内，按比例和缩放档位算出选框位置
 * 选框不会超出图片区域
 */
export function fitBox(disp, ratio, zoomPercent, center) {
  let mw = disp.w
  let mh = mw / ratio
  if (mh > disp.h) {
    mh = disp.h
    mw = mh * ratio
  }
  const z = clamp(zoomPercent, 25, 100) / 100
  const w = mw * z
  const h = mh * z
  const x = clamp(center.x - w / 2, disp.left, disp.left + disp.w - w)
  const y = clamp(center.y - h / 2, disp.top, disp.top + disp.h - h)
  return { x, y, w, h }
}

/** 画布坐标的选框 → 原图像素坐标 */
export function toSourceRect(disp, box) {
  return {
    x: (box.x - disp.left) / disp.scale,
    y: (box.y - disp.top) / disp.scale,
    w: box.w / disp.scale,
    h: box.h / disp.scale
  }
}

/** 裁剪区域 → 实际输出尺寸（只缩不放） */
export function outSizeFor(rect, maxWidth = OUTPUT_WIDTH) {
  const w = Math.max(1, rect.w)
  const h = Math.max(1, rect.h)
  const outW = Math.min(maxWidth, Math.round(w))
  return { w: outW, h: Math.max(1, Math.round((h * outW) / w)) }
}

/**
 * 解码图片，返回可被 drawImage 使用的位图
 *
 * 关键：手机竖拍的照片方向信息写在 EXIF 里，直接画到 canvas 上会躺倒 90°。
 * createImageBitmap 传 imageOrientation: 'from-image' 可让浏览器按 EXIF 摆正。
 */
export async function decodeImage(file) {
  if (typeof createImageBitmap === 'function') {
    try {
      return await createImageBitmap(file, { imageOrientation: 'from-image' })
    } catch (e) {
      // 部分浏览器不认这个参数，退到默认行为再试一次
    }
    try {
      return await createImageBitmap(file)
    } catch (e) {
      // 再退到 img 标签解码
    }
  }
  return await decodeViaImg(file)
}

function decodeViaImg(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => {
      const img = new Image()
      img.onload = () => resolve(img)
      img.onerror = () => reject(new Error('图片格式不支持或文件已损坏'))
      img.src = reader.result
    }
    reader.onerror = () => reject(new Error('图片读取失败，请重试'))
    reader.readAsDataURL(file)
  })
}

/**
 * 按原图像素坐标裁切并输出 File
 *
 * @param {File} file  原始图片
 * @param {{x:number,y:number,w:number,h:number}} rect 裁剪区域，单位是原图像素
 * @param {{maxWidth?:number, quality?:number}} options
 * @returns {Promise<File>} 剪裁后的 jpg 文件
 */
export async function cropToFile(file, rect, options = {}) {
  const maxWidth = options.maxWidth || OUTPUT_WIDTH
  const quality = options.quality == null ? 0.9 : options.quality

  const src = await decodeImage(file)
  const sw = src.naturalWidth || src.width || 0
  const sh = src.naturalHeight || src.height || 0
  if (!sw || !sh) throw new Error('无法识别图片尺寸，请换一张图片')

  const x = clamp(Math.round(rect.x), 0, Math.max(0, sw - 1))
  const y = clamp(Math.round(rect.y), 0, Math.max(0, sh - 1))
  const w = clamp(Math.round(rect.w), 1, sw - x)
  const h = clamp(Math.round(rect.h), 1, sh - y)

  if (w < MIN_CROP_WIDTH) throw new Error('裁剪范围太小，请换一张更清晰的照片')
  if (h < MIN_CROP_WIDTH / 2) throw new Error('裁剪范围太小，请换一张更清晰的照片')

  // 只缩小不放大：裁剪区域本身小于 800px 时保持原尺寸，避免拉伸变糊
  const { w: outW, h: outH } = outSizeFor({ w, h }, maxWidth)

  const canvas = document.createElement('canvas')
  canvas.width = outW
  canvas.height = outH
  const ctx = canvas.getContext('2d')
  if (!ctx) throw new Error('当前浏览器不支持裁剪，请换用 Chrome 或 Edge')

  // 先铺白底：png 的透明区域转成 jpg 后默认是黑底
  ctx.fillStyle = '#FFFFFF'
  ctx.fillRect(0, 0, outW, outH)
  ctx.drawImage(src, x, y, w, h, 0, 0, outW, outH)

  const blob = await new Promise((resolve) => canvas.toBlob(resolve, 'image/jpeg', quality))
  if (!blob) throw new Error('裁剪失败，请重试')
  if (blob.size > MAX_FILE_SIZE) throw new Error('裁剪后的图片仍超过 5MB，请缩小裁剪范围')

  if (typeof src.close === 'function') src.close()

  const name = 'product-' + Date.now() + '.jpg'
  return new File([blob], name, { type: 'image/jpeg' })
}
