const KEY = 'rxt_user'

export const ROLE_NAME = {
  FARMER: '农户',
  INVESTOR: '投资方',
  FUNDER: '资金方',
  EXPERT: '农业专家',
  ADMIN: '管理员'
}

export function getUser() {
  try {
    return JSON.parse(localStorage.getItem(KEY) || 'null')
  } catch (e) {
    return null
  }
}

export function setUser(user) {
  localStorage.setItem(KEY, JSON.stringify(user))
}

export function clearUser() {
  localStorage.removeItem(KEY)
}

export function roleName(role) {
  return ROLE_NAME[role] || '访客'
}

export function isLogin() {
  return !!getUser()
}
