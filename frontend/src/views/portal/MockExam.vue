<template>
  <div>
    <div class="page-head">
      <div>
        <h2>模拟考试</h2>
        <div class="sub">按真实时长与题量组卷（20 题 / 100 分 / 120 分钟），交卷即出分并可查看解析</div>
      </div>
    </div>

    <div class="panel start">
      <div class="left">
        <h3>开始一场全真模考</h3>
        <p class="small muted" style="margin: 6px 0 14px">
          单选 1 分、多选 2 分、判断 1 分，按权重折算百分制；60 分及格。交卷后 10 分钟内可申诉重判一次。
        </p>
        <div class="row">
          <el-select v-model="jobType" style="width: 210px">
            <el-option v-for="j in jobTypes" :key="j" :label="j" :value="j" />
          </el-select>
          <el-select v-model="level" style="width: 120px">
            <el-option v-for="l in levels" :key="l" :label="l" :value="l" />
          </el-select>
          <el-button type="primary" :loading="starting" @click="start">开始模考</el-button>
        </div>
      </div>
      <div class="right">
        <div class="kpi-mini"><b class="mono">20</b><span>题量</span></div>
        <div class="kpi-mini"><b class="mono">120</b><span>分钟</span></div>
        <div class="kpi-mini"><b class="mono">60</b><span>及格线</span></div>
      </div>
    </div>

    <div class="panel" style="margin-top: 16px; padding: 0">
      <div class="row" style="padding: 14px 16px 10px">
        <h3 style="font-size: 16px">我的模考记录</h3>
        <span class="spacer"></span>
        <span class="small muted">最近 20 场</span>
      </div>
      <el-table :data="mocks" style="width: 100%">
        <el-table-column prop="jobType" label="工种" min-width="150" />
        <el-table-column prop="level" label="等级" min-width="80" />
        <el-table-column label="得分" min-width="100">
          <template #default="{ row }">
            <b class="mono" :style="{ color: row.score >= 60 ? 'var(--success)' : 'var(--danger)' }">
              {{ row.score === null ? '—' : row.score }}
            </b>
            <span class="small muted"> / 100</span>
          </template>
        </el-table-column>
        <el-table-column label="对 / 错" min-width="100">
          <template #default="{ row }">{{ row.correctCount ?? '—' }} / {{ row.wrongCount ?? '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" min-width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="MOCK_STATUS[row.status].type">{{ MOCK_STATUS[row.status].text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="submitTime" label="交卷时间" min-width="150" />
        <el-table-column label="操作" min-width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="primary" @click="$router.push('/portal/mock/' + row.id)">
              继续作答
            </el-button>
            <el-button v-else link type="primary" @click="$router.push('/portal/mock/' + row.id)">查看结果</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!mocks.length" description="还没有模考记录，先来一场试试" :image-size="80" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getMyMocks, startMock } from '@/api'
import { MOCK_STATUS } from '@/utils/format'

const router = useRouter()
const jobTypes = ['企业人力资源管理师', '电工', '健康管理师', '保育师', '茶艺师']
const levels = ['三级', '四级', '五级']
const jobType = ref('企业人力资源管理师')
const level = ref('三级')
const mocks = ref([])
const starting = ref(false)

async function load() {
  mocks.value = await getMyMocks()
}

async function start() {
  starting.value = true
  try {
    const data = await startMock({ jobType: jobType.value, level: level.value })
    ElMessage.success('已组卷，共 ' + data.total + ' 题，限时 ' + data.durationMinutes + ' 分钟')
    router.push('/portal/mock/' + data.examId)
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    starting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.start { display: grid; grid-template-columns: 1fr 320px; gap: 20px; align-items: center; }
.start h3 { font-size: 17px; }
.right { display: flex; gap: 12px; justify-content: flex-end; }
.kpi-mini {
  flex: 1; background: #f7f9fd; border-radius: 12px; padding: 14px; text-align: center;
}
.kpi-mini b { display: block; font-size: 24px; color: var(--primary); }
.kpi-mini span { font-size: 11.5px; color: var(--muted); }
</style>
