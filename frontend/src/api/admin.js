import { http } from '../utils/request'

/** 后台统计：待审/通过/驳回商品数、用户总数、各身份人数 */
export function getStats() {
  return http.get('/api/admin/stats')
}

/** 商品列表，params: { auditStatus, keyword } */
export function listProducts(params) {
  return http.get('/api/admin/products', params)
}

/** 商品详情，含全部图片和完整描述 */
export function getProductDetail(id) {
  return http.get('/api/admin/products/' + id)
}

/** 审核商品，body: { auditStatus: 1通过 / 2驳回, remark } */
export function auditProduct(id, body) {
  return http.put('/api/admin/products/' + id + '/audit', body)
}

/** 上下架，status: 1上架 / 0下架 */
export function setProductStatus(id, status) {
  return http.put('/api/admin/products/' + id + '/status', { status })
}

/** 用户列表，params: { role, keyword } */
export function listUsers(params) {
  return http.get('/api/admin/users', params)
}

/** 启用/禁用账号，status: 1启用 / 0禁用 */
export function setUserStatus(id, status) {
  return http.put('/api/admin/users/' + id + '/status', { status })
}

/** 需求审核列表，params: { auditStatus, keyword } */
export function listDemands(params) {
  return http.get('/api/admin/demands', params)
}

/** 审核需求，body: { auditStatus: 1通过 / 2驳回, remark } */
export function auditDemand(id, body) {
  return http.put('/api/admin/demands/' + id + '/audit', body)
}
