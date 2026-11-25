<template>
  <div>
    <div class="page-head">
      <div>
        <h2>公告通知</h2>
        <div class="sub">发布考试安排、材料补正提醒等通知；草稿状态不下发到门户与审核台</div>
      </div>
      <el-button type="primary" @click="openCreate">发布公告</el-button>
    </div>

    <div class="filters">
      <el-select v-model="publishStatus" placeholder="全部状态" clearable @change="search">
        <el-option label="草稿" :value="0" />
        <el-option label="已发布" :value="1" />
        <el-option label="已下线" :value="2" />
      </el-select>
      <el-input v-model="keyword" placeholder="公告标题关键词" clearable @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="panel" style="padding: 0">
      <el-table :data="list" style="width: 100%">
        <el-table-column label="公告" min-width="420">
          <template #default="{ row }">
            <div class="row">
              <img v-if="row.cover" :src="row.cover" class="thumb" alt="公告配图" />
              <div>
                <div class="cell-title">{{ row.title }}</div>
                <div class="small muted ellipsis">{{ plain(row.content) }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="目标角色" min-width="130">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" type="info">
              {{ row.targetRole === 'CANDIDATE' ? '考生' : row.targetRole === 'AUDITOR' ? '审核员' : '全部角色' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="96">
          <template #default="{ row }">
            <el-tag size="small" :type="PUB[row.publishStatus].type">{{ PUB[row.publishStatus].text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="publishAt" label="发布时间" min-width="150" />
        <el-table-column prop="createTime" label="创建时间" min-width="150" />
        <el-table-column label="操作" min-width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="togglePublish(row)">
              {{ row.publishStatus === 1 ? '下线' : '发布' }}
            </el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!list.length" description="暂无公告" :image-size="80" />
      <div class="pager" style="padding: 0 16px 14px">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="page" v-model:page-size="size" :page-sizes="[10, 20, 50]"
                       @current-change="load" @size-change="search" />
      </div>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑公告' : '发布公告'" width="680px" top="7vh">
      <el-form :model="form" label-width="86px">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" placeholder="如 2026 年上半年认定考试准考证打印通知" />
        </el-form-item>
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="目标角色">
              <el-select v-model="form.targetRole" style="width: 100%">
                <el-option label="全部角色" value="ALL" />
                <el-option label="考生" value="CANDIDATE" />
                <el-option label="审核员" value="AUDITOR" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-select v-model="form.publishStatus" style="width: 100%">
                <el-option label="草稿" :value="0" />
                <el-option label="已发布" :value="1" />
                <el-option label="已下线" :value="2" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="正文" required>
          <el-input v-model="form.content" type="textarea" :rows="8"
                    placeholder="支持换行，门户详情页按段落展示" />
        </el-form-item>
        <el-form-item label="配图">
          <div class="row">
            <el-upload :show-file-list="false" :before-upload="doUpload" accept="image/*">
              <el-button>上传配图</el-button>
            </el-upload>
            <img v-if="form.cover" :src="form.cover" class="cover" alt="公告配图" />
            <span v-else class="small muted">建议 1024×768，JPEG ≤ 400KB</span>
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
import { createNotice, deleteNotice, getAdminNotices, updateNotice, uploadFile } from '@/api'

const PUB = {
  0: { text: '草稿', type: 'info' },
  1: { text: '已发布', type: 'success' },
  2: { text: '已下线', type: 'warning' }
}

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const publishStatus = ref('')
const keyword = ref('')
const dialog = ref(false)
const saving = ref(false)
const form = ref(emptyForm())

function emptyForm() {
  return { id: null, title: '', content: '', cover: '', targetRole: 'ALL', publishStatus: 1 }
}

function plain(html) {
  return String(html || '').replace(/<[^>]+>/g, '').replace(/\s+/g, ' ').slice(0, 80)
}

async function load() {
  const data = await getAdminNotices({
    page: page.value, size: size.value,
    publishStatus: publishStatus.value === '' ? undefined : publishStatus.value,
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
  publishStatus.value = ''
  keyword.value = ''
  search()
}

function openCreate() {
  form.value = emptyForm()
  dialog.value = true
}

function openEdit(row) {
  form.value = {
    id: row.id, title: row.title, content: row.content, cover: row.cover || '',
    targetRole: row.targetRole || 'ALL', publishStatus: row.publishStatus
  }
  dialog.value = true
}

async function doUpload(file) {
  try {
    const data = await uploadFile(file, 'notice')
    form.value.cover = data.url || data.path
    ElMessage.success('配图已上传')
  } catch (e) {
    /* 拦截器已提示 */
  }
  return false
}

async function save() {
  if (!form.value.title.trim() || !form.value.content.trim()) {
    ElMessage.warning('标题与正文不能为空')
    return
  }
  saving.value = true
  try {
    if (form.value.id) {
      await updateNotice(form.value.id, form.value)
      ElMessage.success('已保存修改')
    } else {
      await createNotice(form.value)
      ElMessage.success(form.value.publishStatus === 1 ? '公告已发布' : '草稿已保存')
    }
    dialog.value = false
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    saving.value = false
  }
}

async function togglePublish(row) {
  const next = row.publishStatus === 1 ? 2 : 1
  try {
    await updateNotice(row.id, { publishStatus: next })
    ElMessage.success(next === 1 ? '已发布' : '已下线')
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确认删除公告「${row.title}」？`, '删除公告', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteNotice(row.id)
    ElMessage.success('已删除')
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  }
}

onMounted(load)
</script>

<style scoped>
.cell-title { font-size: 13.5px; color: var(--ink); font-weight: 500; line-height: 1.5; }
.ellipsis { max-width: 320px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.cover { width: 96px; height: 72px; border-radius: 8px; object-fit: cover; border: 1px solid var(--line); }
</style>
