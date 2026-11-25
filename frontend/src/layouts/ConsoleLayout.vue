<template>
  <div class="shell">
    <aside class="side">
      <div class="brand"><i>{{ brandMark }}</i>{{ brandText }}</div>
      <template v-for="group in groups" :key="group.label">
        <div class="grp">{{ group.label }}</div>
        <router-link v-for="item in group.items" :key="item.path" :to="item.path"
                     :class="{ on: route.path === item.path }">
          <b></b>{{ item.name }}
          <span v-if="item.name === '待审报名' && badge" class="badge">{{ badge }}</span>
        </router-link>
      </template>
      <div class="side-foot"><router-link to="/account" :class="{ on: route.path === '/account' }">个人信息</router-link></div>
    </aside>
    <div class="main">
      <div class="topbar">
        <div class="crumb muted small">{{ currentGroup }} / {{ currentName }}</div>
        <div class="row">
          <span class="role">{{ roleText }}</span>
          <el-avatar :size="30" :src="avatar">{{ initial }}</el-avatar>
          <span class="small">{{ realName }}</span>
          <el-button link size="small" @click="onLogout">退出</el-button>
        </div>
      </div>
      <div class="content"><router-view /></div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { state, clearSession } from '@/store/user'
import { getAuditStats } from '@/api'
import { ROLE_TEXT } from '@/utils/format'

/**
 * 机构管理端与审核工作台共用的控制台骨架：
 * 深靛蓝侧栏 + 顶栏 + 内容区，菜单按角色从后端动态下发，未取到时用本地兜底
 */
const route = useRoute()
const router = useRouter()
const badge = ref(0)

const roleCode = computed(() => (state.userInfo && state.userInfo.roleCode) || 'ADMIN')
const isAdmin = computed(() => roleCode.value === 'ADMIN')
const brandMark = computed(() => (isAdmin.value ? '考' : '审'))
const brandText = computed(() => (isAdmin.value ? '职考通 · 机构管理' : '职考通 · 审核台'))
const roleText = computed(() => ROLE_TEXT[roleCode.value] || '用户')
const realName = computed(() => (state.userInfo && state.userInfo.realName) || '用户')
const avatar = computed(() => (state.userInfo && state.userInfo.avatar) || undefined)
const initial = computed(() => realName.value[0])

const ADMIN_FALLBACK = [
  { label: '总览', items: [{ name: '数据看板', path: '/admin/dashboard' }] },
  {
    label: '考务',
    items: [
      { name: '考试计划', path: '/admin/plans' },
      { name: '报名管理', path: '/admin/registrations' },
      { name: '成绩管理', path: '/admin/scores' },
      { name: '通过率统计', path: '/admin/passrate' }
    ]
  },
  { label: '题库', items: [{ name: '题目维护', path: '/admin/questions' }] },
  {
    label: '系统',
    items: [
      { name: '用户管理', path: '/admin/users' },
      { name: '角色管理', path: '/admin/roles' },
      { name: '菜单管理', path: '/admin/menus' },
      { name: '公告通知', path: '/admin/notices' },
      { name: '操作日志', path: '/admin/logs' }
    ]
  }
]

const AUDITOR_FALLBACK = [
  { label: '考试审核', items: [{ name: '待审报名', path: '/auditor/pending' }, { name: '已审记录', path: '/auditor/done' }] },
  { label: '成绩处理', items: [{ name: '成绩导入', path: '/auditor/score-import' }, { name: '成绩复核', path: '/auditor/score-review' }] },
  { label: '其他', items: [{ name: '公告通知', path: '/auditor/notices' }] }
]

const groups = computed(() => {
  const menus = state.menus || []
  if (!menus.length) return isAdmin.value ? ADMIN_FALLBACK : AUDITOR_FALLBACK
  const out = []
  menus.forEach((m) => {
    if (m.path === '/account') return
    if (m.children && m.children.length) {
      out.push({ label: m.name, items: m.children.filter((c) => c.path).map((c) => ({ name: c.name, path: c.path })) })
    }
  })
  return out.length ? out : (isAdmin.value ? ADMIN_FALLBACK : AUDITOR_FALLBACK)
})

const currentName = computed(() => {
  for (const g of groups.value) {
    const hit = g.items.find((i) => i.path === route.path)
    if (hit) return hit.name
  }
  return '个人信息'
})
const currentGroup = computed(() => {
  for (const g of groups.value) {
    if (g.items.some((i) => i.path === route.path)) return g.label
  }
  return '账号'
})

function onLogout() {
  clearSession()
  router.push('/login')
}

onMounted(async () => {
  if (isAdmin.value) return
  try {
    const data = await getAuditStats()
    badge.value = data.pending || 0
  } catch (e) {
    badge.value = 0
  }
})
</script>

<style scoped>
.shell { display: flex; min-height: 100vh; }
.side {
  width: 222px; flex-shrink: 0; background: linear-gradient(180deg, #0e1b33, #14243f);
  padding: 16px 0 60px; position: relative;
}
.brand { display: flex; align-items: center; gap: 9px; color: #fff; font-size: 14.5px; font-weight: 700; padding: 0 18px 16px; }
.brand i {
  width: 26px; height: 26px; border-radius: 8px; background: rgba(255, 255, 255, 0.16);
  display: grid; place-items: center; font-style: normal; font-size: 12px;
}
.grp { font-size: 11px; letter-spacing: 0.06em; color: #6b7f9e; padding: 14px 20px 6px; }
.side a {
  display: flex; align-items: center; gap: 9px; padding: 9px 20px; color: #b9c7de;
  font-size: 13.5px; border-left: 3px solid transparent;
}
.side a:hover { background: rgba(255, 255, 255, 0.06); }
.side a.on { background: rgba(255, 255, 255, 0.1); color: #fff; border-color: #4c7be0; }
.side a b { width: 6px; height: 6px; border-radius: 2px; background: #4c7be0; display: inline-block; }
.badge {
  margin-left: auto; background: var(--accent); color: #fff; border-radius: 9px;
  font-size: 11px; padding: 0 6px; line-height: 17px;
}
.side-foot { position: absolute; bottom: 0; left: 0; right: 0; border-top: 1px solid rgba(255, 255, 255, 0.08); }
.main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.topbar {
  height: 58px; background: #fff; border-bottom: 1px solid var(--line);
  display: flex; align-items: center; justify-content: space-between; padding: 0 24px;
}
.role { background: var(--primary-soft); color: var(--primary); border-radius: 6px; font-size: 11.5px; padding: 2px 8px; }
.content { flex: 1; padding: 18px 24px 28px; overflow: auto; }
</style>
