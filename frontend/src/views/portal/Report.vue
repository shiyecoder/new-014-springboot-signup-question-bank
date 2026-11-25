<template>
  <div>
    <div class="page-head">
      <div>
        <h2>学情报告</h2>
        <div class="sub">根据练习与模考记录自动汇总，用于判断薄弱章节与备考节奏</div>
      </div>
      <el-button @click="$router.push('/portal/practice')">继续刷题</el-button>
    </div>

    <div class="kpi-row">
      <div class="kpi"><div class="label">累计练习</div><div class="value mono">{{ data.total || 0 }}</div>
        <div class="foot">道题</div></div>
      <div class="kpi"><div class="label">整体正确率</div><div class="value mono" style="color: var(--primary)">
        {{ data.accuracy || 0 }}%</div><div class="foot">答对 {{ data.correct || 0 }} 题</div></div>
      <div class="kpi"><div class="label">平均耗时</div><div class="value mono">{{ data.avgSeconds || 0 }}<span
        style="font-size: 14px"> 秒/题</span></div><div class="foot">含思考与读题</div></div>
      <div class="kpi"><div class="label">模考场次</div><div class="value mono">{{ (data.recentMocks || []).length }}</div>
        <div class="foot">最近 5 场展示在下方</div></div>
    </div>

    <div class="two">
      <div class="panel">
        <div class="row" style="margin-bottom: 8px"><h3 style="font-size: 16px">近 7 日练习量</h3>
          <span class="spacer"></span><span class="small muted">题次 / 正确数</span></div>
        <EChart :option="trendOption" :height="230" />
      </div>
      <div class="panel">
        <div class="row" style="margin-bottom: 8px"><h3 style="font-size: 16px">章节正确率</h3>
          <span class="spacer"></span><span class="small muted">按练习量排序</span></div>
        <EChart :option="chapterOption" :height="230" />
      </div>
    </div>

    <div class="two" style="margin-top: 16px">
      <div class="panel">
        <h3 style="font-size: 16px; margin-bottom: 10px">薄弱知识点 Top5</h3>
        <el-table :data="data.weakPoints || []" size="small">
          <el-table-column prop="chapter" label="章节 / 知识点" min-width="180" />
          <el-table-column prop="total" label="练习次数" min-width="100" />
          <el-table-column prop="wrong" label="答错" min-width="80" />
          <el-table-column label="错误率" min-width="120">
            <template #default="{ row }">
              <div class="row">
                <div class="bar" style="width: 70px"><i :style="{ width: row.errorRate + '%', background: 'var(--danger)' }"></i></div>
                <span class="small mono">{{ row.errorRate }}%</span>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!(data.weakPoints || []).length" description="暂无薄弱项，保持节奏" :image-size="70" />
      </div>

      <div class="panel">
        <h3 style="font-size: 16px; margin-bottom: 10px">最近模考</h3>
        <div v-for="m in data.recentMocks || []" :key="m.id" class="mock">
          <div>
            <b class="small">{{ m.jobType }}（{{ m.level }}）</b>
            <div class="small muted">{{ m.submitTime }}</div>
          </div>
          <span class="spacer"></span>
          <b class="mono" :style="{ color: m.score >= 60 ? 'var(--success)' : 'var(--danger)' }">{{ m.score }}</b>
          <el-tag size="small" :type="MOCK_STATUS[m.status].type" style="margin-left: 8px">
            {{ MOCK_STATUS[m.status].text }}
          </el-tag>
        </div>
        <el-empty v-if="!(data.recentMocks || []).length" description="还没有模考记录" :image-size="70" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getReport } from '@/api'
import EChart from '@/components/EChart.vue'
import { MOCK_STATUS } from '@/utils/format'

const data = ref({})

const trendOption = computed(() => {
  const list = data.value.trend || []
  return {
    grid: { left: 34, right: 14, top: 22, bottom: 26 },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: list.map((i) => i.day), axisLine: { lineStyle: { color: '#e4eaf2' } },
      axisLabel: { color: '#6b7a90', fontSize: 11 } },
    /* 练习量是整数，避免 0.2/0.4 这种刻度 */
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f0f4fa' } },
      axisLabel: { color: '#6b7a90', fontSize: 11 } },
    series: [
      { name: '练习题次', type: 'bar', data: list.map((i) => i.total), barWidth: 16,
        itemStyle: { color: '#1b4fd8', borderRadius: [5, 5, 0, 0] } },
      { name: '答对', type: 'line', smooth: true, data: list.map((i) => i.correct),
        itemStyle: { color: '#12a150' }, areaStyle: { color: 'rgba(18,161,80,.08)' } }
    ]
  }
})

const chapterOption = computed(() => {
  const list = data.value.byChapter || []
  return {
    grid: { left: 82, right: 44, top: 14, bottom: 20 },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: { type: 'value', max: 100, splitLine: { lineStyle: { color: '#f0f4fa' } },
      axisLabel: { color: '#6b7a90', fontSize: 11 } },
    yAxis: { type: 'category', data: list.map((i) => i.chapter).reverse(),
      axisLabel: { color: '#4c5f7d', fontSize: 11 }, axisLine: { show: false } },
    series: [{
      type: 'bar', data: list.map((i) => i.accuracy).reverse(), barWidth: 12,
      itemStyle: {
        borderRadius: [0, 6, 6, 0],
        color: (p) => (p.value >= 80 ? '#12a150' : p.value >= 60 ? '#1b4fd8' : '#e8a03c')
      },
      label: { show: true, position: 'right', formatter: '{c}%', fontSize: 11, color: '#6b7a90' }
    }]
  }
})

onMounted(async () => {
  data.value = await getReport()
})
</script>

<style scoped>
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.mock { display: flex; align-items: center; padding: 9px 0; border-bottom: 1px dashed #edf1f8; }
.mock:last-child { border-bottom: none; }
</style>
