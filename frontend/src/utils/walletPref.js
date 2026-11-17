/**
 * 「是否查看充值」这个偏好存在本地，钱包页和首页的钱包卡片共用同一套口径，
 * 避免首页显示含充值的入账、钱包页显示不含充值的入账，两个数字对不上。
 */
const KEY = 'rxt_wallet_hide_recharge'

export function isHideRecharge() {
  return localStorage.getItem(KEY) === '1'
}

export function setHideRecharge(value) {
  localStorage.setItem(KEY, value ? '1' : '0')
}
