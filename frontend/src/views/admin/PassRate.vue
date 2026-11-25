<template>
  <div>
    <div class="page-head">
      <div>
        <h2>通过率分析</h2>
        <div class="sub">统计口径：仅统计已复核发布的成绩，合格标准为理论、实操均不低于 60 分</div>
      </div>
      <el-button :loading="loading" @click="loadAll">刷新数据</el-button>
    </div>

    <div class="filters">
      <el-select v-model="jobType" placeholder="全部工种" clearable @change="loadAll">
        <el-option v-for="j in jobTypes" :key="j" :label="j" :value="j" />
      </el-select>
      <el-select v-model="level" placeholder="全部等级" clearable @change="loadAll">
        <el-option v-for="l in levels" :key="l" :label="l" :value="l" />
      </el-select>
      <span class="spacer"></span>
      <span class="small muted">共 {{ totalPeople }} 人参考 · 合格 {{ totalPassed }} 人 · 总通过率 {{ totalRate }}%</span>
    </div>

    <div class="chart-grid">
      <div class="panel">
        <div class="panel-title">各工种通过率</div>
        <EChart v-if="byJob.length" :option="jobOption" :height="252" />
        <el-empty v-else description="暂无已发布成绩" :image-size="60" />
      </div>
      <div class="panel">
        <div class="panel-title">等级结构对比</div>
        <EChart v-if="byLevel.length" :option="levelOption" :height="252" />
        <el-empty v-else description="暂无已发布成绩" :image-size="60" />
      </div>
    </div>

    <div class="panel" style="padding: 0; margin-top: 14px">
      <div class="panel-title" style="padding: 16px 18px 0">按考试计划明细</div>
      <el-table :data="byPlan" style="width: 100%" :max-height="380">
        <el-table-column label="考试计划" min-width="300">
          <template #default="{ row }">
            <div class="cell-title">{{ row.planTitle }}</div>
            <div class="small muted">{{ row.planNo }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="jobType" label="工种" min-width="150" />
        <el-table-column prop="level" label="等级" min-width="90" />
        <el-table-column label="参考人数" min-width="96">
          <template #default="{ row }"><span class="mono">{{ row.total }}</span></template>
        </el-table-column>
        <el-table-column label="合格人数" min-width="96">
          <template #default="{ row }"><span class="mono">{{ row.passed }}</span></template>
        </el-table-column>
        <el-table-column label="通过率" min-width="180">
          <template #default="{ row }">
            <div class="row">
              <div class="bar" style="flex: 1">
                <i :style="{ width: Math.min(100, Number(row.rate) || 0) + '%', background: rateColor(row.rate) }"></i>
              </div>
              <b class="mono small" :style="{ color: rateColor(row.rate), minWidth: '44px' }">{{ row.rate }}%</b>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="理论均分" min-width="96">
          <template #default="{ row }"><span class="mono">{{ row.avgTheory || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="实操均分" min-width="96">
          <template #default="{ row }"><span class="mono">{{ row.avgPractice || '—' }}</span></template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!byPlan.length" description="暂无统计数据" :image-size="70" />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getDict, getPassRate } from '@/api'
import EChart from '@/components/EChart.vue'

const jobType = ref('')
const level = ref('')
const jobTypes = ref(['企业人力资源管理师', '电工', '健康管理师'])
const levels = ref(['四级/中级工', '三级/高级工', '二级/技师'])
const byPlan = ref([])
const byJob = ref([])
const byLevel = ref([])
const loading = ref(false)

const totalPeople = computed(() => byJob.value.reduce((s, r) => s + Number(r.total || 0), 0))
const totalPassed = computed(() => byJob.value.reduce((s, r) => s + Number(r.passed || 0), 0))
const totalRate = computed(() => {
  if (!totalPeople.value) return 0
  return ((totalPassed.value / totalPeople.value) * 100).toFixed(1)
})

function rateColor(rate) {
  const r = Number(rate) || 0
  if (r >= 70) return 'var(--success)'
  if (r >= 50) return 'var(--warning)'
  return 'var(--danger)'
}

/** ECharts 无法解析 CSS 变量，图表里必须用十六进制色值 */
function chartColor(rate) {
  const r = Number(rate) || 0
  if (r >= 70) return '#12a150'
  if (r >= 50) return '#e8a03c'
  return '#d93a3a'
}

const jobOption = computed(() => ({
  grid: { left: 8, right: 58, top: 12, bottom: 6, containLabel: true },
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  xAxis: { type: 'value', max: 100, splitLine: { lineStyle: { color: '#eef2f8' } }, axisLabel: { color: '#6b7a90' } },
  yAxis: {
    type: 'category',
    data: byJob.value.map((r) => r.jobType),
    axisLabel: { color: '#33425c', fontSize: 12 },
    axisLine: { show: false },
    axisTick: { show: false }
  },
  series: [{
    type: 'bar',
    barWidth: 16,
    data: byJob.value.map((r) => ({
      value: Number(r.rate) || 0,
      itemStyle: { color: chartColor(r.rate), borderRadius: [0, 8, 8, 0] }
    })),
    label: { show: true, position: 'right', formatter: '{c}%', color: '#33425c', fontSize: 12 }
  }]
}))

const levelOption = computed(() => ({
  grid: { left: 8, right: 40, top: 12, bottom: 6, containLabel: true },
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  legend: { data: ['合格', '未合格'], right: 0, top: 0, itemWidth: 10, itemHeight: 10, textStyle: { fontSize: 11.5 } },
  xAxis: { type: 'category', data: byLevel.value.map((r) => r.level), axisLabel: { color: '#6b7a90', fontSize: 11.5 } },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#eef2f8' } }, axisLabel: { color: '#6b7a90' } },
  series: [
    { name: '合格', type: 'bar', stack: 'a', barWidth: 22, itemStyle: { color: '#12a150' },
      data: byLevel.value.map((r) => Number(r.passed) || 0) },
    { name: '未合格', type: 'bar', stack: 'a', itemStyle: { color: '#e6ebf5', borderRadius: [6, 6, 0, 0] },
      data: byLevel.value.map((r) => (Number(r.total) || 0) - (Number(r.passed) || 0)) }
  ]
}))

async function loadAll() {
  loading.value = true
  try {
    const data = await getPassRate({
      jobType: jobType.value || undefined,
      level: level.value || undefined
    })
    byPlan.value = data.byPlan || []
    byJob.value = data.byJob || []
    byLevel.value = data.byLevel || []
  } finally {
    loading.value = false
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
  await loadAll()
})
</script>

<style scoped>
.chart-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.panel-title { font-size: 13.5px; font-weight: 600; color: var(--ink); margin-bottom: 10px; }
.cell-title { font-size: 13px; color: var(--ink); line-height: 1.5; }
</style>
