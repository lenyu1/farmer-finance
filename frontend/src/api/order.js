import { http } from '../utils/request'

/**
 * 结算下单
 *
 * 一个订单只含一件商品，购物车勾选多件会在后端拆成多笔订单。
 *
 * @param {{items:Array<{productId:string,count:number,cartId?:string}>,receiverName:string,receiverPhone:string,address:string,remark?:string,keepCart?:boolean}} payload
 * keepCart = true 时后端不会清掉购物车里已下单的行
 * @returns {Promise<{orders:Array, count:number, totalAmount:number}>}
 */
export function createOrder(payload) {
  return http.post('/api/order', payload)
}

/**
 * 订单列表
 *
 * @param {{side?:'buy'|'sell', status?:number, startDate?:string, endDate?:string, page?:number, size?:number}} params
 * @returns {Promise<{items:Array,total:number,hasMore:boolean,counts:object,amount:number,side:string}>}
 */
export function listOrders(params = {}) {
  return http.get('/api/order', params)
}

/**
 * 订单详情，带状态时间线
 */
export function getOrder(id) {
  return http.get('/api/order/' + id)
}

/**
 * 买卖两边的状态计数，首页「我的交易」用
 */
export function getOrderCounts() {
  return http.get('/api/order/counts')
}

/**
 * 买家付款：需要钱包支付密码
 *
 * @param {string} id 订单ID
 * @param {string} payPassword 6 位支付密码
 */
export function payOrder(id, payPassword) {
  return http.put('/api/order/' + id + '/pay', { payPassword })
}

/**
 * 买家取消订单，库存会回滚
 */
export function cancelOrder(id) {
  return http.put('/api/order/' + id + '/cancel')
}

/**
 * 卖家发货
 */
export function shipOrder(id) {
  return http.put('/api/order/' + id + '/ship')
}

/**
 * 买家确认收货
 */
export function confirmOrder(id) {
  return http.put('/api/order/' + id + '/confirm')
}
