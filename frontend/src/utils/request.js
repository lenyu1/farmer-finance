import { getUser } from './auth'

const BASE = ''

async function request(url, options = {}) {
  const { method = 'GET', body, params } = options

  let full = BASE + url
  if (params) {
    const qs = new URLSearchParams(
      Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== '')
    ).toString()
    if (qs) full += (full.includes('?') ? '&' : '?') + qs
  }

  const headers = { 'Content-Type': 'application/json' }
  const user = getUser()
  if (user && user.id) headers['X-User-Id'] = user.id

  let res
  try {
    res = await fetch(full, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body)
    })
  } catch (e) {
    throw new Error('无法连接后端服务，请确认 8080 端口已启动')
  }

  if (!res.ok) {
    if (res.status === 404) {
      throw new Error('接口不存在，后端尚未实现该功能')
    }
    throw new Error('请求失败（HTTP ' + res.status + '）')
  }

  let json
  try {
    json = await res.json()
  } catch (e) {
    throw new Error('返回内容不是合法 JSON')
  }

  if (json.code !== 200) {
    // 带上业务码，页面据此区分「未开放主页(403)」与「用户不存在(404)」这类提示
    const err = new Error(json.message || '操作失败')
    err.code = json.code
    throw err
  }
  return json.data
}

export const http = {
  get: (url, params) => request(url, { method: 'GET', params }),
  post: (url, body) => request(url, { method: 'POST', body }),
  put: (url, body) => request(url, { method: 'PUT', body }),
  del: (url, params) => request(url, { method: 'DELETE', params }),
  delete: (url, params) => request(url, { method: 'DELETE', params })
}

export default request
