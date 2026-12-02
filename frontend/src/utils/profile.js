import { roleName } from './auth'

/** 角色中文名 */
export function roleText(role) {
  return roleName(role)
}

/** 金额：两位小数 */
export function money(v) {
  return Number(v || 0).toFixed(2)
}

/** 数量 + 单位 */
export function qty(quantity, unit) {
  const n = Number(quantity || 0)
  const num = Number.isInteger(n) ? String(n) : n.toFixed(2)
  return unit ? `${num} ${unit}` : num
}

/** 日期：2026-11-28 */
export function fmtDate(raw) {
  if (!raw) return ''
  return String(raw).replace('T', ' ').slice(0, 10)
}

/** 时间：11-28 14:30，用于预约 */
export function fmtDateTime(raw) {
  if (!raw) return ''
  return String(raw).replace('T', ' ').slice(5, 16)
}

/** 相对时间：刚刚 / 3 天前 / 11-28 */
export function ago(raw) {
  if (!raw) return ''
  const t = new Date(String(raw).replace(' ', 'T')).getTime()
  if (!t) return fmtDate(raw)
  const diff = Date.now() - t
  const day = 24 * 60 * 60 * 1000
  if (diff < 60 * 60 * 1000) return '刚刚'
  if (diff < day) return `${Math.floor(diff / (60 * 60 * 1000))} 小时前`
  if (diff < 7 * day) return `${Math.floor(diff / day)} 天前`
  return fmtDate(raw)
}

/** 商品品类配色，没有图片时用一个大字占位 */
const CAT_STYLE = {
  粮食: { bg: 'linear-gradient(135deg,#F4EBD7,#E3D3AC)', ink: '#8A6A2F', mark: '粮' },
  蔬菜: { bg: 'linear-gradient(135deg,#E8F1E3,#CDE3C3)', ink: '#2D7A4F', mark: '蔬' },
  水果: { bg: 'linear-gradient(135deg,#FCE9DC,#F5CFB4)', ink: '#B8590C', mark: '果' },
  禽畜: { bg: 'linear-gradient(135deg,#F8EBDD,#EAD2BB)', ink: '#95602C', mark: '禽' },
  水产: { bg: 'linear-gradient(135deg,#E5EFF5,#C7DDE9)', ink: '#2D5D7A', mark: '水' }
}

export function catTheme(category) {
  return CAT_STYLE[category] || CAT_STYLE['蔬菜']
}
