import { http } from '../utils/request'

/**
 * 数据看板总数据，服务端按当前登录角色返回对应指标。
 *
 * @param {{days?:number}} params days 趋势统计天数，1~90，默认 30
 */
export function getDashboard(params = {}) {
  return http.get('/api/stats/dashboard', params)
}
