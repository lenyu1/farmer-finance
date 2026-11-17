import { http } from '../utils/request'

/**
 * 文章列表，只返回已发布
 * @param {{category?:string,keyword?:string,page?:number,size?:number}} params
 */
export function listKnowledge(params) {
  return http.get('/api/knowledge', params)
}

/** 四个分类及篇数 */
export function getCategories() {
  return http.get('/api/knowledge/categories')
}

/** 热门文章 */
export function getHotKnowledge(limit = 5) {
  return http.get('/api/knowledge/hot', { limit })
}

/** 专家榜 */
export function getExpertRank(limit = 5) {
  return http.get('/api/knowledge/experts', { limit })
}

/** 我的文章，含草稿，仅专家 */
export function listMyKnowledge(params) {
  return http.get('/api/knowledge/mine', params)
}

/** 详情，阅读量 +1 */
export function getKnowledge(id) {
  return http.get('/api/knowledge/' + id)
}

/**
 * 发布文章
 * @param {{title:string,category:string,content:string,status:number}} body
 */
export function createKnowledge(body) {
  return http.post('/api/knowledge', body)
}

export function updateKnowledge(id, body) {
  return http.put('/api/knowledge/' + id, body)
}

export function removeKnowledge(id) {
  return http.del('/api/knowledge/' + id)
}
