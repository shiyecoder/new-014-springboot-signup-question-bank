import { reactive } from 'vue'
import * as api from '@/api'

/**
 * 轻量全局登录态（不引入 Pinia，减少依赖）
 * 角色 → 首页映射供路由守卫使用
 */
const HOME_BY_ROLE = {
  ADMIN: '/admin/dashboard',
  AUDITOR: '/auditor/pending',
  CANDIDATE: '/portal/home'
}

export const state = reactive({
  token: localStorage.getItem('token') || '',
  userInfo: JSON.parse(localStorage.getItem('userInfo') || 'null'),
  menus: [],
  loaded: false
})

export function homePath(role) {
  return HOME_BY_ROLE[role] || '/portal/home'
}

export function setSession(token, userInfo) {
  state.token = token
  state.userInfo = userInfo
  localStorage.setItem('token', token)
  localStorage.setItem('userInfo', JSON.stringify(userInfo))
}

export async function doLogin(username, password) {
  const data = await api.login({ username, password })
  setSession(data.token, data.userInfo)
  state.menus = data.menus || []
  state.loaded = true
  return data
}

export async function loadMenus() {
  if (state.menus.length) return state.menus
  state.menus = (await api.getMenuRoutes()) || []
  return state.menus
}

export async function refreshProfile() {
  const info = await api.getProfile()
  state.userInfo = info.userInfo
  state.menus = info.menus || state.menus
  localStorage.setItem('userInfo', JSON.stringify(info.userInfo))
  return info
}

export function clearSession() {
  state.token = ''
  state.userInfo = null
  state.menus = []
  state.loaded = false
  localStorage.removeItem('token')
  localStorage.removeItem('userInfo')
}
