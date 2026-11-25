<template>
  <div class="portal">
    <header class="nav">
      <div class="logo" @click="$router.push('/portal/home')"><i>证</i>职考通</div>
      <nav>
        <router-link to="/portal/home" :class="{ on: route.path === '/portal/home' }">首页</router-link>
        <router-link v-for="item in navItems" :key="item.path" :to="item.path"
                     :class="{ on: route.path === item.path }">{{ item.name }}</router-link>
      </nav>
      <span class="spacer"></span>
      <div class="row small">
        <router-link to="/portal/notices" class="muted">公告</router-link>
        <el-badge :value="pending" :hidden="!pending" :offset="[-2, 2]">
          <router-link to="/portal/registrations" class="muted">待办</router-link>
        </el-badge>
        <el-dropdown @command="onCommand">
          <div class="row" style="cursor: pointer; gap: 8px">
            <el-avatar :size="30" :src="avatar">{{ initial }}</el-avatar>
            <span>{{ realName }}</span>
            <span class="tag">考生</span>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="account">个人信息</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>
    <main class="wrap"><router-view /></main>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { state, clearSession } from '@/store/user'
import { getMyRegistrations } from '@/api'

const route = useRoute()
const router = useRouter()
const pending = ref(0)

const realName = computed(() => (state.userInfo && state.userInfo.realName) || '考生')
const avatar = computed(() => (state.userInfo && state.userInfo.avatar) || undefined)
const initial = computed(() => realName.value[0])

/** 侧边栏来自后端动态菜单；没拿到时用兜底文案，保证页面不空白 */
const navItems = computed(() => {
  const menus = state.menus || []
  if (!menus.length) {
    return [
      { name: '考试计划', path: '/portal/plans' },
      { name: '我的报名', path: '/portal/registrations' },
      { name: '题库练习', path: '/portal/practice' },
      { name: '错题本', path: '/portal/wrong' },
      { name: '模拟考试', path: '/portal/mock' },
      { name: '我的成绩', path: '/portal/scores' }
    ]
  }
  const out = []
  menus.forEach((m) => {
    if (m.children && m.children.length) {
      m.children.filter((c) => c.path).forEach((c) => out.push({ name: c.name, path: c.path }))
    }
  })
  return out.filter((i) => i.path !== '/account' && i.path !== '/portal/notices').slice(0, 7)
})

async function loadPending() {
  try {
    const data = await getMyRegistrations({ page: 1, size: 50 })
    const list = data.records || []
    pending.value = list.filter((r) => r.auditStatus === 2 || (r.auditStatus === 1 && r.payStatus === 0)).length
  } catch (e) {
    pending.value = 0
  }
}

function onCommand(cmd) {
  if (cmd === 'account') router.push('/account')
  if (cmd === 'logout') {
    clearSession()
    router.push('/login')
  }
}

onMounted(loadPending)
</script>

<style scoped>
.portal { min-height: 100vh; background: var(--bg); }
.nav {
  height: 56px; background: #fff; border-bottom: 1px solid var(--line);
  display: flex; align-items: center; gap: 26px; padding: 0 40px;
  position: sticky; top: 0; z-index: 10;
}
.logo { display: flex; align-items: center; gap: 9px; font-weight: 700; color: var(--ink); cursor: pointer; }
.logo i {
  width: 26px; height: 26px; border-radius: 8px; background: var(--primary);
  color: #fff; display: grid; place-items: center; font-style: normal; font-size: 12px;
}
.nav nav { display: flex; gap: 22px; }
.nav nav a { font-size: 13.5px; color: #4c5f7d; padding: 4px 0; border-bottom: 2px solid transparent; }
.nav nav a.on { color: var(--primary); font-weight: 600; border-color: var(--primary); }
.tag {
  background: var(--primary-soft); color: var(--primary); border-radius: 6px;
  font-size: 11.5px; padding: 1px 7px;
}
.wrap { max-width: 1180px; margin: 0 auto; padding: 20px 24px 40px; }
</style>
