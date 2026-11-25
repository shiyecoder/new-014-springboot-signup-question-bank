<template>
  <div>
    <div class="kpi-row">
      <div class="kpi"><div class="label">待审总数</div><div class="value mono">{{ stats.pending || 0 }}</div>
        <div class="foot">含退回重提</div></div>
      <div class="kpi"><div class="label">今日已审</div><div class="value mono">{{ stats.todayAudited || 0 }}</div>
        <div class="foot">通过 {{ stats.todayPassed || 0 }} / 退回 {{ stats.todayRejected || 0 }}</div></div>
      <div class="kpi"><div class="label">平均处理时长</div><div class="value mono">{{ stats.avgHours || 0 }}
        <span style="font-size: 14px">h</span></div><div class="foot">目标 ≤ 8h</div></div>
      <div class="kpi"><div class="label">待复核成绩</div><div class="value mono" style="color: var(--accent)">
        {{ stats.pendingReview || 0 }}</div><div class="foot">录入后需复核发布</div></div>
    </div>

    <div class="filters">
      <el-select v-model="jobType" placeholder="全部工种" clearable @change="search">
        <el-option v-for="j in jobTypes" :key="j" :label="j" :value="j" />
      </el-select>
      <el-input v-model="keyword" placeholder="姓名 / 报名号 / 手机号" clearable @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <span class="spacer"></span>
      <el-button :disabled="!selection.length" @click="batch(true)">批量通过（{{ selection.length }}）</el-button>
      <el-button :disabled="!selection.length" @click="batch(false)">批量退回</el-button>
    </div>

    <div class="panel" style="padding: 0">
      <el-table :data="list" style="width: 100%" @selection-change="(v) => (selection = v)">
        <el-table-column type="selection" width="44" />
        <el-table-column prop="regNo" label="报名号" min-width="160" />
        <el-table-column prop="name" label="姓名" min-width="90" />
        <el-table-column prop="phone" label="手机号" min-width="130" />
        <el-table-column prop="planTitle" label="考试计划" min-width="230" show-overflow-tooltip />
        <el-table-column label="材料" min-width="90">
          <template #default="{ row }">
            <span class="mono">{{ row.materialCount }}</span>
            <span class="small muted"> / {{ (row.materialRequired || '').split(',').length }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="提交时间" min-width="160" />
        <el-table-column label="状态" min-width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="AUDIT_STATUS[row.auditStatus].type">
              {{ AUDIT_STATUS[row.auditStatus].text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="110" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.id)">审核</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!list.length" description="待审队列已清空" :image-size="80" />
      <div class="pager" style="padding: 0 16px 14px">
        <el-pagination background layout="total, prev, pager, next" :total="total"
                       v-model:current-page="page" :page-size="size" @current-change="load" />
      </div>
    </div>

    <el-drawer v-model="drawer" title="报名审核" size="560px">
      <div v-if="detail">
        <div class="row">
          <div>
            <h3 style="font-size: 16px">{{ detail.name }}</h3>
            <div class="small muted">{{ detail.regNo }} · {{ detail.planTitle }}</div>
          </div>
          <span class="spacer"></span>
          <el-tag :type="AUDIT_STATUS[detail.auditStatus].type">{{ AUDIT_STATUS[detail.auditStatus].text }}</el-tag>
        </div>

        <div class="kv">
          <div><span>身份证号</span><b class="mono">{{ detail.idCardNo }}</b></div>
          <div><span>手机号</span><b class="mono">{{ detail.phone }}</b></div>
          <div><span>从业年限</span><b>{{ detail.workYears }} 年</b></div>
          <div><span>报考工种</span><b>{{ detail.jobType }} · {{ detail.level }}</b></div>
          <div><span>考试日期</span><b>{{ detail.examDate }} {{ detail.examTime }}</b></div>
          <div><span>提交时间</span><b>{{ detail.createTime }}</b></div>
        </div>

        <div class="sec-title">材料清单（{{ detail.materials.length }} / {{ detail.requiredMaterials.length }}）</div>
        <div v-for="m in detail.materials" :key="m.fileId" class="mat">
          <img :src="m.url" class="thumb" alt="材料缩略图" />
          <div style="flex: 1">
            <b class="small">{{ m.name }}</b>
            <div class="small muted">文件编号 {{ m.fileId }}</div>
          </div>
          <el-button link type="primary" @click="preview(m.url)">预览</el-button>
          <el-tag v-if="detail.requiredMaterials.includes(m.name)" size="small" type="success" effect="plain">已交</el-tag>
        </div>
        <el-alert v-if="detail.materials.length < detail.requiredMaterials.length" type="warning" :closable="false"
                  show-icon style="margin-top: 10px" title="材料数量不足，建议直接退回并要求补正" />

        <div class="sec-title">审核意见</div>
        <el-input v-model="opinion" type="textarea" :rows="3" placeholder="退回时必填，通过时可留空" />
        <div v-if="detail.auditOpinion" class="small muted" style="margin-top: 8px">
          上次意见：{{ detail.auditOpinion }}（{{ detail.auditorName }} · {{ detail.auditTime }}）
        </div>

        <div class="row" style="margin-top: 16px">
          <el-button style="flex: 1; border-color: #f0b4b4; color: var(--danger)" :loading="acting" @click="doAudit(false)">
            退回补正
          </el-button>
          <el-button type="primary" style="flex: 1" :loading="acting" @click="doAudit(true)">通过审核</el-button>
        </div>
        <div class="small muted" style="margin-top: 8px">通过后考生即可缴费，系统自动生成准考证。</div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { auditBatch, auditOne, getAuditDetail, getAuditList, getAuditStats, getDict } from '@/api'
import { AUDIT_STATUS } from '@/utils/format'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const keyword = ref('')
const jobType = ref('')
const jobTypes = ref(['企业人力资源管理师', '电工', '健康管理师'])
const stats = ref({})
const selection = ref([])
const drawer = ref(false)
const detail = ref(null)
const opinion = ref('')
const acting = ref(false)

async function load() {
  const data = await getAuditList({
    auditStatus: 0,
    page: page.value,
    size,
    keyword: keyword.value || undefined,
    jobType: jobType.value || undefined
  })
  list.value = data.records || []
  total.value = data.total || 0
}

async function loadStats() {
  stats.value = await getAuditStats()
}

function search() {
  page.value = 1
  load()
}

function reset() {
  keyword.value = ''
  jobType.value = ''
  search()
}

async function openDetail(id) {
  detail.value = await getAuditDetail(id)
  opinion.value = ''
  drawer.value = true
}

async function doAudit(pass) {
  if (!pass && !opinion.value.trim()) {
    ElMessage.warning('退回时请填写退回原因')
    return
  }
  acting.value = true
  try {
    await auditOne(detail.value.id, { pass, opinion: opinion.value })
    ElMessage.success(pass ? '已通过审核' : '已退回，等待考生补正')
    drawer.value = false
    await Promise.all([load(), loadStats()])
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    acting.value = false
  }
}

async function batch(pass) {
  const ids = selection.value.map((s) => s.id)
  let tip = ''
  if (!pass) {
    try {
      const { value } = await ElMessageBox.prompt('请输入批量退回原因', '批量退回', {
        inputPlaceholder: '例如：工作年限证明未加盖单位公章'
      })
      tip = value
    } catch (e) {
      return
    }
  }
  const res = await auditBatch({ ids, pass, opinion: tip })
  ElMessage.success(`已处理 ${res.success} 条${res.skipped ? '，跳过 ' + res.skipped + ' 条（状态已变更）' : ''}`)
  await Promise.all([load(), loadStats()])
}

function preview(url) {
  window.open(url, '_blank')
}

onMounted(async () => {
  try {
    const dict = await getDict('job_type')
    if (dict && dict.length) jobTypes.value = dict.map((d) => d.value)
  } catch (e) {
    /* 用兜底字典 */
  }
  await Promise.all([load(), loadStats()])
})
</script>

<style scoped>
.kv { display: grid; grid-template-columns: 1fr 1fr; gap: 10px 18px; margin: 14px 0 6px; }
.kv div { display: flex; flex-direction: column; }
.kv span { font-size: 11.5px; color: var(--muted); }
.kv b { font-size: 13px; font-weight: 500; color: var(--ink); }
.sec-title { font-size: 13px; font-weight: 600; color: var(--ink); margin: 16px 0 8px; }
.mat { display: flex; align-items: center; gap: 10px; padding: 8px 0; border-bottom: 1px dashed #edf1f8; }
</style>
