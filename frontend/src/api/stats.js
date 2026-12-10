import { http } from '../utils/request'

/**
 * 数据看板总数据，服务端按当前登录角色返回对应指标。
 *
 * @param {{days?:number, type?:string, role?:string}} params
 *   days 趋势统计天数，1~90，默认 30
 *   type 视角：sale 销售、purchase 进货、system 管理员的系统数据
 *   role 系统数据的身份下钻：FARMER / INVESTOR / FUNDER / EXPERT / ADMIN
 */
export function getDashboard(params = {}) {
  return http.get('/api/stats/dashboard', params)
}
