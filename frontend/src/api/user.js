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
