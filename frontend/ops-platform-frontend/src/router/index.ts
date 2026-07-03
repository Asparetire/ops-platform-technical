import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { getToken } from '@/utils/auth'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/Login.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    component: () => import('@/layout/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/dashboard/Dashboard.vue'), meta: { title: '首页看板', icon: 'Odometer', permission: 'dashboard:view' } },
      { path: 'sites', name: 'SiteList', component: () => import('@/views/site/SiteList.vue'), meta: { title: '站点管理', icon: 'Location', permission: 'site:list' } },
      { path: 'devices', name: 'DeviceList', component: () => import('@/views/device/DeviceList.vue'), meta: { title: '设备资产', icon: 'Cpu', permission: 'device:list' } },
      { path: 'devices/:id', name: 'DeviceDetail', component: () => import('@/views/device/DeviceDetail.vue'), meta: { title: '设备详情', hidden: true } },
      { path: 'metrics', name: 'MetricList', component: () => import('@/views/metric/MetricList.vue'), meta: { title: '监控数据', icon: 'TrendCharts', permission: 'metric:list' } },
      { path: 'alarm/rules', name: 'AlarmRuleList', component: () => import('@/views/alarm/AlarmRuleList.vue'), meta: { title: '告警规则', icon: 'SetUp', permission: 'alarm:rule:list' } },
      { path: 'alarm/records', name: 'AlarmRecordList', component: () => import('@/views/alarm/AlarmRecordList.vue'), meta: { title: '告警记录', icon: 'BellFilled', permission: 'alarm:record:list' } },
      { path: 'work-orders', name: 'WorkOrderList', component: () => import('@/views/workorder/WorkOrderList.vue'), meta: { title: '工单管理', icon: 'Tickets', permission: 'workorder:list' } },
      { path: 'work-orders/:id', name: 'WorkOrderDetail', component: () => import('@/views/workorder/WorkOrderDetail.vue'), meta: { title: '工单详情', hidden: true } },
      { path: 'knowledge', name: 'KnowledgeBase', component: () => import('@/views/knowledge/KnowledgeBase.vue'), meta: { title: 'AI 知识库', icon: 'Collection', permission: 'knowledge:query' } },
      { path: 'users', name: 'UserList', component: () => import('@/views/user/UserList.vue'), meta: { title: '用户管理', icon: 'User', permission: 'user:list' } },
      { path: 'audit-logs', name: 'AuditLogList', component: () => import('@/views/audit/AuditLogList.vue'), meta: { title: '操作审计', icon: 'Document', permission: 'audit:view' } }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/NotFound.vue'),
    meta: { title: '404', public: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

const WHITE_LIST = ['/login', '/404']

router.beforeEach(async (to, _from, next) => {
  document.title = `${to.meta.title || '系统'} - 设备运维平台`
  const token = getToken()
  if (!token) {
    if (to.meta.public || WHITE_LIST.includes(to.path)) {
      return next()
    }
    return next(`/login?redirect=${encodeURIComponent(to.fullPath)}`)
  }
  const authStore = useAuthStore()
  if (!authStore.profile) {
    try {
      await authStore.fetchProfile()
    } catch {
      authStore.logout()
      return next('/login')
    }
  }
  const permission = to.meta.permission as string | undefined
  if (permission && !authStore.hasPermission(permission)) {
    return next('/dashboard')
  }
  next()
})

export default router
