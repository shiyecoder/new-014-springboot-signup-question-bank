<template>
  <div>
    <div class="page-head">
      <div>
        <h2>菜单管理</h2>
        <div class="sub">维护侧边栏导航结构，调整排序或隐藏入口；菜单项需在「角色管理」中授权后才会下发</div>
      </div>
      <el-button type="primary" @click="openCreate(null)">新增一级菜单</el-button>
    </div>

    <div class="panel" style="padding: 0">
      <el-table :data="tree" row-key="id" :tree-props="{ children: 'children' }" style="width: 100%"
                default-expand-all>
        <el-table-column label="菜单名称" min-width="230">
          <template #default="{ row }">
            <span class="menu-name" :class="{ root: !row.path }">{{ row.name }}</span>
          </template>
        </el-table-column>
        <el-table-column label="路由地址" min-width="230">
          <template #default="{ row }">
            <span v-if="row.path" class="mono small">{{ row.path }}</span>
            <span v-else class="small muted">目录节点</span>
          </template>
        </el-table-column>
        <el-table-column label="图标标识" min-width="120">
          <template #default="{ row }">
            <el-tag size="small" type="info" effect="plain">{{ row.icon || '—' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="排序" min-width="80">
          <template #default="{ row }"><span class="mono">{{ row.sort }}</span></template>
        </el-table-column>
        <el-table-column label="可见" min-width="88">
          <template #default="{ row }">
            <el-tag size="small" :type="row.visible === 1 ? 'success' : 'info'">
              {{ row.visible === 1 ? '显示' : '隐藏' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="220" fixed="right">
          <template #default="{ row }">
            <el-button v-if="!row.path" link type="primary" @click="openCreate(row)">新增子菜单</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!tree.length" description="菜单树为空" :image-size="80" />
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑菜单' : '新增菜单'" width="520px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="上级菜单">
          <el-select v-model="form.parentId" style="width: 100%">
            <el-option label="顶级菜单（目录）" :value="0" />
            <el-option v-for="p in parents" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="菜单名称" required>
          <el-input v-model="form.name" placeholder="如 考试计划" />
        </el-form-item>
        <el-form-item label="路由地址">
          <el-input v-model="form.path" placeholder="如 /admin/plans；目录节点留空" />
        </el-form-item>
        <el-form-item label="图标标识">
          <el-select v-model="form.icon" style="width: 100%" filterable allow-create default-first-option>
            <el-option v-for="i in icons" :key="i" :label="i" :value="i" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="1" :max="99" style="width: 100%" />
        </el-form-item>
        <el-form-item label="是否可见">
          <el-switch v-model="form.visible" :active-value="1" :inactive-value="0"
                     active-text="显示" inactive-text="隐藏" inline-prompt />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createMenu, deleteMenu, getMenuTree, updateMenu } from '@/api'

const icons = ['chart', 'plan', 'user', 'award', 'book', 'menu', 'lock', 'flag', 'file', 'check', 'setting']
const tree = ref([])
const dialog = ref(false)
const saving = ref(false)
const form = ref(emptyForm())

const parents = computed(() => tree.value.filter((n) => !n.path))

function emptyForm() {
  return { id: null, parentId: 0, name: '', path: '', icon: 'file', sort: 1, visible: 1 }
}

/** 空 children 会让树表格多出一列空白展开箭头，这里直接剔除 */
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
  tree.value = prune(await getMenuTree())
}

function openCreate(parent) {
  form.value = emptyForm()
  form.value.parentId = parent ? parent.id : 0
  dialog.value = true
}

function openEdit(row) {
  form.value = {
    id: row.id, parentId: row.parentId || 0, name: row.name, path: row.path || '',
    icon: row.icon || 'file', sort: row.sort || 1, visible: row.visible
  }
  dialog.value = true
}

async function save() {
  if (!form.value.name.trim()) {
    ElMessage.warning('菜单名称不能为空')
    return
  }
  if (form.value.parentId !== 0 && !form.value.path.trim()) {
    ElMessage.warning('子菜单需要填写路由地址')
    return
  }
  saving.value = true
  const payload = { ...form.value, path: form.value.path.trim() || null }
  try {
    if (payload.id) {
      await updateMenu(payload.id, payload)
      ElMessage.success('已保存修改')
    } else {
      await createMenu(payload)
      ElMessage.success('菜单已新增，请到角色管理中授权')
    }
    dialog.value = false
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确认删除菜单「${row.name}」？相关角色的授权会一并清除。`, '删除菜单',
      { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteMenu(row.id)
    ElMessage.success('已删除')
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  }
}

onMounted(load)
</script>

<style scoped>
.menu-name { font-size: 13.5px; color: var(--ink); }
.menu-name.root { font-weight: 600; }
</style>
