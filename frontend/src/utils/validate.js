/**
 * 表单校验的公共规则
 * 登录、注册共用，保证提示语一致
 */

/**
 * 校验手机号，返回错误提示；通过则返回空字符串
 * 规则：11 位纯数字，不限开头数字
 * 分两种情况提示，避免「位数明明对却说请输入 11 位」这种误导
 */
export function checkPhone(phone) {
  const value = (phone || '').trim()
  if (!value) return '请输入手机号'
  if (/\D/.test(value)) return '手机号只能包含数字'
  if (value.length !== 11) return `手机号需为 11 位数字，当前输入了 ${value.length} 位`
  return ''
}

/**
 * 校验密码长度，6-20 位
 */
export function checkPassword(password) {
  const value = password || ''
  if (!value) return '请输入密码'
  if (value.length < 6 || value.length > 20) return '密码长度需为 6-20 位'
  return ''
}

/**
 * 只保留数字，用于手机号输入框的实时过滤
 */
export function digitsOnly(text) {
  return (text || '').replace(/\D/g, '')
}
