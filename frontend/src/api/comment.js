import { http } from '../utils/request'

/**
 * 评论列表 + 评分统计
 *
 * @param {string} targetType PRODUCT / KNOWLEDGE / ORDER
 * @param {string} targetId
 * @param {{page?:number, size?:number}} opts
 * @returns {Promise<{list:Array, total:number, avgScore:number, scoreCount:number, dist:number[], mine:object|null}>}
 */
export function listComments(targetType, targetId, opts = {}) {
  return http.get('/api/comment', { targetType, targetId, ...opts })
}

/**
 * 发表评论
 *
 * @param {{targetType:string, targetId:string, content:string, score:number}} payload
 */
export function addComment(payload) {
  return http.post('/api/comment', payload)
}

/**
 * 删除自己的评论
 */
export function removeComment(id) {
  return http.del('/api/comment/' + id)
}
