import { http } from '../utils/request'

/**
 * 数据看板总数据，服务端按当前登录角色返回对应指标。
 *
 * @param {{days?:number, type?:string}} params
 *   days 趋势统计天数，1~90，默认 30
 *   type 买卖视角：sale 销售/卖出（默认）、purchase 进货/买入
 */
export function getDashboard(params = {}) {
  return http.get('/api/stats/dashboard', params)
}
