import { http } from '../utils/request'

/**
 * 我的待办（服务端按当前登录角色实时聚合）
 *
 * @returns {Promise<Array<{key:string, label:string, count:number, path:string}>>}
 */
export function getHomeTodos() {
  return http.get('/api/home/todos')
}
