import { http } from '../utils/request'

/**
 * 钱包概览：余额、冻结、本月收支、累计入账、卖家待结算
 *
 * @param {boolean} hideRecharge true = 不查看充值，本月入账 / 累计入账都不含充值
 */
export function getWallet(hideRecharge = false) {
  return http.get('/api/wallet', { hideRecharge })
}

/**
 * 流水明细分页
 *
 * @param {{tradeType?:'入账'|'出账', bizType?:string, startDate?:string, endDate?:string,
 *          hideRecharge?:boolean, page?:number, size?:number}} params
 */
export function listBills(params = {}) {
  return http.get('/api/wallet/bills', params)
}

/**
 * 近 N 个月收支汇总，hideRecharge = true 时入账一栏不含充值
 */
export function getMonthly(months = 6, hideRecharge = false) {
  return http.get('/api/wallet/monthly', { months, hideRecharge })
}

/**
 * 充值（模拟），金额直接进余额
 */
export function rechargeWallet(amount) {
  return http.post('/api/wallet/recharge', { amount })
}

/**
 * 提现，设过支付密码的要带上 payPassword
 */
export function withdrawWallet(payload) {
  return http.post('/api/wallet/withdraw', payload)
}

/**
 * 设置 / 修改支付密码，6 位数字
 */
export function updatePayPassword(payload) {
  return http.put('/api/wallet/pay-password', payload)
}
