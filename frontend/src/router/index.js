import { createRouter, createWebHistory } from 'vue-router'
import { state, homePath, loadMenus } from '@/store/user'

const routes = [
  { path: '/', redirect: '/login' },
  { path: '/login', component: () => import('@/views/Login.vue'), meta: { public: true } },

  /* ---------------- 考生门户 ---------------- */
  {
    path: '/portal',
    component: () => import('@/layouts/PortalLayout.vue'),
    meta: { role: 'CANDIDATE' },
    children: [
      { path: '', redirect: '/portal/home' },
      { path: 'home', component: () => import('@/views/portal/Home.vue') },
      { path: 'plans', component: () => import('@/views/portal/Plans.vue') },
      { path: 'plan/:id', component: () => import('@/views/portal/PlanDetail.vue') },
      { path: 'registrations', component: () => import('@/views/portal/Registrations.vue') },
      { path: 'registration/:id', component: () => import('@/views/portal/RegistrationDetail.vue') },
      { path: 'practice', component: () => import('@/views/portal/Practice.vue') },
      { path: 'wrong', component: () => import('@/views/portal/WrongBook.vue') },
      { path: 'mock', component: () => import('@/views/portal/MockExam.vue') },
      { path: 'mock/:id', component: () => import('@/views/portal/MockRun.vue') },
      { path: 'scores', component: () => import('@/views/portal/Scores.vue') },
      { path: 'report', component: () => import('@/views/portal/Report.vue') },
      { path: 'notices', component: () => import('@/views/portal/Notices.vue') }
    ]
  },

  /* ---------------- 审核员工作台 ---------------- */
  {
    path: '/auditor',
    component: () => import('@/layouts/ConsoleLayout.vue'),
    meta: { role: 'AUDITOR' },
    children: [
      { path: '', redirect: '/auditor/pending' },
      { path: 'pending', component: () => import('@/views/auditor/Pending.vue') },
      { path: 'done', component: () => import('@/views/auditor/Done.vue') },
      { path: 'score-import', component: () => import('@/views/auditor/ScoreImport.vue') },
      { path: 'score-review', component: () => import('@/views/auditor/ScoreReview.vue') },
      { path: 'notices', component: () => import('@/views/portal/Notices.vue') }
    ]
  },

  /* ---------------- 机构管理端 ---------------- */
  {
    path: '/admin',
    component: () => import('@/layouts/ConsoleLayout.vue'),
    meta: { role: 'ADMIN' },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', component: () => import('@/views/admin/Dashboard.vue') },
      { path: 'plans', component: () => import('@/views/admin/Plans.vue') },
      { path: 'registrations', component: () => import('@/views/admin/Registrations.vue') },
      { path: 'questions', component: () => import('@/views/admin/Questions.vue') },
      { path: 'scores', component: () => import('@/views/admin/Scores.vue') },
      { path: 'passrate', component: () => import('@/views/admin/PassRate.vue') },
      { path: 'users', component: () => import('@/views/admin/Users.vue') },
      { path: 'roles', component: () => import('@/views/admin/Roles.vue') },
      { path: 'menus', component: () => import('@/views/admin/Menus.vue') },
      { path: 'notices', component: () => import('@/views/admin/Notices.vue') },
      { path: 'logs', component: () => import('@/views/admin/Logs.vue') }
    ]
  },

  /* ---------------- 通用个人信息 ---------------- */
  { path: '/account', component: () => import('@/views/common/Account.vue') },
  { path: '/:pathMatch(.*)*', redirect: '/login' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to) => {
  if (to.meta.public) return true
  if (!state.token) return '/login'
  const role = state.userInfo && state.userInfo.roleCode
  const need = to.matched.find((r) => r.meta && r.meta.role)
  if (need && need.meta.role !== role) {
    return homePath(role)
  }
  if (!state.loaded) {
    try {
      await loadMenus()
      state.loaded = true
    } catch (e) {
      /* 菜单加载失败不阻塞页面，布局里有兜底菜单 */
    }
  }
  return true
})

export default router
