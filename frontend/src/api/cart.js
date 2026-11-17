import { http } from '../utils/request'

/**
 * 加入购物车，同一商品重复加入会累加数量
 *
 * @param {string} productId
 * @param {number} count
 * @returns {Promise<{cartId:string, productId:string, count:number, unit:string, unitPrice:number}>}
 */
export function addToCart(productId, count = 1) {
  return http.post('/api/cart', { productId, count })
}

/**
 * 购物车列表 + 合计金额
 *
 * @returns {Promise<{items:Array, totalCount:number, totalAmount:number, kinds:number, invalidCount:number}>}
 */
export function listCart() {
  return http.get('/api/cart')
}

/**
 * 修改购买数量
 */
export function updateCartCount(id, count) {
  return http.put('/api/cart/' + id, { count })
}

/**
 * 移出一件商品
 */
export function removeCartItem(id) {
  return http.del('/api/cart/' + id)
}

/**
 * 清空购物车
 */
export function clearCart() {
  return http.del('/api/cart')
}
