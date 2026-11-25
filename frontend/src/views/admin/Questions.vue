<template>
  <div>
    <div class="page-head">
      <div>
        <h2>题库管理</h2>
        <div class="sub">按工种、等级、章节维护练习题与模考题，答案与解析用于考生错题回看</div>
      </div>
      <el-button type="primary" @click="openCreate">新增题目</el-button>
    </div>

    <div class="filters">
      <el-select v-model="jobType" placeholder="全部工种" clearable @change="search">
        <el-option v-for="j in jobTypes" :key="j" :label="j" :value="j" />
      </el-select>
      <el-select v-model="level" placeholder="全部等级" clearable @change="search">
        <el-option v-for="l in levels" :key="l" :label="l" :value="l" />
      </el-select>
      <el-select v-model="qType" placeholder="全部题型" clearable @change="search">
        <el-option label="单选题" :value="1" />
        <el-option label="多选题" :value="2" />
        <el-option label="判断题" :value="3" />
      </el-select>
      <el-input v-model="keyword" placeholder="题干 / 章节关键词" clearable @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="panel" style="padding: 0">
      <el-table :data="list" style="width: 100%">
        <el-table-column label="题干" min-width="400">
          <template #default="{ row }">
            <div class="cell-title">{{ row.content }}</div>
            <div class="small muted">{{ row.chapter || '未分章' }} · 难度 {{ DIFF[row.difficulty] }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="jobType" label="工种" min-width="150" />
        <el-table-column prop="level" label="等级" min-width="80" />
        <el-table-column label="题型" min-width="86">
          <template #default="{ row }">
            <el-tag size="small" :type="row.qType === 2 ? 'warning' : row.qType === 3 ? 'info' : 'primary'" effect="plain">
              {{ Q_TYPE[row.qType] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="答案" min-width="76">
          <template #default="{ row }"><b class="mono" style="color: var(--success)">{{ row.answer }}</b></template>
        </el-table-column>
        <el-table-column label="选项" min-width="80">
          <template #default="{ row }"><span class="mono">{{ (row.options || []).length }}</span></template>
        </el-table-column>
        <el-table-column prop="updateTime" label="更新时间" min-width="150" />
        <el-table-column label="操作" min-width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="openPreview(row)">预览</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!list.length" description="没有符合条件的题目" :image-size="80" />
      <div class="pager" style="padding: 0 16px 14px">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="page" v-model:page-size="size" :page-sizes="[10, 20, 50]"
                       @current-change="load" @size-change="search" />
      </div>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑题目' : '新增题目'" width="720px" top="6vh">
      <el-form :model="form" label-width="86px">
        <el-row :gutter="14">
          <el-col :span="8">
            <el-form-item label="工种" required>
              <el-select v-model="form.jobType" style="width: 100%">
                <el-option v-for="j in jobTypes" :key="j" :label="j" :value="j" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="等级" required>
              <el-select v-model="form.level" style="width: 100%">
                <el-option v-for="l in levels" :key="l" :label="l" :value="l" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="题型" required>
              <el-select v-model="form.qType" style="width: 100%" @change="onTypeChange">
                <el-option label="单选题" :value="1" />
                <el-option label="多选题" :value="2" />
                <el-option label="判断题" :value="3" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="章节">
              <el-input v-model="form.chapter" placeholder="如 人力资源规划" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="难度">
              <el-radio-group v-model="form.difficulty">
                <el-radio :value="1">易</el-radio>
                <el-radio :value="2">中</el-radio>
                <el-radio :value="3">难</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="题干" required>
              <el-input v-model="form.content" type="textarea" :rows="3" placeholder="题干末尾用（　　）留出作答位置" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="选项" required>
          <div style="width: 100%">
            <div v-for="(o, i) in form.options" :key="i" class="opt-row">
              <span class="opt-key">{{ o.k }}</span>
              <el-input v-model="o.v" :placeholder="`选项 ${o.k} 的内容`" />
              <el-button link type="danger" :disabled="form.options.length <= 2" @click="removeOption(i)">删除</el-button>
            </div>
            <el-button v-if="form.qType !== 3" link type="primary" @click="addOption">+ 添加选项</el-button>
            <div class="small muted">判断题固定为「对 / 错」两个选项，无需增删。</div>
          </div>
        </el-form-item>

        <el-form-item label="正确答案" required>
          <el-checkbox-group v-if="form.qType === 2" v-model="multiAnswer">
            <el-checkbox v-for="o in form.options" :key="o.k" :value="o.k">{{ o.k }}</el-checkbox>
          </el-checkbox-group>
          <el-radio-group v-else v-model="form.answer">
            <el-radio v-for="o in form.options" :key="o.k" :value="o.k">{{ o.k }}</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="解析">
          <el-input v-model="form.analysis" type="textarea" :rows="3" placeholder="说明为什么选此项，便于考生错题回看" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="preview" title="题目预览" width="620px">
      <div v-if="current">
        <div class="row" style="margin-bottom: 10px">
          <el-tag size="small" effect="plain">{{ Q_TYPE[current.qType] }}</el-tag>
          <el-tag size="small" type="info" effect="plain">{{ current.jobType }} · {{ current.level }}</el-tag>
          <el-tag size="small" type="info" effect="plain">{{ current.chapter }}</el-tag>
        </div>
        <div style="font-size: 14.5px; color: var(--ink); line-height: 1.75">{{ current.content }}</div>
        <div class="prev-opt" v-for="o in current.options || []" :key="o.k"
             :class="{ right: (current.answer || '').includes(o.k) }">
          <b class="mono">{{ o.k }}</b>
          <span>{{ o.v }}</span>
          <span class="spacer"></span>
          <span v-if="(current.answer || '').includes(o.k)" class="small" style="color: var(--success)">正确答案</span>
        </div>
        <div class="sec-title">解析</div>
        <div class="small">{{ current.analysis || '暂无解析' }}</div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createQuestion, deleteQuestion, getAdminQuestions, getDict, updateQuestion } from '@/api'
import { Q_TYPE } from '@/utils/format'

const DIFF = { 1: '易', 2: '中', 3: '难' }
const KEYS = ['A', 'B', 'C', 'D', 'E', 'F', 'G', 'H']

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const jobType = ref('')
const level = ref('')
const qType = ref('')
const keyword = ref('')
const jobTypes = ref(['企业人力资源管理师', '电工', '健康管理师'])
const levels = ref(['四级/中级工', '三级/高级工', '二级/技师'])
const dialog = ref(false)
const preview = ref(false)
const saving = ref(false)
const current = ref(null)
const form = ref(emptyForm())

const multiAnswer = computed({
  get: () => (form.value.answer || '').split('').filter(Boolean),
  set: (v) => { form.value.answer = v.slice().sort().join('') }
})

function emptyForm() {
  return {
    id: null, jobType: '企业人力资源管理师', level: '三级', chapter: '', qType: 1,
    content: '', options: [{ k: 'A', v: '' }, { k: 'B', v: '' }, { k: 'C', v: '' }, { k: 'D', v: '' }],
    answer: '', analysis: '', difficulty: 2
  }
}

async function load() {
  const data = await getAdminQuestions({
    page: page.value, size: size.value,
    jobType: jobType.value || undefined,
    level: level.value || undefined,
    qType: qType.value === '' ? undefined : qType.value,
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
  level.value = ''
  qType.value = ''
  keyword.value = ''
  search()
}

function onTypeChange(type) {
  if (type === 3) {
    form.value.options = [{ k: 'A', v: '对' }, { k: 'B', v: '错' }]
    form.value.answer = 'A'
  } else if (form.value.options.length < 3) {
    form.value.options = [{ k: 'A', v: '' }, { k: 'B', v: '' }, { k: 'C', v: '' }, { k: 'D', v: '' }]
    form.value.answer = ''
  }
}

function addOption() {
  if (form.value.options.length >= 8) {
    ElMessage.warning('最多支持 8 个选项')
    return
  }
  form.value.options.push({ k: KEYS[form.value.options.length], v: '' })
}

function removeOption(i) {
  form.value.options.splice(i, 1)
  form.value.options.forEach((o, idx) => { o.k = KEYS[idx] })
  if (form.value.qType === 2) {
    form.value.answer = form.value.answer.split('').filter((c) => c !== KEYS[form.value.options.length]).sort().join('')
  } else if (!form.value.options.some((o) => o.k === form.value.answer)) {
    form.value.answer = ''
  }
}

function openCreate() {
  form.value = emptyForm()
  dialog.value = true
}

function openEdit(row) {
  form.value = {
    id: row.id, jobType: row.jobType, level: row.level, chapter: row.chapter, qType: row.qType,
    content: row.content,
    options: (row.options && row.options.length ? row.options : [{ k: 'A', v: '' }, { k: 'B', v: '' }])
      .map((o) => ({ k: o.k, v: o.v })),
    answer: row.answer, analysis: row.analysis, difficulty: row.difficulty || 2
  }
  dialog.value = true
}

function openPreview(row) {
  current.value = row
  preview.value = true
}

async function save() {
  const f = form.value
  if (!f.content.trim()) {
    ElMessage.warning('题干不能为空')
    return
  }
  if (!f.answer) {
    ElMessage.warning('请选择正确答案')
    return
  }
  if (f.options.some((o) => !String(o.v).trim())) {
    ElMessage.warning('选项内容不能为空')
    return
  }
  saving.value = true
  try {
    const payload = {
      jobType: f.jobType, level: f.level, chapter: f.chapter, qType: f.qType, content: f.content,
      options: f.options, answer: f.answer, analysis: f.analysis, difficulty: f.difficulty
    }
    if (f.id) {
      await updateQuestion(f.id, payload)
      ElMessage.success('已保存修改')
    } else {
      await createQuestion(payload)
      ElMessage.success('题目已新增')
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
    await ElMessageBox.confirm('确认删除该题目？删除后考生练习与模考不再出现。', '删除题目', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteQuestion(row.id)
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
.cell-title {
  font-size: 13.5px; color: var(--ink); line-height: 1.6;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.opt-row { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.opt-key {
  width: 24px; height: 24px; border-radius: 6px; background: var(--primary-soft); color: var(--primary);
  font-size: 12px; font-weight: 600; display: flex; align-items: center; justify-content: center; flex: 0 0 auto;
}
.prev-opt {
  display: flex; align-items: center; gap: 10px; padding: 9px 12px; border: 1px solid var(--line);
  border-radius: 10px; margin-top: 8px; font-size: 13.5px;
}
.prev-opt.right { border-color: #b7e3c6; background: #f2fbf5; }
.sec-title { font-size: 13px; font-weight: 600; color: var(--ink); margin: 16px 0 8px; }
</style>
