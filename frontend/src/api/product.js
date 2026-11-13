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
 * 删除商品，后端会同时清理 product_image 记录和磁盘图片文件
 */
export function deleteProduct(id) {
  return http.del('/api/product/' + id)
}
