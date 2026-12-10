import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import PcLayout from '@/layouts/PcLayout.vue'
import SellerLayout from '@/layouts/SellerLayout.vue'
import AdminLayout from '@/layouts/AdminLayout.vue'

const routes: RouteRecordRaw[] = [
  // ============ PC 买家端 ============
  {
    path: '/login',
    name: 'PcLogin',
    component: () => import('@/views/pc/PcAuthView.vue'),
    meta: { title: '欢迎登录 - MiniShop', mode: 'login' }
  },
  {
    path: '/register',
    name: 'PcRegister',
    component: () => import('@/views/pc/PcAuthView.vue'),
    meta: { title: '免费注册 - MiniShop', mode: 'register' }
  },
  {
    path: '/',
    component: PcLayout,
    meta: { requiresAuth: true, portal: 'buyer' },
    children: [
      { path: '', name: 'PcHome', component: () => import('@/views/pc/HomeView.vue'), meta: { title: 'MiniShop 品质商城' } },
      { path: 'goods', name: 'PcGoodsList', component: () => import('@/views/pc/GoodsListView.vue'), meta: { title: '商品列表' } },
      { path: 'goods/:id', name: 'PcGoodsDetail', component: () => import('@/views/pc/GoodsDetailView.vue'), meta: { title: '商品详情' } },
      { path: 'shop/:id', name: 'PcShopDetail', component: () => import('@/views/pc/ShopDetailView.vue'), meta: { title: '店铺主页' } },
      { path: 'seckill', name: 'PcSeckill', component: () => import('@/views/pc/SeckillView.vue'), meta: { title: '限时秒杀' } },
      { path: 'coupons', name: 'PcCoupons', component: () => import('@/views/pc/CouponCenterView.vue'), meta: { title: '领券中心' } },
      { path: 'cart', name: 'PcCart', component: () => import('@/views/pc/CartView.vue'), meta: { title: '购物车', requiresAuth: true, portal: 'buyer' } },
      { path: 'checkout', name: 'PcCheckout', component: () => import('@/views/pc/CheckoutView.vue'), meta: { title: '确认订单', requiresAuth: true, portal: 'buyer' } },
      { path: 'cashier', name: 'PcCashier', component: () => import('@/views/pc/CashierView.vue'), meta: { title: '收银台', requiresAuth: true, portal: 'buyer' } },
      {
        path: 'member',
        component: () => import('@/views/pc/MemberCenterView.vue'),
        meta: { title: '会员中心', requiresAuth: true, portal: 'buyer' },
        children: [
          { path: '', name: 'MemberOverview', component: () => import('@/views/pc/MemberCenterView.vue'), meta: { tab: 'profile', title: '会员中心', requiresAuth: true, portal: 'buyer' } },
          { path: 'orders', name: 'MemberOrders', component: () => import('@/views/pc/MemberCenterView.vue'), meta: { tab: 'orders', title: '我的订单', requiresAuth: true, portal: 'buyer' } },
          { path: 'addresses', name: 'MemberAddresses', component: () => import('@/views/pc/MemberCenterView.vue'), meta: { tab: 'addresses', title: '收货地址', requiresAuth: true, portal: 'buyer' } },
          { path: 'coupons', name: 'MemberCoupons', component: () => import('@/views/pc/MemberCenterView.vue'), meta: { tab: 'coupons', title: '我的优惠券', requiresAuth: true, portal: 'buyer' } },
          { path: 'favorites', name: 'MemberFavorites', component: () => import('@/views/pc/MemberCenterView.vue'), meta: { tab: 'favorites', title: '我的收藏', requiresAuth: true, portal: 'buyer' } },
          { path: 'after-sales', name: 'MemberAfterSales', component: () => import('@/views/pc/MemberCenterView.vue'), meta: { tab: 'afterSales', title: '售后服务', requiresAuth: true, portal: 'buyer' } },
          { path: 'shop-apply', name: 'MemberShopApply', component: () => import('@/views/pc/MemberCenterView.vue'), meta: { tab: 'shopApply', title: '商家入驻', requiresAuth: true, portal: 'buyer' } }
        ]
      }
    ]
  },

  // ============ Seller 商家端 ============
  {
    path: '/seller/login',
    name: 'SellerLogin',
    component: () => import('@/views/seller/SellerLoginView.vue'),
    meta: { title: '商家中心登录 - MiniShop' }
  },
  {
    path: '/seller',
    component: SellerLayout,
    redirect: '/seller/dashboard',
    meta: { requiresAuth: true, portal: 'seller' },
    children: [
      { path: 'dashboard', name: 'SellerDashboard', component: () => import('@/views/seller/SellerDashboardView.vue'), meta: { title: '店铺工作台', requiresAuth: true, portal: 'seller' } },
      { path: 'goods', name: 'SellerGoods', component: () => import('@/views/seller/SellerGoodsView.vue'), meta: { title: '商品管理', requiresAuth: true, portal: 'seller' } },
      { path: 'orders', name: 'SellerOrders', component: () => import('@/views/seller/SellerOrdersView.vue'), meta: { title: '订单与发货', requiresAuth: true, portal: 'seller' } },
      { path: 'after-sales', name: 'SellerAfterSales', component: () => import('@/views/seller/SellerAfterSaleView.vue'), meta: { title: '售后审核', requiresAuth: true, portal: 'seller' } },
      { path: 'comments', name: 'SellerComments', component: () => import('@/views/seller/SellerCommentsView.vue'), meta: { title: '评价回复', requiresAuth: true, portal: 'seller' } },
      { path: 'marketing', name: 'SellerMarketing', component: () => import('@/views/seller/SellerMarketingView.vue'), meta: { title: '促销与秒杀', requiresAuth: true, portal: 'seller' } },
      { path: 'settings', name: 'SellerSettings', component: () => import('@/views/seller/SellerSettingsView.vue'), meta: { title: '店铺设置', requiresAuth: true, portal: 'seller' } }
    ]
  },

  // ============ Admin 平台管理端 ============
  {
    path: '/admin/login',
    name: 'AdminLogin',
    component: () => import('@/views/admin/AdminLoginView.vue'),
    meta: { title: '平台管理端登录 - MiniShop' }
  },
  {
    path: '/admin',
    component: AdminLayout,
    redirect: '/admin/dashboard',
    meta: { requiresAuth: true, portal: 'admin' },
    children: [
      { path: 'dashboard', name: 'AdminDashboard', component: () => import('@/views/admin/AdminDashboardView.vue'), meta: { title: '平台数据看板', requiresAuth: true, portal: 'admin' } },
      { path: 'goods', name: 'AdminGoods', component: () => import('@/views/admin/AdminGoodsView.vue'), meta: { title: '商品管理与审核', requiresAuth: true, portal: 'admin' } },
      { path: 'categories', name: 'AdminCategories', component: () => import('@/views/admin/AdminCategoriesView.vue'), meta: { title: '商品分类管理', requiresAuth: true, portal: 'admin' } },
      { path: 'brands', name: 'AdminBrands', component: () => import('@/views/admin/AdminBrandsView.vue'), meta: { title: '品牌管理', requiresAuth: true, portal: 'admin' } },
      { path: 'shops', name: 'AdminShops', component: () => import('@/views/admin/AdminShopsView.vue'), meta: { title: '店铺与入驻审核', requiresAuth: true, portal: 'admin' } },
      { path: 'orders', name: 'AdminOrders', component: () => import('@/views/admin/AdminOrdersView.vue'), meta: { title: '全平台订单监管', requiresAuth: true, portal: 'admin' } },
      { path: 'after-sales', name: 'AdminAfterSales', component: () => import('@/views/admin/AdminAfterSaleView.vue'), meta: { title: '售后监管', requiresAuth: true, portal: 'admin' } },
      { path: 'marketing', name: 'AdminMarketing', component: () => import('@/views/admin/AdminMarketingView.vue'), meta: { title: '营销与首页装修', requiresAuth: true, portal: 'admin' } },
      { path: 'users', name: 'AdminUsers', component: () => import('@/views/admin/AdminUsersView.vue'), meta: { title: '会员与用户管理', requiresAuth: true, portal: 'admin' } }
    ]
  },

  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to, _from, next) => {
  if (to.meta.title) {
    document.title = String(to.meta.title)
  }
  if (to.meta.requiresAuth) {
    const authStore = useAuthStore()
    const portal = (to.meta.portal as 'buyer' | 'seller' | 'admin') || 'buyer'
    if (!authStore.isLoggedIn(portal)) {
      if (portal === 'admin') {
        return next({ path: '/admin/login', query: { redirect: to.fullPath } })
      }
      if (portal === 'seller') {
        return next({ path: '/seller/login', query: { redirect: to.fullPath } })
      }
      return next({ path: '/login', query: { redirect: to.fullPath } })
    }
  }
  next()
})

export default router
