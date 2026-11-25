<template>
  <div>
    <div class="page-head">
      <div>
        <h2>成绩管理</h2>
        <div class="sub">审核员导入并复核后的最终成绩，发布后自动生成证书编号，可供考生查询</div>
      </div>
      <el-button @click="goImport">前往成绩导入</el-button>
    </div>

    <div class="kpi-row">
      <div class="kpi">
        <div class="label">成绩记录</div>
        <div class="value mono">{{ summary.total }}</div>
        <div class="foot">含待复核与已发布</div>
      </div>
      <div class="kpi">
        <div class="label">待复核</div>
        <div class="value mono" style="color: var(--warning)">{{ summary.pending }}</div>
        <div class="foot">复核通过才对考生可见</div>
      </div>
      <div class="kpi">
        <div class="label">已发布</div>
        <div class="value mono" style="color: var(--success)">{{ summary.published }}</div>
        <div class="foot">已生成证书编号</div>
      </div>
      <div class="kpi">
        <div class="label">当前页合格率</div>
        <div class="value mono" style="color: var(--primary)">{{ summary.passRate }}%</div>
        <div class="foot">理论、实操均 ≥ 60 分</div>
      </div>
    </div>

    <div class="filters">
      <el-select v-model="jobType" placeholder="全部工种" clearable @change="search">
        <el-option v-for="j in jobTypes" :key="j" :label="j" :value="j" />
      </el-select>
      <el-select v-model="reviewStatus" placeholder="全部复核状态" clearable @change="search">
        <el-option label="待复核" :value="0" />
        <el-option label="已发布" :value="1" />
        <el-option label="已退回" :value="2" />
      </el-select>
      <el-input v-model="keyword" placeholder="姓名 / 报名号" clearable @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="panel" style="padding: 0">
      <el-table :data="list" style="width: 100%">
        <el-table-column prop="regNo" label="报名号" min-width="160" />
        <el-table-column prop="name" label="姓名" min-width="88" />
        <el-table-column label="考试计划" min-width="250">
          <template #default="{ row }">
            <div class="cell-title">{{ row.planTitle }}</div>
            <div class="small muted">{{ row.jobType }} · {{ row.level }}</div>
          </template>
        </el-table-column>
        <el-table-column label="理论" min-width="88">
          <template #default="{ row }">
            <b class="mono" :style="{ color: scoreColor(row.theoryScore) }">{{ row.theoryScore }}</b>
          </template>
        </el-table-column>
        <el-table-column label="实操" min-width="88">
          <template #default="{ row }">
            <b class="mono" :style="{ color: scoreColor(row.practiceScore) }">{{ row.practiceScore }}</b>
          </template>
        </el-table-column>
        <el-table-column label="结论" min-width="86">
          <template #default="{ row }">
            <el-tag size="small" :type="row.passed === 1 ? 'success' : 'danger'" effect="plain">
              {{ row.passed === 1 ? '合格' : '不合格' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="复核状态" min-width="96">
          <template #default="{ row }">
            <el-tag size="small" :type="REVIEW_STATUS[row.reviewStatus].type">
              {{ REVIEW_STATUS[row.reviewStatus].text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="证书编号" min-width="170">
          <template #default="{ row }">
            <span v-if="row.certNo" class="mono small">{{ row.certNo }}</span>
            <span v-else-if="row.reviewStatus === 1" class="small muted">不合格 · 不发证</span>
            <span v-else class="small muted">复核发布后生成</span>
          </template>
        </el-table-column>
        <el-table-column prop="reviewerName" label="复核人" min-width="92" />
        <el-table-column prop="reviewTime" label="发布时间" min-width="150" />
        <el-table-column label="操作" min-width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!list.length" description="没有符合条件的成绩记录" :image-size="80" />
      <div class="pager" style="padding: 0 16px 14px">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="page" v-model:page-size="size" :page-sizes="[10, 20, 50]"
                       @current-change="load" @size-change="search" />
      </div>
    </div>

    <el-dialog v-model="dialog" title="成绩详情" width="520px">
      <div v-if="current">
        <div class="row">
          <div>
            <h3 style="font-size: 16px">{{ current.name }}</h3>
            <div class="small muted">{{ current.regNo }}</div>
          </div>
          <span class="spacer"></span>
          <el-tag :type="REVIEW_STATUS[current.reviewStatus].type">
            {{ REVIEW_STATUS[current.reviewStatus].text }}
          </el-tag>
        </div>
        <div class="score-row">
          <div class="score-box">
            <div class="label">理论成绩</div>
            <div class="num mono" :style="{ color: scoreColor(current.theoryScore) }">{{ current.theoryScore }}</div>
          </div>
          <div class="score-box">
            <div class="label">实操成绩</div>
            <div class="num mono" :style="{ color: scoreColor(current.practiceScore) }">{{ current.practiceScore }}</div>
          </div>
          <div class="score-box">
            <div class="label">最终结论</div>
            <div class="num" :style="{ color: current.passed === 1 ? 'var(--success)' : 'var(--danger)' }">
              {{ current.passed === 1 ? '合格' : '不合格' }}
            </div>
          </div>
        </div>
        <div class="kv">
          <div><span>考试计划</span><b>{{ current.planTitle }}</b></div>
          <div><span>报考工种</span><b>{{ current.jobType }} · {{ current.level }}</b></div>
          <div><span>导入批次</span><b class="mono">{{ current.importBatch || '—' }}</b></div>
          <div><span>录入时间</span><b>{{ current.createTime }}</b></div>
          <div><span>复核人</span><b>{{ current.reviewerName || '—' }}</b></div>
          <div><span>发布时间</span><b>{{ current.reviewTime || '—' }}</b></div>
        </div>
        <div class="sec-title">证书编号</div>
        <div v-if="current.certNo" class="cert mono">{{ current.certNo }}</div>
        <div v-else-if="current.reviewStatus === 1" class="small muted">该记录成绩不合格，已发布但不生成证书编号。</div>
        <div v-else class="small muted">该记录尚未复核发布，考生端不可见。</div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getAdminScores, getDict } from '@/api'
import { REVIEW_STATUS } from '@/utils/format'

const router = useRouter()
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const jobType = ref('')
const reviewStatus = ref('')
const keyword = ref('')
const jobTypes = ref(['企业人力资源管理师', '电工', '健康管理师'])
const dialog = ref(false)
const current = ref(null)
const summary = ref({ total: 0, pending: 0, published: 0, passRate: 0 })

function scoreColor(v) {
  const n = Number(v)
  if (isNaN(n)) return 'var(--muted)'
  return n >= 60 ? 'var(--success)' : 'var(--danger)'
}

async function load() {
  const data = await getAdminScores({
    page: page.value, size: size.value,
    jobType: jobType.value || undefined,
    reviewStatus: reviewStatus.value === '' ? undefined : reviewStatus.value,
    keyword: keyword.value || undefined
  })
  list.value = data.records || []
  total.value = data.total || 0
}

async function loadSummary() {
  const base = { jobType: jobType.value || undefined, keyword: keyword.value || undefined, size: 1, page: 1 }
  const all = await getAdminScores(base)
  const pending = await getAdminScores({ ...base, reviewStatus: 0 })
  const published = await getAdminScores({ ...base, reviewStatus: 1 })
  const passed = list.value.filter((r) => r.passed === 1).length
  summary.value = {
    total: all.total || 0,
    pending: pending.total || 0,
    published: published.total || 0,
    passRate: list.value.length ? Math.round((passed / list.value.length) * 100) : 0
  }
}

function search() {
  page.value = 1
  load().then(loadSummary)
}

function reset() {
  jobType.value = ''
  reviewStatus.value = ''
  keyword.value = ''
  search()
}

function openDetail(row) {
  current.value = row
  dialog.value = true
}

function goImport() {
  router.push('/auditor/score-import')
}

onMounted(async () => {
  try {
    const dict = await getDict('job_type')
    if (dict && dict.length) jobTypes.value = dict.map((d) => d.value)
  } catch (e) {
    /* 用兜底字典 */
  }
  await load()
  await loadSummary()
})
</script>

<style scoped>
.cell-title { font-size: 13.5px; color: var(--ink); font-weight: 500; line-height: 1.45; }
.score-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; margin: 16px 0 4px; }
.score-box { border: 1px solid var(--line); border-radius: 12px; padding: 12px; text-align: center; }
.score-box .label { font-size: 12px; color: var(--muted); }
.score-box .num { font-size: 26px; font-weight: 700; margin-top: 2px; }
.kv { display: grid; grid-template-columns: 1fr 1fr; gap: 10px 16px; margin: 14px 0 4px; }
.kv div { display: flex; flex-direction: column; }
.kv span { font-size: 11.5px; color: var(--muted); }
.kv b { font-size: 13px; font-weight: 500; color: var(--ink); }
.sec-title { font-size: 13px; font-weight: 600; color: var(--ink); margin: 16px 0 8px; }
.cert {
  font-size: 18px; letter-spacing: 1px; color: var(--primary); background: var(--primary-soft);
  border-radius: 10px; padding: 12px 16px; text-align: center; font-weight: 600;
}
</style>
