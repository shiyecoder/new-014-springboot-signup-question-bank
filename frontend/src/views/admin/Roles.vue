<template>
  <div>
    <div class="page-head">
      <div>
        <h2>角色管理</h2>
        <div class="sub">三类角色各自可见的菜单在此分配，保存后对应角色重新登录即生效</div>
      </div>
    </div>

    <el-alert type="info" :closable="false" show-icon style="margin-bottom: 14px"
              title="角色说明：机构管理员拥有全量业务权限；审核员仅可审核报名、导入与复核成绩；考生仅可使用前台门户与练习模块。" />

    <div class="role-grid">
      <div v-for="r in roles" :key="r.id" class="panel role-card">
        <div class="row">
          <div class="role-badge" :class="r.code.toLowerCase()">{{ r.name.slice(0, 1) }}</div>
          <div>
            <div class="role-name">{{ r.name }}</div>
            <div class="small muted mono">{{ r.code }}</div>
          </div>
          <span class="spacer"></span>
          <el-tag size="small" effect="plain" type="info">{{ r.userCount }} 人</el-tag>
        </div>
        <div class="role-desc small">{{ r.remark || '暂无说明' }}</div>
        <div class="role-meta small muted">
          已授权菜单 <b class="mono" style="color: var(--ink)">{{ r.menuCount }}</b> 项
        </div>
        <el-button type="primary" plain style="width: 100%" @click="openAssign(r)">分配菜单</el-button>
      </div>
    </div>

    <div class="panel" style="margin-top: 14px">
      <div class="panel-title">权限矩阵</div>
      <el-table :data="roles" style="width: 100%">
        <el-table-column prop="name" label="角色" min-width="130" />
        <el-table-column prop="code" label="角色编码" min-width="130" />
        <el-table-column label="权限标识" min-width="330">
          <template #default="{ row }">
            <div class="perm">
              <el-tag v-for="p in perms(row.permissions).slice(0, 4)" :key="p" size="small" effect="plain"
                      type="info" class="mono">{{ p }}</el-tag>
              <span v-if="perms(row.permissions).length > 4" class="small muted">
                +{{ perms(row.permissions).length - 4 }}
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="职责说明" min-width="360" show-overflow-tooltip />
        <el-table-column label="用户数" min-width="90">
          <template #default="{ row }"><span class="mono">{{ row.userCount }}</span></template>
        </el-table-column>
        <el-table-column label="菜单数" min-width="90">
          <template #default="{ row }"><span class="mono">{{ row.menuCount }}</span></template>
        </el-table-column>
      </el-table>
    </div>

    <el-drawer v-model="drawer" :title="`为「${assignRole.name || ''}」分配菜单`" size="480px">
      <el-alert type="warning" :closable="false" show-icon style="margin-bottom: 12px"
                title="菜单管理项固定保留给机构管理员，不在本列表中出现，避免角色越权修改菜单树。" />
      <div class="row" style="margin-bottom: 10px">
        <el-button size="small" @click="checkAll(true)">全选</el-button>
        <el-button size="small" @click="checkAll(false)">全不选</el-button>
        <span class="spacer"></span>
        <span class="small muted">已选 {{ checkedCount }} 项</span>
      </div>
      <el-tree ref="treeRef" :data="tree" node-key="id" show-checkbox default-expand-all
               :props="{ label: 'name', children: 'children' }" :default-checked-keys="checkedKeys"
               @check="onCheck">
        <template #default="{ data }">
          <span class="tree-node">
            <span>{{ data.name }}</span>
            <span v-if="data.path" class="small muted mono">{{ data.path }}</span>
          </span>
        </template>
      </el-tree>
      <div class="drawer-footer">
        <el-button @click="drawer = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveAssign">保存授权</el-button>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getAssignTree, getRoleMenus, getRoles, saveRoleMenus } from '@/api'
import { state } from '@/store/user'

const roles = ref([])
const tree = ref([])
const drawer = ref(false)
const assignRole = ref({})
const checkedKeys = ref([])
const checkedCount = ref(0)
const saving = ref(false)
const treeRef = ref(null)

/** 去掉空 children，避免 el-tree 渲染出无意义的展开箭头 */
function prune(list) {
  return (list || []).map((n) => {
    const kids = prune(n.children)
    const node = { ...n }
    if (kids.length) node.children = kids
    else delete node.children
    return node
  })
}

async function load() {
  roles.value = await getRoles()
}

async function openAssign(role) {
  assignRole.value = role
  const [treeData, ids] = await Promise.all([getAssignTree(), getRoleMenus(role.id)])
  tree.value = prune(treeData)
  checkedKeys.value = ids || []
  checkedCount.value = checkedKeys.value.length
  drawer.value = true
}

function onCheck() {
  checkedCount.value = treeRef.value ? treeRef.value.getCheckedKeys().length : 0
}

function checkAll(on) {
  if (!treeRef.value) return
  treeRef.value.setCheckedKeys(on ? allIds(tree.value) : [])
  onCheck()
}

function allIds(nodes) {
  const out = []
  const walk = (arr) => arr.forEach((n) => {
    out.push(n.id)
    if (n.children) walk(n.children)
  })
  walk(nodes)
  return out
}

async function saveAssign() {
  const ids = treeRef.value ? treeRef.value.getCheckedKeys() : []
  saving.value = true
  try {
    await saveRoleMenus(assignRole.value.id, ids)
    ElMessage.success('授权已保存，对应角色重新登录后生效')
    drawer.value = false
    await load()
    if (state.userInfo && state.userInfo.roleCode === assignRole.value.code) {
      state.menus = []
      state.loaded = false
    }
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    saving.value = false
  }
}

const totalMenus = computed(() => allIds(tree.value).length)

/** 权限标识在库里存的是 JSON 数组字符串，这里解析成可读标签 */
function perms(raw) {
  if (!raw) return []
  try {
    const arr = JSON.parse(raw)
    return Array.isArray(arr) ? arr : []
  } catch (e) {
    return String(raw).split(',')
  }
}

onMounted(load)
</script>

<style scoped>
.role-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; }
.role-card { display: flex; flex-direction: column; gap: 10px; }
.role-badge {
  width: 40px; height: 40px; border-radius: 12px; display: flex; align-items: center; justify-content: center;
  font-size: 17px; font-weight: 700; color: #fff; background: var(--primary); flex: 0 0 auto;
}
.role-badge.auditor { background: var(--accent); }
.role-badge.candidate { background: #6b7a90; }
.role-name { font-size: 15px; font-weight: 600; color: var(--ink); }
.role-desc { color: var(--text); line-height: 1.6; min-height: 42px; }
.role-meta { border-top: 1px dashed var(--line); padding-top: 8px; }
.panel-title { font-size: 13.5px; font-weight: 600; color: var(--ink); margin-bottom: 10px; }
.tree-node { display: flex; align-items: center; gap: 10px; }
.perm { display: flex; flex-wrap: wrap; gap: 6px; align-items: center; }
.drawer-footer {
  position: sticky; bottom: 0; background: #fff; padding-top: 12px; margin-top: 12px;
  display: flex; justify-content: flex-end; gap: 10px; border-top: 1px solid var(--line);
}
</style>
