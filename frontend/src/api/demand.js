import { http } from '../utils/request'

/**
 * 发布需求
 *
 * @param {{title:string, category:string, quantity:number, expectPrice?:number, deadline?:string, content:string}} data
 */
export function publishDemand(data) {
  return http.post('/api/demand', data)
}

/**
 * 需求大厅：品类 / 状态 / 关键词筛选
 *
 * @param {{category?:string, status?:number, keyword?:string}} params
 */
export function listDemands(params) {
  return http.get('/api/demand', params)
}

/**
 * 我发布的需求
 */
export function listMyDemands() {
  return http.get('/api/demand/my')
}

/**
 * 需求详情（单条）
 */
export function getDemand(id) {
  return http.get('/api/demand/' + id)
}

/**
 * 编辑需求，只能改自己的；内容改动后重新进入审核队列
 */
export function updateDemand(id, data) {
  return http.put('/api/demand/' + id, data)
}

/**
 * 关闭需求
 */
export function closeDemand(id) {
  return http.put('/api/demand/' + id + '/close')
}

/**
 * 重新打开需求（已关闭 -> 待响应）
 */
export function reopenDemand(id) {
  return http.put('/api/demand/' + id + '/reopen')
}

/**
 * 标记已匹配（待响应 -> 已匹配）
 */
export function matchDemand(id) {
  return http.put('/api/demand/' + id + '/match')
}

/**
 * 取消匹配（已匹配 -> 待响应）
 */
export function unmatchDemand(id) {
  return http.put('/api/demand/' + id + '/unmatch')
}

/**
 * 删除需求
 */
export function removeDemand(id) {
  return http.del('/api/demand/' + id)
}
