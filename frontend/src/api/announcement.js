import { http } from '../utils/request'

/**
 * 平台公告接口
 *
 * @typedef {{id:string, title:string, content:string, isTop:boolean, status:number, publisherName:string, createdAt:string, updatedAt:string}} Announcement
 */

/**
 * 公开列表：仅显示中的公告，置顶优先
 * @returns {Promise<Announcement[]>}
 */
export function listAnnouncements() {
  return http.get('/api/announcement')
}

/**
 * 管理端全量列表（含隐藏），仅管理员
 * @returns {Promise<Announcement[]>}
 */
export function listAllAnnouncements() {
  return http.get('/api/announcement/admin')
}

/**
 * 新建公告
 * @param {{title:string, content:string, isTop:boolean, status:number}} data
 */
export function createAnnouncement(data) {
  return http.post('/api/announcement', data)
}

/**
 * 编辑公告（整体覆盖）
 * @param {string} id
 * @param {{title:string, content:string, isTop:boolean, status:number}} data
 */
export function updateAnnouncement(id, data) {
  return http.put('/api/announcement/' + id, data)
}

/**
 * 删除公告
 */
export function deleteAnnouncement(id) {
  return http.del('/api/announcement/' + id)
}
