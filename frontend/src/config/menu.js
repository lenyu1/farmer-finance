import { ROLE_NAME } from '../utils/auth'

// 五个身份：农户、投资方、资金方、农业专家、管理员
const ALL = ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN']

export const MENUS = [
  { key: 'home', title: '首页', path: '/', roles: ALL, ready: true },
  // 货源不单独开页面，落在首页的商品区，点一下滚过去
  { key: 'product', title: '货源', path: '/', scrollTo: 'goods', roles: ALL, ready: true },
  { key: 'demand', title: '需求', path: '/demands', roles: ALL, ready: true },
  {
    key: 'finance',
    title: '融资',
    roleTitles: {
      FARMER: '融资申请',
      FUNDER: '融资管理'
    },
    roles: ['FARMER', 'FUNDER'],
    rolePaths: {
      FARMER: '/finance/apply',
      FUNDER: '/finance/audit'
    },
    roleReady: {
      FARMER: true,
      FUNDER: true
    },
    // 非农户/资金方点这个菜单时给统一提示，而不是「还在开发中」
    denyText: '只有农户和资金方能打开融资页面'
  },
  { key: 'knowledge', title: '农业知识', path: '/knowledge', roles: ALL, ready: true },
  { key: 'message', title: '消息', path: '/messages', roles: ALL, ready: true },
  { key: 'order', title: '订单', path: '/orders', roles: ALL, ready: true },
  { key: 'appoint', title: '预约', path: '/appoints', roles: ALL, ready: true },
  { key: 'wallet', title: '钱包', path: '/wallet', roles: ALL, ready: true },
  { key: 'stats', title: '数据', path: '/stats', roles: ALL, ready: true },
  { key: 'myProduct', title: '我的货源', path: '/my-products', roles: ['FARMER'], ready: true },
  { key: 'announcement', title: '公告', path: '/announcements', roles: ALL, ready: true },
  { key: 'admin', title: '管理后台', path: '/admin/products', roles: ['ADMIN'], ready: true }
]

/**
 * 取菜单在当前身份下的落地路径。
 * 注意：不能回退成 '/'，否则像「融资」这种只配了 rolePaths 的菜单，
 * 在没有对应身份路径时会和首页撞成同一个地址，导致两个菜单同时高亮。
 * 没有可用路径就返回 null，由调用方决定是禁用还是拦截。
 */
export function menuPath(menu, role) {
  if (menu.rolePaths) return menu.rolePaths[role] || null
  return menu.path || '/'
}

/** 菜单在当前身份下的标题；没配 roleTitles 时回落默认 title */
export function menuTitle(menu, role) {
  if (menu.roleTitles && menu.roleTitles[role]) return menu.roleTitles[role]
  return menu.title
}

/** 菜单在当前身份下是否就绪；没配 roleReady 时回落 ready 字段 */
export function menuReady(menu, role) {
  if (menu.roleReady) return !!menu.roleReady[role]
  return menu.ready !== false
}

export function canAccess(menu, role) {
  return menu.roles.includes(role)
}

export function allowText(menu) {
  return menu.roles.map((r) => ROLE_NAME[r]).join('、')
}
