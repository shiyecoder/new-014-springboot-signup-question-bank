<template>
  <div>
    <div class="page-head">
      <div>
        <h2>我的成绩</h2>
        <div class="sub">成绩需机构复核通过后才会发布，理论分与实操分均达 60 分记为通过</div>
      </div>
      <el-button @click="$router.push('/portal/report')">查看学情报告</el-button>
    </div>

    <div class="kpi-row">
      <div class="kpi"><div class="label">已发布成绩</div><div class="value mono">{{ list.length }}</div>
        <div class="foot">含历史批次</div></div>
      <div class="kpi"><div class="label">通过科目</div><div class="value mono" style="color: var(--success)">
        {{ list.filter((s) => s.passed === 1).length }}</div><div class="foot">可下载证书编号</div></div>
      <div class="kpi"><div class="label">最高理论分</div><div class="value mono">{{ maxTheory }}</div>
        <div class="foot">百分制</div></div>
      <div class="kpi"><div class="label">最高实操分</div><div class="value mono">{{ maxPractice }}</div>
        <div class="foot">百分制</div></div>
    </div>

    <div class="panel" style="padding: 0">
      <el-table :data="list" style="width: 100%">
        <el-table-column prop="planTitle" label="考试计划" min-width="260" show-overflow-tooltip />
        <el-table-column label="工种 / 等级" min-width="160">
          <template #default="{ row }">{{ row.jobType }} · {{ row.level }}</template>
        </el-table-column>
        <el-table-column label="理论分" min-width="100">
          <template #default="{ row }">
            <b class="mono" :style="{ color: Number(row.theoryScore) >= 60 ? 'var(--success)' : 'var(--danger)' }">
              {{ row.theoryScore }}
            </b>
          </template>
        </el-table-column>
        <el-table-column label="实操分" min-width="100">
          <template #default="{ row }">
            <b class="mono" :style="{ color: Number(row.practiceScore) >= 60 ? 'var(--success)' : 'var(--danger)' }">
              {{ row.practiceScore }}
            </b>
          </template>
        </el-table-column>
        <el-table-column label="结论" min-width="90">
          <template #default="{ row }">
            <el-tag :type="row.passed === 1 ? 'success' : 'danger'" size="small">
              {{ row.passed === 1 ? '通过' : '未通过' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="certNo" label="证书编号" min-width="170">
          <template #default="{ row }">
            <span class="mono">{{ row.certNo || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="publishTime" label="发布时间" min-width="110" />
        <el-table-column label="操作" min-width="90" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.certNo" link type="primary" @click="showCert(row)">证书</el-button>
            <span v-else class="small muted">—</span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!list.length" description="成绩尚未发布，请耐心等待复核" :image-size="80" />
    </div>

    <el-dialog v-model="certVisible" title="成绩合格证明" width="480px">
      <div v-if="cert" class="cert">
        <div class="cert-title">职业资格考试成绩合格证明</div>
        <div class="cert-row"><span>姓名</span><b>{{ realName }}</b></div>
        <div class="cert-row"><span>考试计划</span><b>{{ cert.planTitle }}</b></div>
        <div class="cert-row"><span>工种 / 等级</span><b>{{ cert.jobType }}（{{ cert.level }}）</b></div>
        <div class="cert-row"><span>理论 / 实操</span><b class="mono">{{ cert.theoryScore }} / {{ cert.practiceScore }}</b></div>
        <div class="cert-row"><span>证书编号</span><b class="mono">{{ cert.certNo }}</b></div>
        <div class="cert-row"><span>发布日期</span><b>{{ cert.publishTime }}</b></div>
        <div class="small muted" style="margin-top: 12px">本证明由职考通平台出具，可作为成绩查询凭据。</div>
      </div>
      <template #footer>
        <el-button @click="certVisible = false">关闭</el-button>
        <el-button type="primary" @click="printCert">打印</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getMyScores } from '@/api'
import { state } from '@/store/user'

const list = ref([])
const cert = ref(null)
const certVisible = ref(false)
const realName = computed(() => (state.userInfo && state.userInfo.realName) || '考生')

const maxTheory = computed(() => {
  const arr = list.value.map((s) => Number(s.theoryScore) || 0)
  return arr.length ? Math.max(...arr) : '—'
})
const maxPractice = computed(() => {
  const arr = list.value.map((s) => Number(s.practiceScore) || 0)
  return arr.length ? Math.max(...arr) : '—'
})

function showCert(row) {
  cert.value = row
  certVisible.value = true
}

function printCert() {
  window.print()
}

onMounted(async () => {
  list.value = await getMyScores()
})
</script>

<style scoped>
.cert { border: 1px dashed #c9d6ea; border-radius: 10px; padding: 18px; background: #fbfdff; }
.cert-title { text-align: center; font-size: 16px; font-weight: 600; color: var(--ink); margin-bottom: 14px; }
.cert-row { display: flex; justify-content: space-between; padding: 6px 0; font-size: 13px; }
.cert-row span { color: var(--muted); }
</style>
