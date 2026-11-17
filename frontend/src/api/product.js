import { http } from '../utils/request'

/**
 * 发布货源
 *
 * @param {{name:string, category:string, price:number, unit:string, stock:number, detail:string, images:string[]}} data
 * @returns {Promise<{id:string, name:string, statusText:string, listedAt:string}>}
 */
export function publishProduct(data) {
  return http.post('/api/product', data)
}

/**
 * 我的货源：当前农户发布的商品，按上架时间倒序
 */
export function listMyProducts() {
  return http.get('/api/product/my')
}

/**
 * 货源大厅：审核通过且在售的商品
 *
 * @param {{category?:string, keyword?:string, sort?:'latest'|'priceAsc'|'priceDesc'}} params
 */
export function listProducts(params) {
  return http.get('/api/product', params)
}

/**
 * 商品详情，含全部图片与农户信息
 */
export function getProduct(id) {
  return http.get('/api/product/' + id)
}

/**
 * 删除商品，后端会同时清理 product_image 记录和磁盘图片文件
 */
export function deleteProduct(id) {
  return http.del('/api/product/' + id)
}
