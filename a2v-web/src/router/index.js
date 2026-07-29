import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/store/auth'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false, layout: 'blank' }
  },
  {
    path: '/',
    redirect: '/dashboard'
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: () => import('@/views/Dashboard.vue'),
    meta: { requiresAuth: true, title: '台账看板' }
  },
  {
    path: '/order/new',
    name: 'OrderCreate',
    component: () => import('@/views/OrderCreate.vue'),
    meta: { requiresAuth: true, roles: ['ADMIN', 'EDITOR'], title: '新建订单' }
  },
  {
    path: '/order/:id',
    name: 'OrderDetail',
    component: () => import('@/views/OrderDetail.vue'),
    meta: { requiresAuth: true, title: '订单详情' },
    props: true
  },
  {
    path: '/settings/cpa-versions',
    name: 'CpaVersionManagement',
    component: () => import('@/views/CpaVersionList.vue'),
    meta: { requiresAuth: true, roles: ['ADMIN', 'EDITOR'], title: 'CPA 版本管理' }
  },
  {
    path: '/settings/users',
    name: 'UserManagement',
    component: () => import('@/views/UserManagement.vue'),
    meta: { requiresAuth: true, roles: ['ADMIN', 'EDITOR'], title: '用户管理' }
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const authStore = useAuthStore()

  if (to.meta.requiresAuth && !authStore.isLoggedIn) {
    return next({ name: 'Login', query: { redirect: to.fullPath } })
  }

  if (to.name === 'Login' && authStore.isLoggedIn) {
    return next({ name: 'Dashboard' })
  }

  if (to.meta.roles && !to.meta.roles.includes(authStore.userInfo?.role)) {
    return next({ name: 'Dashboard' })
  }

  next()
})

export default router
