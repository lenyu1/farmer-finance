import { http } from '../utils/request'

/** 银行列表，供选择代理银行 */
export function listBanks() {
  return http.get('/api/finance/banks')
}

/** 当前资金方代理的银行，bound=false 表示还没选 */
export function getMyAgency() {
  return http.get('/api/finance/agency')
}

/** 绑定 / 选择代理银行，body: { bankId } */
export function bindBank(bankId) {
  return http.post('/api/finance/agency', { bankId })
}

/** 融资审核列表，params: { auditStatus?, keyword? } */
export function listFinanceAudit(params) {
  return http.get('/api/finance/audit', params)
}

/** 工作台统计：待审核/待放款/已放款/累计放款额 */
export function getFinanceStats() {
  return http.get('/api/finance/audit/stats')
}

/** 融资详情（单条） */
export function getFinanceDetail(id) {
  return http.get('/api/finance/audit/' + id)
}

/** 审核，body: { auditStatus: 1通过/2驳回, auditOpinion } */
export function auditFinance(id, body) {
  return http.put('/api/finance/audit/' + id + '/audit', body)
}

/** 放款 */
export function lendFinance(id) {
  return http.put('/api/finance/audit/' + id + '/lend')
}

/** 农户提交融资申请，body: { amount, termMonths, repayType, purpose } */
export function applyFinance(data) {
  return http.post('/api/finance/apply', data)
}

/** 农户「我的申请」列表，params: { auditStatus?, keyword? } */
export function listMyFinance(params) {
  return http.get('/api/finance/my', params)
}

/** 农户「我的申请」统计 */
export function getMyFinanceStats() {
  return http.get('/api/finance/my/stats')
}

/** 农户「我的申请」详情（单条，带材料列表） */
export function getMyFinanceDetail(id) {
  return http.get('/api/finance/my/' + id)
}

/** 农户还款：一次性还清本金，body: { payPassword } */
export function repayFinance(id, payPassword, amount) {
  return http.put('/api/finance/my/' + id + '/repay', { payPassword, amount })
}
