import { createRouter, createWebHistory } from 'vue-router'
import LoginPage from '../views/LoginPage.vue'
import RegisterPage from '../views/RegisterPage.vue'
import DashboardPage from '../views/DashboardPage.vue'
import ClientListPage from '../views/ClientListPage.vue'
import CaseListPage from '../views/CaseListPage.vue'
import ConsultationPage from '../views/ConsultationPage.vue'
import FileManagementPage from '../views/FileManagementPage.vue'
import ProfilePage from '../views/ProfilePage.vue'
import { useUserStore } from '../store'
import { ElMessage } from 'element-plus'

const routes = [
  { path: '/login', component: LoginPage, meta: { public: true } },
  { path: '/register', component: RegisterPage, meta: { public: true } },
  { path: '/', component: DashboardPage, meta: { requiresAuth: true } },
  { path: '/clients', component: ClientListPage, meta: { requiresAuth: true, allowedRoles: ['ADMIN', 'LAWYER'] } },
  { path: '/cases', component: CaseListPage, meta: { requiresAuth: true } },
  { path: '/consultation', component: ConsultationPage, meta: { requiresAuth: true } },
  { path: '/files', component: FileManagementPage, meta: { requiresAuth: true } },
  { path: '/profile', component: ProfilePage, meta: { requiresAuth: true } },
  // { path: '/users', component: UserListPage, meta: { requiresAuth: true, allowedRoles: ['ADMIN'] } },  // 管理员专属
]
const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const store = useUserStore()
  // 从store或localStorage获取token
  const token = store.token || localStorage.getItem('token')
  
  // 如果store中没有user但localStorage中有token，尝试恢复user信息
  if (!store.user && token) {
    try {
      const storedUser = localStorage.getItem('user')
      if (storedUser) {
        store.setUser(JSON.parse(storedUser))
      }
    } catch (e) {
      console.warn('恢复用户信息失败:', e)
    }
  }

  // 公开页面直接放行
  if (to.meta.public) {
    if (token && (to.path === '/login' || to.path === '/register')) {
      next('/')  // 已登录访问登录/注册 → 跳首页
    } else {
      next()
    }
  } else if (to.meta.requiresAuth) {
    if (!token) {
      console.warn('路由守卫: 未找到token，跳转到登录页')
      next('/login')  // 未登录 → 跳登录
    } else if (to.meta.allowedRoles && !to.meta.allowedRoles.includes(store.user?.role)) {
      ElMessage.error('无权限访问该页面')
      next('/')  // 无角色权限 → 跳首页
    } else {
      // token存在，允许访问
      next()
    }
  } else {
    next()
  }
})

export default router