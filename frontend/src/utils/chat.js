import { reactive } from 'vue'
import { getUnread } from '../api/message'
import { getUser } from './auth'

/**
 * 全局聊天窗状态
 *
 * 详情页点「联系农户」只负责调用 openChat()，真正渲染窗口的是挂在布局上的 ChatWidget，
 * 所以窗口能跨页面存在（最小化成气泡后翻到别的页面还在）。
 */

/** 窗口位置存在本地，刷新后还在拖到的地方 */
const POS_KEY = 'rxt_chat_pos'

function readPos() {
  try {
    const raw = localStorage.getItem(POS_KEY)
    if (!raw) return null
    const pos = JSON.parse(raw)
    if (pos && typeof pos.x === 'number' && typeof pos.y === 'number') {
      return { x: pos.x, y: pos.y }
    }
  } catch (e) {
    /* 存的东西坏了就当没拖过 */
  }
  return null
}

export const chat = reactive({
  open: false,
  minimized: false,
  peerId: '',
  peerName: '',
  peerRoleText: '农户',
  productId: '',
  productName: '',
  productPrice: null,
  productUnit: '',
  unread: 0,
  /** 窗口左上角坐标，null 表示还用默认的右下角吸附 */
  pos: readPos()
})

/**
 * 打开与某个用户的聊天窗
 *
 * @param {{id:string, name:string, roleText?:string}} peer
 * @param {{id:string, name:string, price:number|string, unit:string}} [product] 咨询的商品，可空
 */
export function openChat(peer, product) {
  if (!peer || !peer.id) return
  chat.peerId = peer.id
  chat.peerName = peer.name || '平台用户'
  chat.peerRoleText = peer.roleText || '农户'
  chat.productId = product ? product.id || '' : ''
  chat.productName = product ? product.name || '' : ''
  chat.productPrice = product && product.price !== undefined ? product.price : null
  chat.productUnit = product ? product.unit || '' : ''
  chat.open = true
  chat.minimized = false
}

export function closeChat() {
  chat.open = false
  chat.minimized = false
}

export function minimizeChat() {
  chat.minimized = true
}

export function restoreChat() {
  chat.minimized = false
}

/**
 * 记住窗口被拖到的位置
 */
export function setChatPos(x, y) {
  chat.pos = { x, y }
  try {
    localStorage.setItem(POS_KEY, JSON.stringify(chat.pos))
  } catch (e) {
    /* 隐私模式下写不了本地存储，不影响本次拖动 */
  }
}

/**
 * 恢复成默认的右下角吸附
 */
export function resetChatPos() {
  chat.pos = null
  try {
    localStorage.removeItem(POS_KEY)
  } catch (e) {
    /* 同上 */
  }
}

/**
 * 刷新未读总数，导航栏角标和气泡上的数字都用它
 */
export async function refreshUnread() {
  if (!getUser()) {
    chat.unread = 0
    return 0
  }
  try {
    const data = await getUnread()
    chat.unread = data && data.count ? data.count : 0
  } catch (e) {
    chat.unread = 0
  }
  return chat.unread
}
