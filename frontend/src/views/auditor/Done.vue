<template>
  <div>
    <div class="page-head">
      <div>
        <h2>已审记录</h2>
        <div class="sub">按审核结果查询历史记录，可查看当时的审核意见与材料</div>
      </div>
      <el-button @click="$router.push('/auditor/pending')">返回待审队列</el-button>
    </div>

    <div class="filters">
      <el-select v-model="auditStatus" placeholder="全部结果" clearable @change="search">
        <el-option label="已通过" :value="1" />
        <el-option label="已退回" :value="2" />
      </el-select>
      <el-select v-model="jobType" placeholder="全部工种" clearable @change="search">
        <el-option v-for="j in jobTypes" :key="j" :label="j" :value="j" />
      </el-select>
      <el-input v-model="keyword" placeholder="姓名 / 报名号 / 手机号" clearable @keyup.enter="search" />
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <span class="spacer"></span>
      <span class="small muted">共 {{ total }} 条</span>
    </div>

    <div class="panel" style="padding: 0">
      <el-table :data="list" style="width: 100%">
        <el-table-column prop="regNo" label="报名号" min-width="160" />
        <el-table-column prop="name" label="姓名" min-width="90" />
        <el-table-column prop="planTitle" label="考试计划" min-width="240" show-overflow-tooltip />
        <el-table-column label="结果" min-width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="AUDIT_STATUS[row.auditStatus].type">
              {{ AUDIT_STATUS[row.auditStatus].text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="auditOpinion" label="审核意见" min-width="240" show-overflow-tooltip />
        <el-table-column prop="auditorName" label="审核人" min-width="90" />
        <el-table-column prop="auditTime" label="审核时间" min-width="160" />
        <el-table-column label="操作" min-width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.id)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!list.length" description="暂无符合条件的记录" :image-size="80" />
      <div class="pager" style="padding: 0 16px 14px">
        <el-pagination background layout="total, prev, pager, next" :total="total"
                       v-model:current-page="page" :page-size="size" @current-change="load" />
      </div>
    </div>

    <el-drawer v-model="drawer" title="报名详情" size="520px">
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
          <div><span>报考工种</span><b>{{ detail.jobType }} · {{ detail.level }}</b></div>
          <div><span>缴费状态</span><b>{{ detail.payStatus === 1 ? '已缴费' : '未缴费' }}</b></div>
        </div>
        <el-alert :title="'审核意见：' + (detail.auditOpinion || '无')" type="info" :closable="false"
                  show-icon style="margin: 12px 0" />
        <div class="sec-title">材料（{{ detail.materials.length }} 项）</div>
        <div v-for="m in detail.materials" :key="m.fileId" class="mat">
          <img :src="m.url" class="thumb" alt="材料缩略图" />
          <div style="flex: 1"><b class="small">{{ m.name }}</b>
            <div class="small muted">文件编号 {{ m.fileId }}</div></div>
          <el-button link type="primary" @click="preview(m.url)">预览</el-button>
        </div>
        <div v-if="detail.auditTime" class="small muted" style="margin-top: 12px">
          审核人 {{ detail.auditorName }} · {{ detail.auditTime }}
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getAuditDetail, getAuditList, getDict } from '@/api'
import { AUDIT_STATUS } from '@/utils/format'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const keyword = ref('')
const jobType = ref('')
const auditStatus = ref('')
const jobTypes = ref(['企业人力资源管理师', '电工', '健康管理师'])
const drawer = ref(false)
const detail = ref(null)

async function load() {
  // 已审 = 通过或退回，这里不传 status 时后端会返回全部，前端按需过滤
  const data = await getAuditList({
    // -1 = 已审（通过 + 退回），由后端过滤，避免前端二次筛选把分页搞乱
    auditStatus: auditStatus.value === '' ? -1 : auditStatus.value,
    page: page.value,
    size,
    keyword: keyword.value || undefined,
    jobType: jobType.value || undefined
  })
  list.value = data.records || []
  total.value = data.total || 0
}

function search() {
  page.value = 1
  load()
}

function reset() {
  keyword.value = ''
  jobType.value = ''
  auditStatus.value = ''
  search()
}

async function openDetail(id) {
  detail.value = await getAuditDetail(id)
  drawer.value = true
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
  load()
})
</script>

<style scoped>
.kv { display: grid; grid-template-columns: 1fr 1fr; gap: 10px 18px; margin: 14px 0 4px; }
.kv div { display: flex; flex-direction: column; }
.kv span { font-size: 11.5px; color: var(--muted); }
.kv b { font-size: 13px; font-weight: 500; color: var(--ink); }
.sec-title { font-size: 13px; font-weight: 600; margin: 14px 0 6px; }
.mat { display: flex; align-items: center; gap: 10px; padding: 8px 0; border-bottom: 1px dashed #edf1f8; }
</style>
