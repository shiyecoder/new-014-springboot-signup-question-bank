<template>
  <div>
    <div class="page-head">
      <div>
        <h2>用户管理</h2>
        <div class="sub">考生由前台自助注册，审核员与机构管理员由本页维护；被禁用账号立即无法登录</div>
      </div>
      <el-button type="primary" @click="openCreate">新增员工账号</el-button>
    </div>

    <div class="filters">
      <el-select v-model="roleCode" placeholder="全部角色" clearable @change="search">
        <el-option label="机构管理员" value="ADMIN" />
        <el-option label="审核员" value="AUDITOR" />
        <el-option label="考生" value="CANDIDATE" />
      </el-select>
      <el-input v-model="keyword" placeholder="账号 / 姓名 / 手机号" clearable @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="panel" style="padding: 0">
      <el-table :data="list" style="width: 100%">
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <div class="row">
              <el-avatar :size="34" :src="row.avatar" />
              <div>
                <div class="cell-title">{{ row.realName || row.username }}</div>
                <div class="small muted mono">{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" min-width="126" />
        <el-table-column label="角色" min-width="110">
          <template #default="{ row }">
            <el-tag size="small" effect="plain"
                    :type="row.roleCode === 'ADMIN' ? 'danger' : row.roleCode === 'AUDITOR' ? 'warning' : 'primary'">
              {{ row.roleName || ROLE_TEXT[row.roleCode] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="86">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="lastLoginAt" label="最近登录" min-width="150" />
        <el-table-column prop="createTime" label="注册日期" min-width="110" />
        <el-table-column label="操作" min-width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link :type="row.status === 1 ? 'warning' : 'success'" @click="toggle(row)">
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!list.length" description="没有符合条件的用户" :image-size="80" />
      <div class="pager" style="padding: 0 16px 14px">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="page" v-model:page-size="size" :page-sizes="[10, 20, 50]"
                       @current-change="load" @size-change="search" />
      </div>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑账号' : '新增员工账号'" width="540px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="登录账号" required>
          <el-input v-model="form.username" :disabled="!!form.id" placeholder="字母或数字，创建后不可修改" />
        </el-form-item>
        <el-form-item v-if="!form.id" label="初始密码">
          <el-input v-model="form.password" placeholder="留空默认为 123456" show-password />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="form.realName" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" placeholder="11 位手机号" />
        </el-form-item>
        <el-form-item label="角色" required>
          <el-select v-model="form.roleCode" style="width: 100%">
            <el-option label="机构管理员" value="ADMIN" />
            <el-option label="审核员" value="AUDITOR" />
            <el-option label="考生" value="CANDIDATE" />
          </el-select>
        </el-form-item>
        <el-form-item label="头像">
          <div class="row">
            <el-upload :show-file-list="false" :before-upload="doUpload" accept="image/*">
              <el-button>上传头像</el-button>
            </el-upload>
            <el-avatar :size="42" :src="form.avatar" />
          </div>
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
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createUser, deleteUser, getUsers, toggleUser, updateUser, uploadFile } from '@/api'
import { ROLE_TEXT } from '@/utils/format'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const roleCode = ref('')
const keyword = ref('')
const dialog = ref(false)
const saving = ref(false)
const form = ref(emptyForm())

function emptyForm() {
  return {
    id: null, username: '', password: '', realName: '', phone: '',
    roleCode: 'AUDITOR', avatar: '/uploads/seed/avatar/04.jpg'
  }
}

async function load() {
  const data = await getUsers({
    page: page.value, size: size.value,
    roleCode: roleCode.value || undefined,
    keyword: keyword.value || undefined
  })
  list.value = data.records || []
  total.value = data.total || 0
}

function search() {
  page.value = 1
  load()
}

function reset() {
  roleCode.value = ''
  keyword.value = ''
  search()
}

function openCreate() {
  form.value = emptyForm()
  dialog.value = true
}

function openEdit(row) {
  form.value = {
    id: row.id, username: row.username, password: '', realName: row.realName,
    phone: row.phone, roleCode: row.roleCode, avatar: row.avatar
  }
  dialog.value = true
}

async function doUpload(file) {
  try {
    const data = await uploadFile(file, 'avatar')
    form.value.avatar = data.url || data.path
    ElMessage.success('头像已上传')
  } catch (e) {
    /* 拦截器已提示 */
  }
  return false
}

async function save() {
  const f = form.value
  if (!f.id && !f.username.trim()) {
    ElMessage.warning('登录账号不能为空')
    return
  }
  saving.value = true
  try {
    if (f.id) {
      await updateUser(f.id, { realName: f.realName, phone: f.phone, roleCode: f.roleCode })
      ElMessage.success('已保存修改')
    } else {
      await createUser(f)
      ElMessage.success('账号已创建')
    }
    dialog.value = false
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  const next = row.status === 1 ? 0 : 1
  try {
    await ElMessageBox.confirm(
      next === 0 ? `禁用后「${row.realName || row.username}」将立即无法登录，确认？` : `确认启用该账号？`,
      next === 0 ? '禁用账号' : '启用账号', { type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await toggleUser(row.id, next)
    ElMessage.success(next === 1 ? '已启用' : '已禁用')
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确认删除账号「${row.username}」？该操作不可撤销。`, '删除账号', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteUser(row.id)
    ElMessage.success('已删除')
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  }
}

onMounted(load)
</script>

<style scoped>
.cell-title { font-size: 13.5px; color: var(--ink); font-weight: 500; line-height: 1.4; }
</style>
