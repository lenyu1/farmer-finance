import { http } from '../utils/request'

/**
 * 会话列表：每个对话对象的最后一条消息 + 未读数
 *
 * @returns {Promise<{items:Array, count:number, totalUnread:number}>}
 */
export function listConversations() {
  return http.get('/api/message/conversations')
}

/**
 * 某个会话的消息，按时间正序返回；打开即标记已读
 *
 * @param {string} peerId 对话对象用户ID
 * @param {number} page
 * @param {number} size
 * @returns {Promise<{peer:object, messages:Array, total:number, hasMore:boolean}>}
 */
export function getThread(peerId, page = 1, size = 30) {
  return http.get('/api/message/thread', { peerId, page, size })
}

/**
 * 发消息
 *
 * @param {string} toUserId 接收人
 * @param {string} content  内容，最多 500 字
 * @param {string} [productId] 咨询的商品，只作为上下文
 */
export function sendMessage(toUserId, content, productId) {
  return http.post('/api/message', { toUserId, content, productId })
}

/**
 * 把某个会话标记为已读
 */
export function markConversationRead(peerId) {
  return http.put('/api/message/read', { peerId })
}

/**
 * 删除会话（单边软删除，只隐藏自己这边的记录）
 *
 * @param {string} peerId 对话对象用户ID
 */
export function deleteThread(peerId) {
  return http.delete('/api/message/thread', { params: { peerId } })
}

/**
 * 删除单条消息（单边软删除，只隐藏自己这边）
 *
 * @param {string} messageId 消息ID
 */
export function deleteMessage(messageId) {
  return http.delete('/api/message/' + messageId)
}

/**
 * 未读总数，导航栏角标用，未登录返回 0
 */
export function getUnread() {
  return http.get('/api/message/unread')
}

/**
 * 新消息提醒：游标之后别人发给我的消息，前端据此弹提示
 *
 * 第一次不传游标时只返回基线（items 为空），之后把返回的 cursorTime / cursorId 原样传回。
 *
 * @param {string} [cursorTime] 上一轮的游标时间
 * @param {string} [cursorId]   上一轮的游标消息ID
 * @returns {Promise<{items:Array, cursorTime:string|null, cursorId:string, unread:number}>}
 */
export function getNotice(cursorTime, cursorId) {
  return http.get('/api/message/notice', { cursorTime, cursorId })
}
