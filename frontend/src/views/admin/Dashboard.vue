<template>
  <div class="dash">
    <div class="kpi-row">
      <div class="kpi"><div class="label">累计报名</div><div class="value mono">{{ kpi.registrations || 0 }}</div>
        <div class="foot">缴费率 {{ kpi.payRate || 0 }}%</div></div>
      <div class="kpi"><div class="label">待审核</div><div class="value mono" style="color: var(--warning)">
        {{ kpi.pendingAudit || 0 }}</div><div class="foot">材料审核卡点</div></div>
      <div class="kpi"><div class="label">已缴费</div><div class="value mono" style="color: var(--success)">
        {{ kpi.paid || 0 }}</div><div class="foot">已生成准考证</div></div>
      <div class="kpi"><div class="label">整体通过率</div><div class="value mono">{{ kpi.passRate || 0 }}%</div>
        <div class="foot">已发布成绩 {{ kpi.scorePublished || 0 }} 条</div></div>
    </div>

    <div class="charts">
      <div class="panel chart">
        <h3>近 6 个月报名与参考<span>人</span></h3>
        <EChart :option="monthlyOption" :height="196" />
      </div>
      <div class="panel chart">
        <h3>报名状态分布<span>共 {{ kpi.registrations || 0 }} 条</span></h3>
        <EChart :option="statusOption" :height="196" />
      </div>
      <div class="panel chart">
        <h3>各工种通过率<span>已发布成绩</span></h3>
        <EChart :option="jobOption" :height="196" />
      </div>
      <div class="panel chart">
        <h3>近 7 日练习量<span>题次</span></h3>
        <EChart :option="practiceOption" :height="196" />
      </div>
      <div class="panel chart">
        <h3>审核时效分布<span>小时</span></h3>
        <EChart :option="slaOption" :height="196" />
      </div>
      <div class="panel chart">
        <h3>薄弱知识点 Top5<span>错误率</span></h3>
        <div class="weak">
          <div v-for="(w, i) in weakPoints" :key="w.chapter" class="wrow">
            <span class="idx">{{ i + 1 }}</span>
            <span class="name">{{ w.chapter }}</span>
            <div class="bar" style="width: 84px"><i :style="{ width: w.errorRate + '%', background: 'var(--danger)' }"></i></div>
            <b class="mono">{{ w.errorRate }}%</b>
          </div>
          <el-empty v-if="!weakPoints.length" description="暂无练习数据" :image-size="56" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getDashboard } from '@/api'
import EChart from '@/components/EChart.vue'

const kpi = ref({})
const monthly = ref([])
const statusDist = ref([])
const jobPassRate = ref([])
const practiceTrend = ref([])
const auditSla = ref([])
const weakPoints = ref([])

const axisCommon = {
  axisLine: { lineStyle: { color: '#e4eaf2' } },
  axisLabel: { color: '#6b7a90', fontSize: 11 },
  axisTick: { show: false }
}

const monthlyOption = computed(() => ({
  grid: { left: 34, right: 10, top: 26, bottom: 22 },
  tooltip: { trigger: 'axis' },
  legend: { right: 0, top: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 11, color: '#6b7a90' } },
  xAxis: { type: 'category', data: monthly.value.map((m) => (m.month || '').slice(5) + '月'), ...axisCommon },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4fa' } }, axisLabel: axisCommon.axisLabel },
  series: [
    { name: '报名', type: 'bar', barWidth: 14, data: monthly.value.map((m) => m.total),
      itemStyle: { color: '#1b4fd8', borderRadius: [5, 5, 0, 0] } },
    { name: '参考', type: 'line', smooth: true, data: monthly.value.map((m) => m.scored),
      itemStyle: { color: '#12a150' } }
  ]
}))

const statusOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 11, color: '#6b7a90' } },
  color: ['#12a150', '#1b4fd8', '#e8a03c', '#d93a3a'],
  series: [{
    type: 'pie', radius: ['46%', '70%'], center: ['50%', '44%'],
    label: { show: true, formatter: '{b}\n{c}', fontSize: 10, color: '#4c5f7d', lineHeight: 14 },
    labelLine: { length: 8, length2: 6 },
    data: statusDist.value.map((s) => ({ name: s.name, value: s.value }))
  }]
}))

