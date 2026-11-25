<template>
  <div>
    <div class="page-head">
      <div>
        <h2>考试计划</h2>
        <div class="sub">发布认定考试批次，维护考点、时段、材料清单与报考费用</div>
      </div>
      <el-button type="primary" @click="openCreate">新增计划</el-button>
    </div>

    <div class="filters">
      <el-select v-model="jobType" placeholder="全部工种" clearable @change="search">
        <el-option v-for="j in jobTypes" :key="j" :label="j" :value="j" />
      </el-select>
      <el-select v-model="status" placeholder="全部状态" clearable @change="search">
        <el-option label="未开始" :value="0" />
        <el-option label="报名中" :value="1" />
        <el-option label="已截止" :value="2" />
      </el-select>
      <el-input v-model="keyword" placeholder="考试名称 / 工种" clearable @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="panel" style="padding: 0">
      <el-table :data="list" style="width: 100%">
        <el-table-column prop="planNo" label="计划编号" min-width="130" />
        <el-table-column label="考试名称" min-width="260">
          <template #default="{ row }">
            <div class="cell-title">{{ row.title }}</div>
            <div class="small muted">{{ row.jobType }} · {{ row.level }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="examDate" label="考试日期" min-width="110" />
        <el-table-column prop="examTime" label="时段" min-width="100" />
        <el-table-column prop="examRoom" label="考点" min-width="180" show-overflow-tooltip />
        <el-table-column label="报名 / 计划" min-width="120">
          <template #default="{ row }">
            <span class="mono">{{ row.enrolled }}</span>
            <span class="muted small"> / {{ row.quota || '不限' }}</span>
            <div class="bar" style="margin-top: 4px">
              <i :style="{ width: fillRate(row) + '%' }"></i>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="费用" min-width="96">
          <template #default="{ row }"><span class="mono">{{ formatMoney(row.fee) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" min-width="92">
          <template #default="{ row }">
            <el-tag size="small" :type="PLAN_STATUS[row.status].type">{{ PLAN_STATUS[row.status].text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!list.length" description="暂无考试计划" :image-size="80" />
      <div class="pager" style="padding: 0 16px 14px">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="page" v-model:page-size="size" :page-sizes="[10, 20, 50]"
                       @current-change="load" @size-change="search" />
      </div>
    </div>

    <!-- 新增 / 编辑 -->
    <el-dialog v-model="dialog" :title="form.id ? '编辑考试计划' : '新增考试计划'" width="680px">
      <el-form :model="form" label-width="92px">
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="考试名称" required>
              <el-input v-model="form.title" placeholder="如：2026 年上半年企业人力资源管理师（四级）认定考试" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="计划编号">
              <el-input v-model="form.planNo" placeholder="留空自动生成" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="工种" required>
              <el-select v-model="form.jobType" style="width: 100%">
                <el-option v-for="j in jobTypes" :key="j" :label="j" :value="j" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="等级" required>
              <el-select v-model="form.level" style="width: 100%">
                <el-option v-for="l in levels" :key="l" :label="l" :value="l" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试日期" required>
              <el-date-picker v-model="form.examDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试时段">
              <el-input v-model="form.examTime" placeholder="如 09:00-11:00" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考点">
              <el-input v-model="form.examRoom" placeholder="如 市职业能力鉴定中心 A 栋 302" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="报考费用" required>
              <el-input-number v-model="form.fee" :min="0" :precision="2" :step="10" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="计划人数">
              <el-input-number v-model="form.quota" :min="0" :step="10" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-select v-model="form.status" style="width: 100%">
                <el-option label="未开始" :value="0" />
                <el-option label="报名中" :value="1" />
                <el-option label="已截止" :value="2" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="材料清单">
              <el-input v-model="form.materialRequired" placeholder="多个材料用英文逗号分隔，如：身份证正面,学历证明,工作年限证明" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="封面图">
              <div class="row" style="width: 100%">
                <el-upload :show-file-list="false" :before-upload="doUpload" accept="image/*">
                  <el-button>上传图片</el-button>
                </el-upload>
                <img v-if="form.cover" :src="form.cover" class="cover" alt="计划封面" />
                <span v-else class="small muted">建议 1024×768，JPEG ≤ 400KB</span>
              </div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 详情 -->
    <el-drawer v-model="drawer" title="计划详情" size="520px">
      <div v-if="current">
        <img v-if="current.cover" :src="current.cover" class="cover-lg" alt="计划封面" />
        <h3 style="font-size: 16px; margin-bottom: 6px">{{ current.title }}</h3>
        <div class="small muted">{{ current.planNo }} · {{ current.jobType }} · {{ current.level }}</div>
        <div class="kv">
          <div><span>考试日期</span><b>{{ current.examDate }} {{ current.examTime }}</b></div>
          <div><span>考点</span><b>{{ current.examRoom || '—' }}</b></div>
          <div><span>报考费用</span><b class="mono">{{ formatMoney(current.fee) }}</b></div>
          <div><span>计划人数</span><b class="mono">{{ current.quota || '不限' }}</b></div>
          <div><span>已报名</span><b class="mono">{{ current.enrolled }} 人</b></div>
          <div><span>状态</span>
            <el-tag size="small" :type="PLAN_STATUS[current.status].type">{{ PLAN_STATUS[current.status].text }}</el-tag>
          </div>
        </div>
        <div class="sec-title">应交材料</div>
        <div class="chips">
          <el-tag v-for="m in materialList(current.materialRequired)" :key="m" type="info" effect="plain">{{ m }}</el-tag>
        </div>
        <div class="sec-title">备注</div>
        <div class="small">{{ current.remark || '无' }}</div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createPlan, deletePlan, getAdminPlans, getDict, updatePlan, uploadFile } from '@/api'
import { PLAN_STATUS, formatMoney } from '@/utils/format'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const jobType = ref('')
const status = ref('')
const keyword = ref('')
const jobTypes = ref(['企业人力资源管理师', '电工', '健康管理师'])
const levels = ref(['四级/中级工', '三级/高级工', '二级/技师'])
const dialog = ref(false)
const drawer = ref(false)
const saving = ref(false)
const current = ref(null)
const form = ref(emptyForm())

function emptyForm() {
  return {
    id: null, planNo: '', title: '', jobType: '企业人力资源管理师', level: '四级/中级工',
    examDate: '', examTime: '09:00-11:00', examRoom: '', fee: 180, quota: 100, cover: '',
    materialRequired: '身份证正面,学历证明,工作年限证明', status: 1, remark: ''
  }
}

async function load() {
  const data = await getAdminPlans({
    page: page.value, size: size.value,
    jobType: jobType.value || undefined,
    status: status.value === '' ? undefined : status.value,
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
  jobType.value = ''
  status.value = ''
  keyword.value = ''
  search()
}

function fillRate(row) {
  if (!row.quota) return 0
  return Math.min(100, Math.round((row.enrolled / row.quota) * 100))
}

function materialList(str) {
  return (str || '').split(',').map((s) => s.trim()).filter(Boolean)
}

function openCreate() {
  form.value = emptyForm()
  dialog.value = true
}

function openEdit(row) {
  form.value = {
    id: row.id, planNo: row.planNo, title: row.title, jobType: row.jobType, level: row.level,
    examDate: row.examDate, examTime: row.examTime, examRoom: row.examRoom, fee: Number(row.fee),
    quota: row.quota, cover: row.cover, materialRequired: row.materialRequired, status: row.status, remark: row.remark
  }
  dialog.value = true
}

function openDetail(row) {
  current.value = row
  drawer.value = true
}

async function doUpload(file) {
  try {
    const data = await uploadFile(file, 'plan')
    form.value.cover = data.url || data.path
    ElMessage.success('封面已上传')
  } catch (e) {
    /* 拦截器已提示 */
  }
  return false
}

async function save() {
  if (!form.value.title || !form.value.examDate) {
    ElMessage.warning('考试名称与考试日期为必填项')
    return
  }
  saving.value = true
  try {
    if (form.value.id) {
      await updatePlan(form.value.id, form.value)
      ElMessage.success('已保存修改')
    } else {
      await createPlan(form.value)
      ElMessage.success('计划已创建')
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
    await ElMessageBox.confirm(`确认删除「${row.title}」？若已有报名将无法删除，只能改为已截止。`, '删除计划', {
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deletePlan(row.id)
    ElMessage.success('已删除')
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  }
}

onMounted(async () => {
  try {
    const dict = await getDict('job_type')
    if (dict && dict.length) jobTypes.value = dict.map((d) => d.value)
    const lv = await getDict('level')
    if (lv && lv.length) levels.value = lv.map((d) => d.value)
  } catch (e) {
    /* 用兜底字典 */
  }
  await load()
})
</script>

<style scoped>
.cell-title { font-size: 13.5px; color: var(--ink); font-weight: 500; line-height: 1.45; }
.cover { width: 96px; height: 72px; border-radius: 8px; object-fit: cover; border: 1px solid var(--line); }
.cover-lg { width: 100%; height: 190px; border-radius: 10px; object-fit: cover; margin-bottom: 12px; }
.kv { display: grid; grid-template-columns: 1fr 1fr; gap: 10px 16px; margin: 14px 0 4px; }
.kv div { display: flex; flex-direction: column; }
.kv span { font-size: 11.5px; color: var(--muted); }
.kv b { font-size: 13px; font-weight: 500; color: var(--ink); }
.sec-title { font-size: 13px; font-weight: 600; color: var(--ink); margin: 16px 0 8px; }
.chips { display: flex; flex-wrap: wrap; gap: 8px; }
</style>
