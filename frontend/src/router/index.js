import { createRouter, createWebHistory } from 'vue-router'
import BasicLayout from '../layouts/BasicLayout.vue'
import { getUser } from '../utils/auth'
import { toast } from '../utils/toast'

/**
 * 导航栏只在 BasicLayout 里渲染一次，所有登录后的页面都是它的子路由，
 * 页面组件只写内容区，不再各自包一层布局。
 */
const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/auth/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('../views/auth/Register.vue'),
    meta: { public: true, title: '注册' }
  },
  {
    path: '/',
    component: BasicLayout,
    children: [
      {
        path: '',
        name: 'home',
        component: () => import('../views/home/Home.vue'),
        meta: { roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'], allowText: '' }
      },
      {
        path: 'my-products',
        name: 'myProduct',
        component: () => import('../views/product/MyProduct.vue'),
        meta: { roles: ['FARMER'], allowText: '农户' }
      },
      {
        path: 'my-products/new',
        name: 'productEdit',
        component: () => import('../views/product/ProductEdit.vue'),
        meta: { roles: ['FARMER'], allowText: '农户', title: '发布货源' }
      },
      {
        path: 'my-products/:id/edit',
        name: 'productUpdate',
        component: () => import('../views/product/ProductEdit.vue'),
        meta: { roles: ['FARMER'], allowText: '农户', title: '编辑货源' }
      },
      {
        path: 'product/:id',
        name: 'productDetail',
        component: () => import('../views/product/ProductDetail.vue'),
        meta: { roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'], title: '商品详情' }
      },
      {
        path: 'cart',
        name: 'cart',
        component: () => import('../views/cart/Cart.vue'),
        meta: { roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'], title: '购物车' }
      },
      {
        path: 'demands',
        name: 'demands',
        component: () => import('../views/demand/DemandList.vue'),
        meta: { roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'], title: '需求大厅' }
      },
      {
        path: 'demands/new',
        name: 'demandPublish',
        component: () => import('../views/demand/DemandPublish.vue'),
        meta: { roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'], title: '发布需求' }
      },
      {
        path: 'demands/:id/edit',
        name: 'demandUpdate',
        component: () => import('../views/demand/DemandPublish.vue'),
        meta: { roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'], title: '修改需求' }
      },
      {
        path: 'demand/:id',
        name: 'demandDetail',
        component: () => import('../views/demand/DemandDetail.vue'),
        meta: { roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'], title: '需求详情' }
      },
      {
        path: 'finance/audit',
        name: 'financeAudit',
        component: () => import('../views/finance/FinanceAudit.vue'),
        meta: { roles: ['FUNDER'], allowText: '资金方', title: '融资管理' }
      },
      {
        path: 'finance/apply',
        name: 'financeApply',
        component: () => import('../views/finance/FinanceApply.vue'),
        meta: { roles: ['FARMER'], allowText: '农户', title: '融资申请' }
      },
      {
        path: 'finance/apply/new',
        name: 'financeApplyNew',
        component: () => import('../views/finance/FinanceApplyForm.vue'),
        meta: { roles: ['FARMER'], allowText: '农户', title: '申请融资' }
      },
      {
        path: 'finance/repay/:id',
        name: 'financeRepay',
        component: () => import('../views/finance/FinanceRepay.vue'),
        meta: { roles: ['FARMER'], allowText: '农户', title: '融资还款' }
      },
      {
        path: 'orders',
        name: 'orders',
        component: () => import('../views/order/Orders.vue'),
        meta: {
          roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'],
          title: '我的订单'
        }
      },
      {
        path: 'messages',
        name: 'messages',
        component: () => import('../views/message/Messages.vue'),
        meta: { roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'], title: '消息' }
      },
      {
        path: 'wallet',
        name: 'wallet',
        component: () => import('../views/wallet/Wallet.vue'),
        meta: { roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'], title: '我的钱包' }
      },
      {
        path: 'stats',
        name: 'stats',
        component: () => import('../views/stats/Stats.vue'),
        meta: { roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'], title: '数据中心' }
      },
      {
        path: 'announcements',
        name: 'announcements',
        component: () => import('../views/announcement/AnnouncementList.vue'),
        meta: { roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'], title: '平台公告' }
      },
      {
        path: 'knowledge',
        name: 'knowledge',
        component: () => import('../views/knowledge/KnowledgeList.vue'),
        meta: {
          roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'],
          title: '农业知识'
        }
      },
      {
        path: 'knowledge/new',
        name: 'knowledgeNew',
        component: () => import('../views/knowledge/KnowledgeEdit.vue'),
        meta: { roles: ['EXPERT'], allowText: '农业专家', title: '写文章' }
      },
      {
        path: 'knowledge/:id',
        name: 'knowledgeDetail',
        component: () => import('../views/knowledge/KnowledgeDetail.vue'),
        meta: {
          roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'],
          title: '农业知识'
        }
      },
      {
        path: 'knowledge/:id/edit',
        name: 'knowledgeEdit',
        component: () => import('../views/knowledge/KnowledgeEdit.vue'),
        meta: { roles: ['EXPERT'], allowText: '农业专家', title: '编辑文章' }
      },
      {
        path: 'appoints',
        name: 'appoints',
        component: () => import('../views/appoint/AppointList.vue'),
        meta: {
          roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'],
          title: '预约专家'
        }
      },
      {
        path: 'appoints/new',
        name: 'appointCreate',
        component: () => import('../views/appoint/AppointCreate.vue'),
        meta: {
          roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'],
          title: '预约专家'
        }
      },
      {
        path: 'appoints/my',
        name: 'appointMy',
        component: () => import('../views/appoint/AppointMy.vue'),
        meta: {
          roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'],
          title: '我的预约'
        }
      },
      {
        path: 'profile',
        name: 'myProfile',
        component: () => import('../views/user/Profile.vue'),
        meta: {
          roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'],
          title: '我的主页'
        }
      },
      {
        path: 'u/:id',
        name: 'userProfile',
        component: () => import('../views/user/Profile.vue'),
        meta: {
          roles: ['FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN'],
          title: '个人主页'
        }
      },
      {
        path: 'admin',
        redirect: '/admin/products'
      },
      {
        path: 'admin/products',
        name: 'adminProduct',
        component: () => import('../views/admin/AdminProduct.vue'),
        meta: { roles: ['ADMIN'], allowText: '管理员', title: '商品审核' }
      },
      {
        path: 'admin/demands',
        name: 'adminDemand',
        component: () => import('../views/admin/AdminDemand.vue'),
        meta: { roles: ['ADMIN'], allowText: '管理员', title: '需求审核' }
      },
      {
        path: 'admin/users',
        name: 'adminUser',
        component: () => import('../views/admin/AdminUser.vue'),
        meta: { roles: ['ADMIN'], allowText: '管理员', title: '用户管理' }
      },
      {
        path: 'admin/announcements',
        name: 'adminAnnouncement',
        component: () => import('../views/announcement/AnnouncementAdmin.vue'),
        meta: { roles: ['ADMIN'], allowText: '管理员', title: '编辑公告' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  if (to.meta.public) {
    if (to.path === '/login' && getUser()) {
      return { path: '/' }
    }
    return true
  }

  const user = getUser()
  if (!user) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  const roles = to.meta.roles
  if (roles && roles.length && !roles.includes(user.role)) {
    toast('该功能仅对' + (to.meta.allowText || '指定身份') + '开放', 'warn')
    return false
  }

  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? to.meta.title + ' · 融销通' : '融销通 · 农业融资与产销平台'
})

export default router
