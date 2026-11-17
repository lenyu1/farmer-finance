import { http } from '../utils/request'

export function login(data) {
  return http.post('/api/user/login', data)
}

export function register(data) {
  return http.post('/api/user/register', data)
}

export function me() {
  return http.get('/api/user/me')
}

/**
 * 某个人的个人主页（他人视角）
 * 管理员主页会返回 code=403「该用户未开放个人主页」
 */
export function getProfile(id) {
  return http.get(`/api/user/${id}/profile`)
}

/**
 * 自己的个人主页，手机号是完整值
 */
export function getMyProfile() {
  return http.get('/api/user/profile')
}

/**
 * 修改资料，只支持昵称 / 简介 / 地区
 */
export function updateProfile(data) {
  return http.put('/api/user/profile', data)
}
