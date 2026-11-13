/**
 * 计价单位字典
 *
 * 数据库 product.unit / cart.unit / order.unit 存的就是这里的中文值（VARCHAR(10)）。
 * 要加单位只改 UNITS 一处，发布页、我的货源、货源大厅自动同步。
 */
export const UNITS = ['斤', '公斤', '个', '只', '尾', '棵', '把', '捆', '袋', '盒', '箱', '筐']

export const CATEGORIES = ['粮食', '蔬菜', '水果', '禽畜', '水产']

/** 各品类常用单位，发布时选完品类会排到下拉最前面 */
export const CATEGORY_UNITS = {
  粮食: ['斤', '公斤', '袋'],
  蔬菜: ['斤', '把', '棵', '捆'],
  水果: ['斤', '箱', '筐', '盒'],
  禽畜: ['斤', '只', '个', '盒'],
  水产: ['斤', '公斤', '尾']
}

/** 按品类排好序的单位列表，未选品类时用默认顺序 */
export function unitsFor(category) {
  const common = CATEGORY_UNITS[category] || []
  return [...common, ...UNITS.filter((u) => !common.includes(u))]
}

/** 换算提示：买 10 斤 ≈ ¥42.00 */
export function calcText(price, unit, qty = 10) {
  const p = Number(price)
  if (!p || p <= 0) return ''
  return '买 ' + qty + ' ' + (unit || '斤') + ' ≈ ¥' + (p * qty).toFixed(2)
}
