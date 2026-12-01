import { http } from '../utils/request'

/**
 * 专家列表：领域筛选 + 关键词搜索 + 排序 + 分页
 *
 * @param {object} params { category, keyword, sort, page, size }
 * @returns {Promise<{items:Array, total:number, page:number, size:number, hasMore:boolean}>}
 */
export function listExperts(params) {
  return http.get('/api/appoint/experts', params)
}

/**
 * 专家排行榜 Top N
 *
 * @param {number} limit
 * @returns {Promise<{items:Array}>}
 */
export function getRank(limit = 5) {
  return http.get('/api/appoint/rank', { limit })
}

/**
 * 我发起的预约
 *
 * @returns {Promise<{items:Array}>}
 */
export function listMyAppoints() {
  return http.get('/api/appoint/my')
}

/**
 * 我收到的预约（仅专家）
 *
 * @returns {Promise<{items:Array}>}
 */
export function listReceivedAppoints() {
  return http.get('/api/appoint/received')
}

/**
 * 提交预约
 *
 * @param {object} body { expertId, appointTime, duration, topic, remark }
 */
export function createAppoint(body) {
  return http.post('/api/appoint', body)
}

/**
 * 处理预约：专家确认(1)/完成(2)/拒绝(3)，预约人取消(3)
 *
 * @param {string} id
 * @param {number} status
 */
export function updateAppointStatus(id, status) {
  return http.put('/api/appoint/' + id + '/status', { status })
}

/**
 * 删除预约记录（预约人或专家本人）
 *
 * @param {string} id
 */
export function deleteAppoint(id) {
  return http.del('/api/appoint/' + id)
}