const jobOption = computed(() => ({
  grid: { left: 104, right: 38, top: 8, bottom: 8 },
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  xAxis: { type: 'value', max: 100, splitLine: { lineStyle: { color: '#f0f4fa' } }, axisLabel: axisCommon.axisLabel },
  yAxis: { type: 'category', data: jobPassRate.value.map((j) => j.jobType).reverse(),
    axisLabel: { color: '#4c5f7d', fontSize: 11, width: 96, overflow: 'truncate' },
    axisLine: { show: false }, axisTick: { show: false } },
  series: [{
    type: 'bar', barWidth: 12, data: jobPassRate.value.map((j) => j.rate).reverse(),
    itemStyle: { color: '#1b4fd8', borderRadius: [0, 6, 6, 0] },
    label: { show: true, position: 'right', formatter: '{c}%', fontSize: 11, color: '#6b7a90' }
  }]
}))

const practiceOption = computed(() => ({
  grid: { left: 34, right: 10, top: 14, bottom: 22 },
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: practiceTrend.value.map((p) => p.day), ...axisCommon },
  yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f0f4fa' } },
    axisLabel: axisCommon.axisLabel },
  series: [{
    type: 'line', smooth: true, data: practiceTrend.value.map((p) => p.total),
    itemStyle: { color: '#1b4fd8' }, areaStyle: { color: 'rgba(27,79,216,.10)' }
  }]
}))

const slaOption = computed(() => ({
  grid: { left: 50, right: 34, top: 10, bottom: 24 },
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  xAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4fa' } }, axisLabel: axisCommon.axisLabel },
  yAxis: { type: 'category', data: auditSla.value.map((s) => s.name).reverse(),
    axisLabel: { color: '#4c5f7d', fontSize: 11 }, axisLine: { show: false }, axisTick: { show: false } },
  series: [{
    type: 'bar', barWidth: 13, data: auditSla.value.map((s) => s.value).reverse(),
    itemStyle: { color: '#e8a03c', borderRadius: [0, 6, 6, 0] },
    /* 0 值不画标签，避免与 y 轴分类文字挤在一起 */
    label: { show: true, position: 'right', fontSize: 11, color: '#6b7a90',
      formatter: (p) => (p.value ? p.value : '') }
  }]
}))

onMounted(async () => {
  const data = await getDashboard()
  kpi.value = data.kpi || {}
  monthly.value = data.monthly || []
  statusDist.value = data.statusDist || []
  jobPassRate.value = data.jobPassRate || []
  practiceTrend.value = data.practiceTrend || []
  auditSla.value = data.auditSla || []
  weakPoints.value = data.weakPoints || []
})
</script>

<style scoped>
.dash { height: calc(100vh - 58px - 46px); display: flex; flex-direction: column; gap: 12px; overflow: hidden; }
.charts {
  flex: 1; min-height: 0; display: grid;
  grid-template-columns: repeat(3, 1fr); grid-template-rows: 1fr 1fr; gap: 12px;
}
.chart { padding: 10px 14px 6px; min-height: 0; display: flex; flex-direction: column; }
.chart h3 { font-size: 13px; display: flex; align-items: center; gap: 8px; margin-bottom: 2px; }
.chart h3 span { margin-left: auto; font-size: 11px; color: var(--muted); font-weight: 400; }
.weak { flex: 1; display: flex; flex-direction: column; justify-content: center; gap: 9px; }
.wrow { display: flex; align-items: center; gap: 8px; font-size: 12px; }
.idx {
  width: 18px; height: 18px; border-radius: 5px; background: var(--primary-soft); color: var(--primary);
  display: grid; place-items: center; font-size: 11px; font-weight: 600; flex-shrink: 0;
}
.name { flex: 1; color: #4c5f7d; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.wrow b { width: 42px; text-align: right; color: var(--ink); }
</style>
