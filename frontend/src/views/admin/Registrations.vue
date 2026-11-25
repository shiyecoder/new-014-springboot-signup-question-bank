<template>
  <div>
    <div class="page-head">
      <div>
        <h2>报名台账</h2>
        <div class="sub">全量报名记录，含审核结论、缴费状态与材料齐备度，可按工种与结论筛选</div>
      </div>
      <el-button @click="exportCsv">导出当前页</el-button>
    </div>

    <div class="kpi-row">
      <div class="kpi">
        <div class="label">报名总数</div>
        <div class="value mono">{{ summary.total }}</div>
        <div class="foot">全部批次累计</div>
      </div>
      <div class="kpi">
        <div class="label">待审核</div>
        <div class="value mono" style="color: var(--warning)">{{ summary.pending }}</div>
        <div class="foot">审核员工作台队列</div>
      </div>
      <div class="kpi">
        <div class="label">已通过</div>
        <div class="value mono" style="color: var(--success)">{{ summary.passed }}</div>
        <div class="foot">可缴费与排考场</div>
      </div>
      <div class="kpi">
        <div class="label">已缴费</div>
        <div class="value mono" style="color: var(--primary)">{{ summary.paid }}</div>
        <div class="foot">缴费率 {{ summary.payRate }}%</div>
      </div>
    </div>

    <div class="filters">
      <el-select v-model="jobType" placeholder="全部工种" clearable @change="search">
        <el-option v-for="j in jobTypes" :key="j" :label="j" :value="j" />
      </el-select>
      <el-select v-model="auditStatus" placeholder="全部审核状态" clearable @change="search">
        <el-option label="待审核" :value="0" />
        <el-option label="已通过" :value="1" />
        <el-option label="已退回" :value="2" />
      </el-select>
      <el-select v-model="payStatus" placeholder="全部缴费状态" clearable @change="search">
        <el-option label="未缴费" :value="0" />
        <el-option label="已缴费" :value="1" />
      </el-select>
      <el-input v-model="keyword" placeholder="姓名 / 报名号 / 手机号" clearable @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="panel" style="padding: 0">
      <el-table :data="list" style="width: 100%">
        <el-table-column prop="regNo" label="报名号" min-width="160" />
        <el-table-column prop="name" label="姓名" min-width="88" />
        <el-table-column prop="phone" label="手机号" min-width="126" />
        <el-table-column label="考试计划" min-width="250">
          <template #default="{ row }">
            <div class="cell-title">{{ row.planTitle }}</div>
            <div class="small muted">{{ row.jobType }} · {{ row.level }}</div>
          </template>
        </el-table-column>
        <el-table-column label="材料" min-width="86">
          <template #default="{ row }">
            <span class="mono">{{ row.materialCount }}</span>
            <span class="small muted"> / {{ (row.materialRequired || '').split(',').length }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="提交时间" min-width="160" />
        <el-table-column label="审核" min-width="104">
          <template #default="{ row }">
            <el-tag size="small" :type="AUDIT_STATUS[row.auditStatus].type">
              {{ AUDIT_STATUS[row.auditStatus].text }}
            </el-tag>
            <div v-if="row.auditorName" class="small muted">{{ row.auditorName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="缴费" min-width="92">
          <template #default="{ row }">
            <el-tag size="small" :type="PAY_STATUS[row.payStatus].type">{{ PAY_STATUS[row.payStatus].text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="92" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!list.length" description="没有符合条件的报名记录" :image-size="80" />
      <div class="pager" style="padding: 0 16px 14px">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="total"
                       v-model:current-page="page" v-model:page-size="size" :page-sizes="[10, 20, 50]"
                       @current-change="load" @size-change="search" />
      </div>
    </div>

    <el-drawer v-model="drawer" title="报名详情" size="520px">
      <div v-if="current">
        <div class="row">
          <div>
            <h3 style="font-size: 16px">{{ current.name }}</h3>
            <div class="small muted">{{ current.regNo }}</div>
          </div>
          <span class="spacer"></span>
          <el-tag :type="AUDIT_STATUS[current.auditStatus].type">{{ AUDIT_STATUS[current.auditStatus].text }}</el-tag>
        </div>
        <div class="kv">
          <div><span>手机号</span><b class="mono">{{ current.phone }}</b></div>
          <div><span>缴费状态</span><b>{{ PAY_STATUS[current.payStatus].text }}</b></div>
          <div><span>考试计划</span><b>{{ current.planTitle }}</b></div>
          <div><span>报考工种</span><b>{{ current.jobType }} · {{ current.level }}</b></div>
          <div><span>提交时间</span><b>{{ current.createTime }}</b></div>
          <div><span>审核时间</span><b>{{ current.auditTime || '—' }}</b></div>
        </div>
        <div class="sec-title">审核意见</div>
        <el-alert v-if="current.auditOpinion" type="warning" :closable="false" :title="current.auditOpinion" show-icon />
        <div v-else class="small muted">无审核意见</div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getAdminRegistrations, getDict } from '@/api'
import { AUDIT_STATUS, PAY_STATUS } from '@/utils/format'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const jobType = ref('')
const auditStatus = ref('')
const payStatus = ref('')
const keyword = ref('')
const jobTypes = ref(['企业人力资源管理师', '电工', '健康管理师'])
const drawer = ref(false)
const current = ref(null)
const summary = ref({ total: 0, pending: 0, passed: 0, paid: 0, payRate: 0 })

async function load() {
  const data = await getAdminRegistrations({
    page: page.value, size: size.value,
    jobType: jobType.value || undefined,
    auditStatus: auditStatus.value === '' ? undefined : auditStatus.value,
    payStatus: payStatus.value === '' ? undefined : payStatus.value,
    keyword: keyword.value || undefined
  })
  list.value = data.records || []
  total.value = data.total || 0
}

/** 汇总按当前筛选条件重新统计（不受分页影响） */
async function loadSummary() {
  const base = { jobType: jobType.value || undefined, keyword: keyword.value || undefined, size: 1, page: 1 }
  const [all, pending, passed, paid] = await Promise.all([
    getAdminRegistrations(base),
    getAdminRegistrations({ ...base, auditStatus: 0 }),
    getAdminRegistrations({ ...base, auditStatus: 1 }),
    getAdminRegistrations({ ...base, payStatus: 1 })
  ])
  const paidTotal = paid.total || 0
  summary.value = {
    total: all.total || 0,
    pending: pending.total || 0,
    passed: passed.total || 0,
    paid: paidTotal,
    payRate: passed.total ? Math.round((paidTotal / passed.total) * 100) : 0
  }
}

function search() {
  page.value = 1
  load().then(loadSummary)
}

function reset() {
  jobType.value = ''
  auditStatus.value = ''
  payStatus.value = ''
  keyword.value = ''
  search()
}

function openDetail(row) {
  current.value = row
  drawer.value = true
}

function exportCsv() {
  if (!list.value.length) {
    ElMessage.warning('当前页没有数据可导出')
    return
  }
  const head = ['报名号', '姓名', '手机号', '考试计划', '工种', '等级', '审核状态', '缴费状态', '提交时间']
  const lines = list.value.map((r) => [
    r.regNo, r.name, r.phone, r.planTitle, r.jobType, r.level,
    AUDIT_STATUS[r.auditStatus].text, PAY_STATUS[r.payStatus].text, r.createTime
  ].map((v) => `"${String(v == null ? '' : v).replace(/"/g, '""')}"`).join(','))
  const blob = new Blob(['\ufeff' + [head.join(','), ...lines].join('\n')], { type: 'text/csv;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = `报名台账-第${page.value}页.csv`
  a.click()
  URL.revokeObjectURL(a.href)
  ElMessage.success('已导出当前页')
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
.kv { display: grid; grid-template-columns: 1fr 1fr; gap: 10px 16px; margin: 14px 0 4px; }
.kv div { display: flex; flex-direction: column; }
.kv span { font-size: 11.5px; color: var(--muted); }
.kv b { font-size: 13px; font-weight: 500; color: var(--ink); }
.sec-title { font-size: 13px; font-weight: 600; color: var(--ink); margin: 16px 0 8px; }
</style>
