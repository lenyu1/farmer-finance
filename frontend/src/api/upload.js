import { getUser } from '../utils/auth'

/**
 * 上传单张图片
 *
 * 没有复用 utils/request.js：那里把 Content-Type 固定成了 application/json，
 * 文件上传必须让浏览器自己生成 multipart/form-data 的 boundary，所以单独写。
 *
 * @param {File} file 浏览器 File 对象
 * @returns {Promise<{url: string, size: number}>}
 */
export async function uploadImage(file) {
  const form = new FormData()
  form.append('file', file)

  const user = getUser()
  const headers = {}
  if (user && user.id) headers['X-User-Id'] = user.id

  let res
  try {
    res = await fetch('/api/upload/image', { method: 'POST', headers, body: form })
  } catch (e) {
    throw new Error('无法连接后端服务，请确认 8080 端口已启动')
  }

  if (!res.ok) {
    throw new Error('上传失败（HTTP ' + res.status + '）')
  }

  let json
  try {
    json = await res.json()
  } catch (e) {
    throw new Error('返回内容不是合法 JSON')
  }

  if (json.code !== 200) {
    throw new Error(json.message || '上传失败')
  }
  return json.data
}

/**
 * 删除一张还没被商品使用的图片
 *
 * 用于发布页删图、换图后的旧文件清理。属于"尽力清理"：
 * 失败不抛错，最多留下一个没人引用的文件，不影响业务。
 *
 * @param {string} url 上传接口返回的相对路径
 * @returns {Promise<boolean>} 是否真的删掉了
 */
export async function deleteImage(url) {
  if (!url) return false

  const user = getUser()
  const headers = {}
  if (user && user.id) headers['X-User-Id'] = user.id

  try {
    const res = await fetch('/api/upload/image?url=' + encodeURIComponent(url), {
      method: 'DELETE',
      headers
    })
    if (!res.ok) return false
    const json = await res.json()
    return json.code === 200
  } catch (e) {
    return false
  }
}

/**
 * 上传融资材料文档（doc/docx/pdf/xls/xlsx/txt/图片）
 *
 * @param {File} file 浏览器 File 对象
 * @returns {Promise<{url: string, name: string, size: number}>}
 */
export async function uploadDoc(file) {
  const form = new FormData()
  form.append('file', file)

  const user = getUser()
  const headers = {}
  if (user && user.id) headers['X-User-Id'] = user.id

  let res
  try {
    res = await fetch('/api/upload/doc', { method: 'POST', headers, body: form })
  } catch (e) {
    throw new Error('无法连接后端服务，请确认 8080 端口已启动')
  }

  if (!res.ok) {
    throw new Error('上传失败（HTTP ' + res.status + '）')
  }

  let json
  try {
    json = await res.json()
  } catch (e) {
    throw new Error('返回内容不是合法 JSON')
  }

  if (json.code !== 200) {
    throw new Error(json.message || '上传失败')
  }
  return json.data
}
